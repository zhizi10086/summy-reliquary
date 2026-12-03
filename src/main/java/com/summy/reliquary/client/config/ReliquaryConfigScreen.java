package com.summy.reliquary.client.config;

import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.client.config.ReliquaryConfigEntries.Entry;
import com.summy.reliquary.client.config.ReliquaryConfigEntries.Group;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class ReliquaryConfigScreen extends Screen {
	private static final String KEY = "gui.summy_reliquary.config.";
	private static final int BACKGROUND = 0xFF15191F;
	private static final int TEXT = 0xFFF4F0E8;
	private static final int MUTED = 0xFFC3C8CF;
	private static final int ERROR = 0xFFFFADA7;
	private static final int ROW_GAP = 6;
	private static final int BUTTON_HEIGHT = 21;
	private static final List<String> ROOTS = List.of("general", "combat_rules", "sins_and_virtues",
			"angel_path", "demon_path", "covenants_and_weapons");
	private static final List<String> HUD_LAYOUTS = List.of("auto", "vanilla", "single_row", "classic_row");
	private static final Palette NEUTRAL = new Palette(0xFFB9C8D7, 0xFF1D242D, 0xFF2B3541, 0xFF303E4E, 0xFF687C92);
	private static final Palette ANGEL = new Palette(0xFFE1C488, 0xFF25231F, 0xFF352E23, 0xFF463825, 0xFF9B8052);
	private static final Palette DEMON = new Palette(0xFFE5A09E, 0xFF2A2025, 0xFF39282E, 0xFF4B2B34, 0xFFAA686D);

	private final Screen parent;
	private final List<Group> roots;
	private final List<Group> groups = new ArrayList<>();
	private final Map<Entry, Draft> drafts = new LinkedHashMap<>();
	private final List<Placement> navigation = new ArrayList<>();
	private final List<Placement> editors = new ArrayList<>();
	private final List<Row> rows = new ArrayList<>();
	private final List<Label> labels = new ArrayList<>();
	private Group selected;
	private Palette palette = NEUTRAL;
	private EditBox search;
	private Button apply;
	private Button discard;
	private Button up;
	private List<FormattedCharSequence> breadcrumb = List.of();
	private Scrollbar dragging;
	private boolean narrow;
	private boolean showNavigation;
	private boolean refreshSearch;
	private boolean saving;
	private Component notice;
	private boolean saveFailed;
	private boolean chinese;
	private String query = "";
	private int left, right, top, bodyTop, contentTop, bodyBottom, navWidth, contentLeft;
	private int scroll, navScroll, contentHeight, navHeight;
	private Entry jumpTo;

	public ReliquaryConfigScreen(Screen parent) {
		super(tr("title"));
		this.parent = parent;
		List<Group> specGroups = ReliquaryConfigEntries.groups();
		roots = ROOTS.stream().flatMap(key -> specGroups.stream().filter(group -> group.path().get(0).equals(key))).toList();
		for (Group group : roots) collect(group);
		selected = roots.get(0);
	}

	private void collect(Group group) {
		groups.add(group);
		group.children().forEach(this::collect);
	}

	@Override
	protected void init() {
		navigation.clear();
		editors.clear();
		rows.clear();
		labels.clear();
		refreshSearch = false;
		chinese = minecraft.getLanguageManager().getSelected().startsWith("zh_");
		palette = switch (selected.path().get(0)) {
			case "angel_path" -> ANGEL;
			case "demon_path" -> DEMON;
			default -> NEUTRAL;
		};
		int panelWidth = Math.min(920, width - 16);
		left = (width - panelWidth) / 2;
		right = left + panelWidth;
		top = Math.max(7, (height - 550) / 2);
		narrow = panelWidth < 440;
		navWidth = narrow ? panelWidth : Math.max(126, Math.min(178, panelWidth / 3));
		bodyTop = top + 57;
		bodyBottom = height - top - 46;
		dragging = null;
		contentLeft = narrow ? left : left + navWidth + 7;

		int navButton = narrow ? buttonWidth(tr("categories")) : 0;
		if (narrow) {
			addRenderableWidget(button(left + 1, top + 30, navButton, tr("categories"), Kind.NORMAL, b -> {
				showNavigation = !showNavigation;
				rebuildWidgets();
			}));
		}
		int searchLeft = left + 1 + (narrow ? navButton + 6 : 0);
		int clearWidth = buttonWidth(tr("clear_search"));
		search = addRenderableWidget(new EditBox(font, searchLeft, top + 30,
				right - searchLeft - clearWidth - 5, BUTTON_HEIGHT, tr("search")));
		search.setMaxLength(160);
		search.setHint(tr("search"));
		search.setValue(query);
		search.setResponder(value -> {
			query = value;
			showNavigation = false;
			refreshSearch = true;
		});
		addRenderableWidget(button(right - clearWidth, top + 30, clearWidth, tr("clear_search"), Kind.NORMAL, b -> {
			search.setValue("");
			setFocused(search);
		}));

		int upWidth = buttonWidth(tr("up"));
		up = addRenderableWidget(button(right - upWidth - 9, bodyTop + 4, upWidth, tr("up"), Kind.NORMAL,
				b -> open(parentOf(selected), null)));
		if (!narrow || showNavigation) buildNavigation();
		buildContent();

		int applyWidth = buttonWidth(tr("apply"));
		int discardWidth = buttonWidth(tr("discard"));
		apply = addRenderableWidget(button(right - applyWidth, height - top - BUTTON_HEIGHT, applyWidth,
				tr("apply"), Kind.PRIMARY, b -> applyChanges()));
		discard = addRenderableWidget(button(apply.getX() - discardWidth - 6, apply.getY(), discardWidth,
				tr("discard"), Kind.NORMAL, b -> {
					drafts.clear();
					notice = tr("discarded");
					saveFailed = false;
					rebuildWidgets();
				}));
		addRenderableWidget(button(left + 1, apply.getY(), buttonWidth(tr("back")), tr("back"), Kind.NORMAL, b -> onClose()));
		updateButtons();
	}

	private void buildNavigation() {
		if (narrow) {
			int columnWidth = (navWidth - 18) / 2;
			for (int i = 0; i < roots.size(); i++) {
				Group group = roots.get(i);
				Kind kind = selected.path().get(0).equals(group.path().get(0)) ? Kind.SELECTED : Kind.NORMAL;
				Button button = new ThemedButton(left + 4 + i % 2 * (columnWidth + 4), 0, columnWidth,
						groupTitle(group), b -> open(group, null), kind, true, icon(group.path().get(0)), 19);
				place(navigation, button, 1 + i / 2 * 21, true);
			}
			navHeight = ((roots.size() + 1) / 2) * 21;
			navScroll = 0;
			updatePlacements(navigation, navScroll);
			return;
		}
		int y = 3;
		for (Group group : roots) {
			boolean activeRoot = selected.path().get(0).equals(group.path().get(0));
			y = addNavigation(group, y, 0, activeRoot, icon(group.path().get(0)));
		}
		// 主分类排在子目录前，切换阵营时无需穿过其他路线的子目录。
		Group activeRoot = roots.stream().filter(root -> root.path().get(0).equals(selected.path().get(0)))
				.findFirst().orElseThrow();
		y = addChildren(activeRoot.children(), y + 4, 1);
		navHeight = y;
		navScroll = Mth.clamp(navScroll, 0, maxScroll(navHeight, bodyTop));
		updatePlacements(navigation, navScroll);
	}

	private int addChildren(List<Group> children, int y, int depth) {
		for (Group child : children) {
			y = addNavigation(child, y, depth, selected.equals(child), ItemStack.EMPTY);
			// 进入某个子目录后才展开更深的一层，避免一级目录占满整列。
			if (selected.path().size() >= child.path().size()
					&& selected.path().subList(0, child.path().size()).equals(child.path())) {
				y = addChildren(child.children(), y, depth + 1);
			}
		}
		return y;
	}

	private int addNavigation(Group group, int y, int depth, boolean highlighted, ItemStack icon) {
		int indent = Math.min(2, depth) * 8;
		Component title = groupTitle(group);
		Button button = new ThemedButton(left + 4 + indent, 0, navWidth - 14 - indent,
				title, b -> open(group, null), highlighted ? Kind.SELECTED : Kind.NORMAL, true, icon);
		button.setTooltip(Tooltip.create(breadcrumb(group.path())));
		place(navigation, button, y, true);
		return y + BUTTON_HEIGHT + 3;
	}

	private void buildContent() {
		for (Placement item : editors) {
			if (getFocused() == item.widget()) setFocused(null);
			removeWidget(item.widget());
		}
		editors.clear();
		rows.clear();
		labels.clear();
		int y = 9;
		int textLeft = contentLeft + 10;
		int bodyWidth = right - contentLeft - 22;
		up.visible = query.isBlank() && selected.path().size() > 1 && !(narrow && showNavigation);
		breadcrumb = query.isBlank() ? font.split(breadcrumb(selected.path()),
				Math.max(1, bodyWidth - (up.visible ? up.getWidth() + 4 : 0))) : List.of();
		contentTop = breadcrumb.isEmpty() ? bodyTop : bodyTop + 9
				+ Math.max(up.visible ? BUTTON_HEIGHT : 0, breadcrumb.size() * (font.lineHeight + 1));
		if (query.isBlank()) {
			Component description = playerDescription(selected.translation(), selected.comment());
			if (description != null) y = label(textLeft, y, description, bodyWidth, MUTED) + 8;
			for (Group child : selected.children()) {
				Component title = groupTitle(child);
				Button link = new ThemedButton(textLeft, 0, bodyWidth, title,
						b -> open(child, null), Kind.NORMAL, true, ItemStack.EMPTY);
				place(editors, link, y, true);
				y += BUTTON_HEIGHT + 4;
			}
			for (Entry entry : selected.entries()) y = addEntry(entry, y, bodyWidth);
		} else {
			String[] words = query.toLowerCase(Locale.ROOT).strip().split("\\s+");
			List<Entry> results = groups.stream().flatMap(g -> g.entries().stream())
					.filter(entry -> matches(entry, words)).toList();
			y = label(textLeft, y, tr("result_count", results.size()), bodyWidth, palette.accent()) + 5;
			for (Entry entry : results) y = addResult(entry, y, bodyWidth);
		}
		contentHeight = y + 5;
		if (jumpTo != null) {
			for (Row row : rows) {
				if (row.entry().equals(jumpTo)) {
					scroll = row.y() - 5;
					break;
				}
			}
			jumpTo = null;
		}
		scroll = Mth.clamp(scroll, 0, maxScroll(contentHeight, contentTop));
		updatePlacements(editors, scroll);
		if (narrow && showNavigation) {
			for (Placement item : editors) item.widget().visible = false;
		}
	}

	private int addEntry(Entry entry, int y, int bodyWidth) {
		int x = contentLeft + 10;
		int inner = x + 8;
		int controlWidth = Math.max(88, buttonWidth(tr("on")) + 10);
		if (isHudLayout(entry)) {
			for (String option : HUD_LAYOUTS) controlWidth = Math.max(controlWidth, buttonWidth(tr("hud." + option)));
		}
		int resetWidth = buttonWidth(tr("reset"));
		int available = bodyWidth - 16;
		int titleWidth = available - controlWidth - resetWidth - 15;
		boolean stacked = titleWidth < 152;
		if (stacked) titleWidth = available;
		int cursor = label(inner, y + 8, entryTitle(entry), titleWidth, TEXT);
		Component description = playerDescription(entry.spec().getTranslationKey(), entry.spec().getComment());
		if (description == null) description = untranslatedUnit(entry);
		if (description != null) cursor = label(inner, cursor + 3, description, titleWidth, MUTED);
		int editY = stacked ? cursor + 6 : y + 7;
		int resetX = x + bodyWidth - 8 - resetWidth;
		int controlX = stacked ? inner : resetX - 5 - controlWidth;

		Object current = displayValue(entry);
		AbstractWidget control;
		if (current instanceof Boolean enabled) {
			control = button(controlX, 0, controlWidth, tr(enabled ? "on" : "off"),
					enabled ? Kind.SELECTED : Kind.NORMAL, b -> {
						boolean value = !Boolean.TRUE.equals(displayValue(entry));
						stage(entry, new Draft(null, value));
						b.setMessage(tr(value ? "on" : "off"));
						((ThemedButton) b).kind = value ? Kind.SELECTED : Kind.NORMAL;
					});
		} else if (current instanceof List<?> list) {
			control = button(controlX, 0, controlWidth, tr("list_count", list.size()), Kind.NORMAL,
					b -> minecraft.setScreen(new ListEditor(this, entry, listText((List<?>) displayValue(entry)))));
		} else if (isHudLayout(entry)) {
			control = button(controlX, 0, controlWidth, layoutTitle(current), Kind.NORMAL, b -> {
				int index = HUD_LAYOUTS.indexOf(normalizeLayout(displayValue(entry)));
				String next = HUD_LAYOUTS.get((index + 1) % HUD_LAYOUTS.size());
				stage(entry, new Draft(null, next));
				b.setMessage(layoutTitle(next));
			});
		} else {
			EditBox field = new EditBox(font, controlX + 1, 0, controlWidth - 1, BUTTON_HEIGHT, entryTitle(entry));
			field.setMaxLength(40);
			field.setEditable(editable() && !saving);
			Draft pending = drafts.get(entry);
			field.setValue(pending != null && pending.text() != null ? pending.text() : String.valueOf(current));
			field.setResponder(value -> {
				Object parsed = entry.parseNumber(value);
				field.setTextColor(parsed == null ? ERROR : TEXT);
				stage(entry, new Draft(value, parsed));
			});
			field.setTextColor(invalid(entry) ? ERROR : TEXT);
			control = field;
		}
		if (control instanceof ThemedButton button) button.narrationContext = entryTitle(entry);
		control.setTooltip(Tooltip.create(entryDetails(entry)));
		place(editors, control, editY, editable());

		ThemedButton reset = button(resetX, 0, resetWidth, tr("reset"), Kind.NORMAL, b -> {
			stage(entry, new Draft(null, entry.spec().getDefault()));
			rebuildWidgets();
		});
		reset.narrationContext = entryTitle(entry);
		reset.setTooltip(Tooltip.create(tr("default_value", formattedValue(entry, entry.spec().getDefault()))));
		place(editors, reset, editY, editable());

		int errorY = Math.max(cursor, editY + BUTTON_HEIGHT) + 5;
		// 预留一行，输入过程中的校验反馈不会让正在编辑的文本框跳动。
		int rowHeight = errorY + (current instanceof Number ? font.lineHeight + 5 : 3) - y;
		rows.add(new Row(entry, y, rowHeight, x, bodyWidth, errorY, entry.range()));
		return y + rowHeight + ROW_GAP;
	}

	private int addResult(Entry entry, int y, int bodyWidth) {
		int x = contentLeft + 10;
		List<String> path = entry.path().subList(0, entry.path().size() - 1);
		Group group = findGroup(path);
		Button result = new ThemedButton(x, 0, bodyWidth, entryTitle(entry), b -> open(group, entry),
				Kind.NORMAL, true, ItemStack.EMPTY);
		result.setTooltip(Tooltip.create(entryDetails(entry)));
		place(editors, result, y, true);
		return label(x + 5, y + BUTTON_HEIGHT + 3, breadcrumb(path), bodyWidth - 10, MUTED) + 7;
	}

	private boolean matches(Entry entry, String[] words) {
		String corpus = (entryTitle(entry).getString() + " " + entry.key() + " "
				+ breadcrumb(entry.path().subList(0, entry.path().size() - 1)).getString()).toLowerCase(Locale.ROOT);
		for (String word : words) if (!corpus.contains(word)) return false;
		return true;
	}

	private int label(int x, int y, Component text, int available, int color) {
		for (FormattedCharSequence line : font.split(text, Math.max(1, available))) {
			labels.add(new Label(x, y, line, color));
			y += font.lineHeight + 2;
		}
		return y;
	}

	private void place(List<Placement> items, AbstractWidget widget, int y, boolean enabled) {
		items.add(new Placement(addRenderableWidget(widget), y, enabled));
	}

	private void updatePlacements(List<Placement> items, int offset) {
		int top = items == navigation ? bodyTop : contentTop;
		for (Placement item : items) {
			AbstractWidget widget = item.widget();
			int y = top + item.y() - offset;
			widget.setY(y);
			widget.visible = y >= top && y + widget.getHeight() <= bodyBottom;
			widget.active = item.enabled() && !saving;
			if (!widget.visible && getFocused() == widget) setFocused(null);
		}
	}

	private Group parentOf(Group group) {
		List<String> path = group.path().subList(0, group.path().size() - 1);
		return findGroup(path);
	}

	private Group findGroup(List<String> path) {
		return groups.stream().filter(g -> g.path().equals(path)).findFirst().orElseThrow();
	}

	private void open(Group group, Entry entry) {
		if (!group.path().get(0).equals(selected.path().get(0))) navScroll = 0;
		selected = group;
		showNavigation = false;
		scroll = 0;
		query = "";
		jumpTo = entry;
		rebuildWidgets();
	}

	private Object displayValue(Entry entry) {
		Draft draft = drafts.get(entry);
		return draft != null && draft.value() != null ? draft.value() : entry.currentValue();
	}

	private boolean invalid(Entry entry) {
		Draft draft = drafts.get(entry);
		return draft != null && draft.value() == null;
	}

	private void stage(Entry entry, Draft draft) {
		if (Objects.equals(entry.currentValue(), draft.value())) drafts.remove(entry);
		else drafts.put(entry, draft);
		notice = null;
		saveFailed = false;
		updateButtons();
	}

	private boolean editable() {
		return ReliquaryConfigEntries.loaded() && (minecraft.getConnection() == null
				|| minecraft.getSingleplayerServer() != null);
	}

	private void updateButtons() {
		if (apply == null || discard == null) return;
		boolean valid = drafts.values().stream().noneMatch(draft -> draft.value() == null);
		apply.active = editable() && !saving && !drafts.isEmpty() && valid;
		discard.active = !saving && !drafts.isEmpty();
		if (!valid) apply.setTooltip(Tooltip.create(tr("invalid_drafts")));
		else apply.setTooltip(null);
	}

	private void applyChanges() {
		if (!apply.active) return;
		var game = minecraft;
		Map<Entry, Object> updates = new LinkedHashMap<>();
		drafts.forEach((entry, draft) -> updates.put(entry, draft.value()));
		saving = true;
		rebuildWidgets();
		Runnable save = () -> {
			boolean success;
			try {
				ReliquaryConfigEntries.save(updates);
				success = true;
			} catch (RuntimeException failure) {
				SummyReliquary.LOGGER.error("Failed to save SR settings", failure);
				success = false;
			}
			boolean saved = success;
			game.execute(() -> {
				saving = false;
				saveFailed = !saved;
				if (saved) drafts.clear();
				notice = tr(saved ? "saved" : "save_failed");
				if (game.screen == this) rebuildWidgets();
			});
		};
		// 单人世界运行中由集成服务端写入，下一次游戏结算就能读取新值。
		var server = game.getSingleplayerServer();
		if (server == null) save.run();
		else server.execute(save);
	}

	@Override
	public void tick() {
		if (refreshSearch) {
			refreshSearch = false;
			scroll = 0;
			if (narrow) {
				for (Placement item : navigation) removeWidget(item.widget());
				navigation.clear();
			}
			buildContent();
		}
	}

	@Override
	public void onClose() {
		if (saving) return;
		if (drafts.isEmpty()) {
			minecraft.setScreen(parent);
		} else {
			minecraft.setScreen(new ConfirmScreen(discarded -> minecraft.setScreen(discarded ? parent : this),
					tr("confirm_title"), tr("confirm_message"), tr("discard"), tr("continue_editing")));
		}
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (hasControlDown() && keyCode == GLFW.GLFW_KEY_F) {
			setFocused(search);
			return true;
		}
		if (getFocused() != search && (keyCode == GLFW.GLFW_KEY_PAGE_UP || keyCode == GLFW.GLFW_KEY_PAGE_DOWN)) {
			moveScroll(narrow && showNavigation || navigation.stream().anyMatch(item -> item.widget() == getFocused()),
					(keyCode == GLFW.GLFW_KEY_PAGE_UP ? -1 : 1) * Math.max(20, bodyBottom - bodyTop - 15));
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
		if (mouseX < left || mouseX >= right || mouseY < bodyTop || mouseY >= bodyBottom || vertical == 0) return false;
		return moveScroll(showNavigation || (!narrow && mouseX < contentLeft), (int) Math.round(-vertical * 28));
	}

	private boolean moveScroll(boolean nav, int amount) {
		if (nav) {
			int previous = navScroll;
			navScroll = Mth.clamp(navScroll + amount, 0, maxScroll(navHeight, bodyTop));
			updatePlacements(navigation, navScroll);
			return navScroll != previous;
		}
		int previous = scroll;
		scroll = Mth.clamp(scroll + amount, 0, maxScroll(contentHeight, contentTop));
		updatePlacements(editors, scroll);
		return scroll != previous;
	}

	private int maxScroll(int size, int top) {
		return Math.max(0, size - (bodyBottom - top));
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (button == 0) {
			Scrollbar track = scrollbarAt(mouseX, mouseY);
			if (track != null) {
				dragging = track;
				dragScrollbar(mouseY);
				return true;
			}
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
		if (button == 0 && dragging != null) {
			dragScrollbar(mouseY);
			return true;
		}
		return super.mouseDragged(mouseX, mouseY, button, dx, dy);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		if (button == 0 && dragging != null) {
			dragging = null;
			return true;
		}
		return super.mouseReleased(mouseX, mouseY, button);
	}

	private Scrollbar scrollbarAt(double x, double y) {
		if ((!narrow || showNavigation) && x >= left + navWidth - 9 && x < left + navWidth
				&& y >= bodyTop && y < bodyBottom && maxScroll(navHeight, bodyTop) > 0) {
			return new Scrollbar(true, bodyTop, navHeight, navScroll);
		}
		if (!(narrow && showNavigation) && x >= right - 9 && x < right
				&& y >= contentTop && y < bodyBottom && maxScroll(contentHeight, contentTop) > 0) {
			return new Scrollbar(false, contentTop, contentHeight, scroll);
		}
		return null;
	}

	private void dragScrollbar(double y) {
		int viewport = bodyBottom - dragging.top();
		int thumb = scrollbarThumb(viewport, dragging.total());
		double ratio = (y - dragging.top() - thumb / 2.0) / Math.max(1, viewport - thumb);
		int position = (int) Math.round(ratio * maxScroll(dragging.total(), dragging.top()));
		moveScroll(dragging.navigation(), position - (dragging.navigation() ? navScroll : scroll));
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		// 正文与背景一起绘制，避免原版的模糊步骤覆盖已绘制的文字。
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(0, 0, width, height, BACKGROUND);
		graphics.fill(left, top + 1, right, top + 3, palette.accent());
		graphics.drawString(font, title, left + 2, top + 11, TEXT);
		boolean drawer = narrow && showNavigation;
		if (!narrow || drawer) {
			graphics.fill(left, bodyTop, left + navWidth, bodyBottom, palette.panel());
			scrollbar(graphics, left + navWidth - 6, new Scrollbar(true, bodyTop, navHeight, navScroll));
		}
		if (!drawer) {
			graphics.fill(contentLeft, bodyTop, right, bodyBottom, palette.panel());
			int crumbY = bodyTop + 8;
			for (FormattedCharSequence line : breadcrumb) {
				graphics.drawString(font, line, contentLeft + 10, crumbY, palette.accent(), false);
				crumbY += font.lineHeight + 1;
			}
			if (!breadcrumb.isEmpty()) {
				graphics.fill(contentLeft + 7, contentTop - 2, right - 8, contentTop - 1, palette.edge());
			}
			graphics.enableScissor(contentLeft, contentTop, right, bodyBottom);
			for (Row row : rows) {
				int y = contentTop + row.y() - scroll;
				if (y + row.height() < contentTop || y > bodyBottom) continue;
				graphics.fill(row.x(), y, row.x() + row.width(), y + row.height(), palette.row());
				if (drafts.containsKey(row.entry())) {
					graphics.fill(row.x(), y, row.x() + 2, y + row.height(), invalid(row.entry()) ? ERROR : palette.accent());
				}
				if (invalid(row.entry())) {
					Component hint = tr("number_range", row.range());
					graphics.drawString(font, hint, row.x() + 8, contentTop + row.errorY() - scroll, ERROR);
				}
			}
			for (Label label : labels) {
				int y = contentTop + label.y() - scroll;
				if (y + font.lineHeight >= contentTop && y <= bodyBottom) {
					graphics.drawString(font, label.text(), label.x(), y, label.color(), false);
				}
			}
			graphics.disableScissor();
			scrollbar(graphics, right - 6, new Scrollbar(false, contentTop, contentHeight, scroll));
		}
		drawStatus(graphics);
		super.render(graphics, mouseX, mouseY, partialTick);
	}

	private static int scrollbarThumb(int viewport, int total) {
		return Math.min(viewport, Math.max(9, viewport * viewport / total));
	}

	private void scrollbar(GuiGraphics graphics, int x, Scrollbar track) {
		int viewport = bodyBottom - track.top();
		if (track.total() <= viewport || viewport < 1) return;
		int thumb = scrollbarThumb(viewport, track.total());
		int y = track.top() + track.position() * (viewport - thumb) / (track.total() - viewport);
		graphics.fill(x, track.top() + 1, x + 3, bodyBottom - 1, palette.edge());
		graphics.fill(x, y, x + 3, y + thumb, palette.accent());
	}

	private void drawStatus(GuiGraphics graphics) {
		long invalidCount = drafts.values().stream().filter(draft -> draft.value() == null).count();
		Component status;
		if (saving) status = tr("saving");
		else if (!ReliquaryConfigEntries.loaded()) status = tr("unavailable");
		else if (!editable()) status = tr("remote");
		else if (invalidCount > 0) status = tr("invalid_count", invalidCount);
		else if (!drafts.isEmpty()) status = tr("pending_count", drafts.size());
		else status = notice == null ? tr("local") : notice;
		int y = bodyBottom + 6;
		for (FormattedCharSequence line : font.split(status, right - left - 4)) {
			graphics.drawString(font, line, left + 2, y, invalidCount > 0 || saveFailed ? ERROR : MUTED, false);
			y += font.lineHeight;
		}
	}

	private static Component description(String translation) {
		String key = translation + ".description";
		return Language.getInstance().has(key) ? Component.translatable(key) : null;
	}

	private Component playerDescription(String translation, String comment) {
		Component translated = description(translation);
		if (translated != null) return translated;
		if (!chinese || comment == null) return null;
		// Loader 会给注释追加默认值与范围，界面改用本地化的提示。
		String text = String.join("\n", comment.lines().map(String::stripLeading).filter(line -> !line.startsWith("Range:")
				&& !line.startsWith("Default:") && !line.startsWith("Allowed Values:")).toList()).strip();
		return text.isBlank() ? null : Component.literal(text);
	}

	private static Component untranslatedUnit(Entry entry) {
		String comment = entry.spec().getComment();
		if (comment == null) return null;
		String unit;
		if (comment.contains("（%）")) unit = "percent";
		else if (comment.contains("（秒）")) unit = "seconds";
		else if (comment.contains("（游戏刻）")) unit = "ticks";
		else if (comment.contains("（格）")) unit = "blocks";
		else return null;
		return tr("unit_label", tr("unit." + unit));
	}

	private Component breadcrumb(List<String> path) {
		StringBuilder text = new StringBuilder();
		for (int i = 1; i <= path.size(); i++) {
			if (i > 1) text.append(" / ");
			List<String> prefix = path.subList(0, i);
			text.append(groupTitle(findGroup(prefix)).getString());
		}
		return Component.literal(text.toString());
	}

	private static Component groupTitle(Group group) {
		String title = Component.translatable(group.translation()).getString().replaceFirst("^\\d{2} ", "");
		return Component.literal(title);
	}

	private static Component entryTitle(Entry entry) {
		return Component.translatable(entry.spec().getTranslationKey());
	}

	private Component entryDetails(Entry entry) {
		var detail = Component.empty();
		Component description = playerDescription(entry.spec().getTranslationKey(), entry.spec().getComment());
		if (description != null) detail.append(description).append("\n");
		detail.append(tr("default_value", formattedValue(entry, entry.spec().getDefault())));
		if (!entry.range().isEmpty()) detail.append("\n").append(tr("number_range", entry.range()));
		return detail.append("\n").append(Component.literal(entry.key()));
	}

	private static boolean isHudLayout(Entry entry) {
		return entry.path().get(entry.path().size() - 1).equals("soul_heart_hud_layout");
	}

	private static String normalizeLayout(Object value) {
		String raw = value.toString().strip().toLowerCase(Locale.ROOT);
		return HUD_LAYOUTS.contains(raw) ? raw : "auto";
	}

	private static Component layoutTitle(Object value) {
		return tr("hud." + normalizeLayout(value));
	}

	private static Component formattedValue(Entry entry, Object value) {
		if (value instanceof Boolean enabled) return tr(enabled ? "on" : "off");
		if (value instanceof List<?> list) return tr("list_count", list.size());
		if (isHudLayout(entry)) return layoutTitle(value);
		return Component.literal(value.toString());
	}

	private static String listText(List<?> list) {
		return String.join("\n", list.stream().map(Object::toString).toList());
	}

	private static ItemStack icon(String root) {
		return new ItemStack(switch (root) {
			case "general" -> SummyReliquary.HUMBLEING_BUNDLE.get();
			case "combat_rules" -> SummyReliquary.TRINITY.get();
			case "sins_and_virtues" -> SummyReliquary.DUALITY_STAT.get();
			case "angel_path" -> SummyReliquary.THE_HALO.get();
			case "demon_path" -> SummyReliquary.DEVIL_CROWN.get();
			default -> SummyReliquary.HOLY_SPEAR.get();
		});
	}

	private int buttonWidth(Component label) {
		return Math.max(48, font.width(label) + 14);
	}

	private ThemedButton button(int x, int y, int width, Component label, Kind kind, Button.OnPress action) {
		return new ThemedButton(x, y, width, label, action, kind, false, ItemStack.EMPTY);
	}

	private static Component tr(String key, Object... arguments) {
		return Component.translatable(KEY + key, arguments);
	}

	private record Palette(int accent, int panel, int row, int selected, int edge) {
	}

	private record Draft(String text, Object value) {
	}

	private record Placement(AbstractWidget widget, int y, boolean enabled) {
	}

	private record Row(Entry entry, int y, int height, int x, int width, int errorY, String range) {
	}

	private record Scrollbar(boolean navigation, int top, int total, int position) {
	}

	private record Label(int x, int y, FormattedCharSequence text, int color) {
	}

	private enum Kind {
		NORMAL, SELECTED, PRIMARY
	}

	private final class ThemedButton extends Button {
		private Kind kind;
		private Component narrationContext;
		private final boolean alignLeft;
		private final ItemStack icon;

		private ThemedButton(int x, int y, int width, Component label, OnPress action,
							 Kind kind, boolean alignLeft, ItemStack icon) {
			this(x, y, width, label, action, kind, alignLeft, icon, BUTTON_HEIGHT);
		}

		private ThemedButton(int x, int y, int width, Component label, OnPress action,
							 Kind kind, boolean alignLeft, ItemStack icon, int height) {
			super(Button.builder(label, action).bounds(x, y, width, height));
			this.kind = kind;
			this.alignLeft = alignLeft;
			this.icon = icon;
		}

		@Override
		protected MutableComponent createNarrationMessage() {
			if (narrationContext == null) return super.createNarrationMessage();
			return wrapDefaultNarrationMessage(Component.empty().append(narrationContext).append(", ").append(getMessage()));
		}

		@Override
		protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
			int x = getX(), y = getY();
			boolean highlighted = isHoveredOrFocused() || kind != Kind.NORMAL;
			int border = (isHoveredOrFocused() && active) || kind == Kind.SELECTED ? palette.accent() : palette.edge();
			boolean primary = active && kind == Kind.PRIMARY;
			int fill = primary ? palette.accent() : highlighted && active ? palette.selected() : palette.row();
			int color = primary ? BACKGROUND : active ? TEXT : MUTED;
			graphics.fill(x, y, x + getWidth(), y + getHeight(), border);
			graphics.fill(x + 1, y + 1, x + getWidth() - 1, y + getHeight() - 1, fill);
			int indent = icon.isEmpty() ? 6 : 25;
			if (!icon.isEmpty()) graphics.renderItem(icon, x + 4, y + (getHeight() - 16) / 2);
			if (alignLeft && font.width(getMessage()) <= getWidth() - indent - 5) {
				graphics.drawString(font, getMessage(), x + indent, y + (getHeight() - 8) / 2, color, false);
			} else {
				renderScrollingString(graphics, font, getMessage(), x + indent, y,
						x + getWidth() - 5, y + getHeight(), color);
			}
		}
	}

	private static final class ListEditor extends Screen {
		private final ReliquaryConfigScreen owner;
		private final Entry entry;
		private final String original;
		private String text;
		private final Component hint;
		private int x, y, panelWidth;

		private ListEditor(ReliquaryConfigScreen owner, Entry entry, String text) {
			super(entryTitle(entry));
			this.owner = owner;
			this.entry = entry;
			this.original = text;
			this.text = text;
			this.hint = tr("list_hint", entry.key().endsWith(".kill_weights") ? "minecraft:zombie=2" : listExample(entry));
		}

		private static String listExample(Entry entry) {
			return entry.key().endsWith(".frame_damage_ids") ? "minecraft:cactus" : "minecraft:zombie";
		}

		@Override
		protected void init() {
			panelWidth = Math.min(510, width - 24);
			x = (width - panelWidth) / 2;
			y = Math.max(9, (height - 335) / 2);
			int topOfInput = y + 23 + font.split(hint, panelWidth - 6).size() * (font.lineHeight + 2);
			MultiLineEditBox input = addRenderableWidget(new MultiLineEditBox(font, x, topOfInput,
					panelWidth, height - y - topOfInput - 56, Component.empty(), title));
			input.setValue(text);
			input.setValueListener(value -> text = value);
			setInitialFocus(input);
			int apply = owner.buttonWidth(tr("done"));
			addRenderableWidget(owner.button(x + panelWidth - apply, height - y - BUTTON_HEIGHT,
					apply, tr("done"), Kind.PRIMARY, b -> {
						if (!text.equals(original)) {
							List<String> entries = text.lines().map(String::strip).filter(line -> !line.isEmpty()).toList();
							if (!entry.accepts(entries)) return;
							owner.stage(entry, new Draft(null, entries));
						}
						onClose();
					}));
			addRenderableWidget(owner.button(x, height - y - BUTTON_HEIGHT, owner.buttonWidth(tr("cancel")),
					tr("cancel"), Kind.NORMAL, b -> onClose()));
		}

		@Override
		public void onClose() {
			minecraft.setScreen(owner);
		}

		@Override
		public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
			// 正文与背景一起绘制，避免原版的模糊步骤覆盖已绘制的文字。
		}

		@Override
		public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
			graphics.fill(0, 0, width, height, BACKGROUND);
			graphics.drawString(font, title, x, y + 3, TEXT);
			int lineY = y + 17;
			for (FormattedCharSequence line : font.split(hint, panelWidth - 6)) {
				graphics.drawString(font, line, x, lineY, MUTED, false);
				lineY += font.lineHeight + 2;
			}
			super.render(graphics, mouseX, mouseY, partialTick);
		}
	}
}
