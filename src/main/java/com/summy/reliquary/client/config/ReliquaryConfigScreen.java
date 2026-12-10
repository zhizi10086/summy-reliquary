package com.summy.reliquary.client.config;

import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.client.EffectPalette;
import com.summy.reliquary.client.EffectPreviewRenderer;
import com.summy.reliquary.config.ReliquaryClientConfig;
import com.summy.reliquary.client.config.ReliquaryConfigEntries.Entry;
import com.summy.reliquary.client.config.ReliquaryConfigEntries.Group;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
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
	private static final int ROW_GAP = 1;
	private static final int BUTTON_HEIGHT = 21;
	private static final List<String> ROOTS = List.of("general", "combat_rules", "sins_and_virtues",
			"angel_path", "demon_path", "covenants_and_weapons", "effects");
	private static final List<String> HUD_LAYOUTS = List.of("auto", "vanilla", "single_row", "classic_row");
	private static final Palette NEUTRAL = new Palette(0xFFB9C8D7, 0xFF1D242D, 0xFF2B3541, 0xFF303E4E, 0xFF687C92);
	private static final Palette ANGEL = new Palette(0xFFE1C488, 0xFF25231F, 0xFF352E23, 0xFF463825, 0xFF9B8052);
	private static final Palette DEMON = new Palette(0xFFE5A09E, 0xFF2A2025, 0xFF39282E, 0xFF4B2B34, 0xFFAA686D);

	private final Screen parent;
	private final List<Group> roots;
	private final List<Group> groups = new ArrayList<>();
	private final List<Entry> entries;
	private final Map<Entry, Draft> drafts = new LinkedHashMap<>();
	private final List<Placement> navigation = new ArrayList<>();
	private final List<Placement> editors = new ArrayList<>();
	private final List<Row> rows = new ArrayList<>();
	private final List<Label> labels = new ArrayList<>();
	private final List<ColorSwatch> colorSwatches = new ArrayList<>();
	private Group selected;
	private static final String LIGHT_MODE = "config.summy_reliquary.option.effects.near_light_mode";
	private final EffectPreviewRenderer effectPreview = new EffectPreviewRenderer();
	private ReliquaryClientConfig.Effect previewEffect;
	private PaletteColorPicker picker;
	private GuiEventListener pendingWidgetFocus;
	private Entry pickerEntry;
	private Draft beforePicker;
	private Dropdown dropdown;
	private Button previewPlay;
	private boolean previewOpened, previewPlaying, previewLight, previewOriginal;
	private long previewClock;
	private float previewTick;
	private int palettePreviewY, effectPreviewY, previewX, previewWidth, previewHeight;
	private Palette palette = NEUTRAL;
	private EditBox search;
	private Button apply;
	private Button discard;
	private Button resetAll;
	private Button up;
	private List<FormattedCharSequence> breadcrumb = List.of();
	private Component groupTooltip;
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
	private Entry selectedEntry;

	public ReliquaryConfigScreen(Screen parent) {
		super(tr("title"));
		this.parent = parent;
		List<Group> specGroups = ReliquaryConfigEntries.groups();
		roots = ROOTS.stream().flatMap(key -> specGroups.stream().filter(group -> group.path().get(0).equals(key))).toList();
		for (Group group : roots) collect(group);
		entries = groups.stream().flatMap(group -> group.entries().stream()).toList();
		selected = roots.get(0);
	}

	private void collect(Group group) {
		groups.add(group);
		group.children().forEach(this::collect);
	}

	@Override
	protected void init() {
		closeDropdown(false);
		navigation.clear();
		editors.clear();
		rows.clear();
		labels.clear();
		colorSwatches.clear();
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
			selectedEntry = null;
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
					pickerEntry = null;
					beforePicker = null;
					closeDropdown(false);
					notice = tr("discarded");
					saveFailed = false;
					rebuildWidgets();
				}));
		int backWidth = buttonWidth(tr("back"));
		addRenderableWidget(button(left + 1, apply.getY(), backWidth, tr("back"), Kind.NORMAL, b -> onClose()));
		resetAll = addRenderableWidget(button(left + backWidth + 7, apply.getY(), buttonWidth(tr("reset_all")),
				tr("reset_all"), Kind.NORMAL, b -> confirmResetAll()));
		updateButtons();
	}

	private void buildNavigation() {
		if (narrow) {
			int columnWidth = (navWidth - 18) / 2;
			for (int i = 0; i < roots.size(); i++) {
				Group group = roots.get(i);
				Kind kind = selected.path().get(0).equals(group.path().get(0)) ? Kind.PRIMARY : Kind.NORMAL;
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
			Kind kind = selected.path().get(0).equals(group.path().get(0)) ? Kind.PRIMARY : Kind.NORMAL;
			Button button = new ThemedButton(left + 4, 0, navWidth - 14, groupTitle(group),
					b -> open(group, null), kind, true, icon(group.path().get(0)));
			button.setTooltip(Tooltip.create(groupTitle(group)));
			place(navigation, button, y, true);
			y += BUTTON_HEIGHT + 3;
		}
		navHeight = y;
		navScroll = Mth.clamp(navScroll, 0, maxScroll(navHeight, bodyTop));
		updatePlacements(navigation, navScroll);
	}

	private void buildContent() {
		closeDropdown(false);
		for (Placement item : editors) {
			if (getFocused() == item.widget()) setFocused(null);
			removeWidget(item.widget());
		}
		editors.clear();
		rows.clear();
		labels.clear();
		colorSwatches.clear();
		int y = 5;
		palettePreviewY = -1;
		effectPreviewY = -1;
		previewPlay = null;
		picker = null;
		previewEffect = query.isBlank() && selected.path().size() == 3
				&& selected.path().subList(0, 2).equals(List.of("effects", "colors"))
				? ReliquaryClientConfig.Effect.valueOf(selected.path().get(2).toUpperCase(Locale.ROOT)) : null;
		int textLeft = contentLeft + 10;
		int bodyWidth = right - contentLeft - 22;
		up.visible = query.isBlank() && selected.path().size() > 1 && !(narrow && showNavigation);
		breadcrumb = query.isBlank() ? font.split(breadcrumb(selected.path()),
				Math.max(1, bodyWidth - (up.visible ? up.getWidth() + 4 : 0))) : List.of();
		contentTop = breadcrumb.isEmpty() ? bodyTop : bodyTop + 9
				+ Math.max(up.visible ? BUTTON_HEIGHT : 0, breadcrumb.size() * (font.lineHeight + 1));
		groupTooltip = null;
		if (query.isBlank()) {
			Component description = playerDescription(selected.translation(), selected.comment());
			if (description != null) {
				if (selected.children().isEmpty()) groupTooltip = description;
				else y = label(textLeft, y, description, bodyWidth, MUTED) + 8;
			}
			int editorWidth = bodyWidth;
			boolean dock = previewEffect != null && previewOpened && bodyWidth >= 405;
			if (dock) {
				previewWidth = Math.min(290, bodyWidth * 45 / 100);
				editorWidth -= previewWidth + 9;
			}
			if (previewEffect != null) {
				palettePreviewY = y;
				y += 42;
			}
			for (Entry entry : selected.entries()) y = addEntry(entry, y, editorWidth);
			if (previewEffect != null) {
				int previewBottom = addEffectPreview(dock ? y : y + 4, dock ? 5 : y + 4,
						textLeft + (dock ? editorWidth + 9 : 0), dock ? previewWidth : bodyWidth);
				y = Math.max(y, previewBottom);
			}
			for (Group child : selected.children()) {
				Component title = groupTitle(child);
				Button link = new ThemedButton(textLeft, 0, bodyWidth, title,
						b -> open(child, null), Kind.NORMAL, true, ItemStack.EMPTY);
				place(editors, link, y, true);
				y += BUTTON_HEIGHT + 4;
			}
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
		List<String> options = dropdownOptions(entry);
		int resetSpace = Math.max(buttonWidth(tr("reset")), buttonWidth(tr("at_default")));
		for (String option : options) {
			controlWidth = Math.max(controlWidth, Math.min(bodyWidth - resetSpace - 34,
					buttonWidth(dropdownTitle(entry, option)) + 13));
		}
		int resetWidth = Math.max(buttonWidth(tr("reset")), buttonWidth(tr("at_default")));
		int available = bodyWidth - 16;
		int titleWidth = available - controlWidth - resetWidth - 13;
		boolean stacked = titleWidth < 105;
		if (stacked) titleWidth = available;
		Object current = displayValue(entry);
		MutableComponent title = entryTitle(entry).copy();
		Component unit = current instanceof Number ? unit(entry) : null;
		if (unit != null) title.append(" (").append(unit).append(")");
		List<FormattedCharSequence> lines = font.split(title, titleWidth);
		int lineSpacing = font.lineHeight + 2;
		int textHeight = lines.size() * lineSpacing - 2;
		int rowHeight = (stacked ? textHeight + BUTTON_HEIGHT + 3 : Math.max(textHeight, BUTTON_HEIGHT)) + 4;
		int textY = y + (stacked ? 2 : (rowHeight - textHeight) / 2);
		for (FormattedCharSequence line : lines) {
			labels.add(new Label(inner, textY, line, TEXT));
			textY += lineSpacing;
		}
		int editY = y + (stacked ? textHeight + 5 : (rowHeight - BUTTON_HEIGHT) / 2);
		int resetX = x + bodyWidth - 8 - resetWidth;
		int controlX = stacked ? inner : resetX - 5 - controlWidth;

		AbstractWidget control;
		boolean color = isPaletteColor(entry);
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
		} else if (!options.isEmpty()) {
			String chosen = dropdownValue(entry, current);
			control = button(controlX, 0, controlWidth,
					dropdownTitle(entry, chosen).copy().append(" ▾"), Kind.NORMAL, b -> {
						dropdown = new Dropdown(entry, b, options);
						String value = dropdownValue(entry, displayValue(entry));
						b.setMessage(dropdownTitle(entry, value).copy().append(" ▴"));
						dropdown.focusChoice(dropdown.focus);
					});
		} else {
			EditBox field = new EditBox(font, controlX + 1, 0, controlWidth - (color ? 24 : 1),
					BUTTON_HEIGHT, entryTitle(entry));
			field.setMaxLength(40);
			field.setEditable(editable(entry) && !saving);
			Draft pending = drafts.get(entry);
			field.setValue(pending != null && pending.text() != null ? pending.text() : String.valueOf(current));
			field.setResponder(value -> {
				Object parsed = current instanceof String
						? (entry.accepts(value) ? value : null)
						: entry.parseNumber(value);
				field.setTextColor(parsed == null ? ERROR : TEXT);
				stage(entry, new Draft(value, parsed));
				if (parsed instanceof String hex && picker != null && pickerEntry == entry) {
					picker.setColor(ReliquaryClientConfig.rgb(hex));
				}
			});
			field.setTextColor(invalid(entry) ? ERROR : TEXT);
			control = field;
		}
		if (control instanceof ThemedButton button) button.narrationContext = entryTitle(entry);
		control.setTooltip(Tooltip.create(entryDetails(entry)));
		place(editors, control, editY, editable(entry));
		if (color) {
			var swatch = button(controlX + controlWidth - 21, 0, 21, Component.literal("■"), Kind.NORMAL, b -> {
				if (pickerEntry == entry) {
					closeColorPicker(false);
					return;
				}
				pickerEntry = entry;
				beforePicker = drafts.get(entry);
				rebuildWidgets();
				reveal(y + rowHeight, picker.getHeight() + BUTTON_HEIGHT + 4);
				focusControl(picker);
			});
			swatch.narrationContext = entryTitle(entry);
			swatch.setTooltip(Tooltip.create(tr("palette_pick")));
			place(editors, swatch, editY, editable(entry));
			colorSwatches.add(new ColorSwatch(entry, swatch));
		}

		ThemedButton reset = button(resetX, 0, resetWidth, tr("at_default"), Kind.QUIET, b -> {
			stage(entry, new Draft(null, entry.spec().getDefault()));
			rebuildWidgets();
		});
		reset.narrationContext = entryTitle(entry);
		reset.setTooltip(Tooltip.create(tr("default_value", formattedValue(entry, entry.spec().getDefault()))));
		place(editors, reset, editY, editable(entry));

		rows.add(new Row(entry, control, reset, y, rowHeight, x, bodyWidth, inner + titleWidth,
				stacked ? editY : y + rowHeight));
		int next = y + rowHeight + ROW_GAP;
		if (pickerEntry == entry && control instanceof EditBox field) {
			int pickerHeight = Math.min(PaletteColorPicker.HEIGHT, Math.max(33, bodyBottom - contentTop - 24));
			picker = new PaletteColorPicker(x, 0, bodyWidth, pickerHeight, entryTitle(entry),
					previewColor(entry, true), rgb -> field.setValue(PaletteColorPicker.hex(rgb)));
			place(editors, picker, next, editable(entry));
			next += pickerHeight + 2;
			int cancelWidth = buttonWidth(tr("palette_picker_cancel"));
			place(editors, button(x + bodyWidth - cancelWidth, 0, cancelWidth, tr("palette_picker_cancel"),
					Kind.NORMAL, b -> closeColorPicker(true)), next, editable(entry));
			int doneWidth = buttonWidth(tr("palette_picker_done"));
			place(editors, button(x + bodyWidth - cancelWidth - doneWidth - 4, 0, doneWidth, tr("palette_picker_done"),
					Kind.PRIMARY, b -> closeColorPicker(false)), next, editable(entry));
			next += BUTTON_HEIGHT + 2;
		}
		return next;
	}

	private void focusControl(GuiEventListener control) {
		pendingWidgetFocus = control;
		setFocused(control);
	}

	private void closeDropdown(boolean returnFocus) {
		if (dropdown == null) return;
		Dropdown closing = dropdown;
		dropdown = null;
		if (closing.choices.contains(getFocused())) setFocused(null);
		closing.choices.forEach(this::removeWidget);
		String value = dropdownValue(closing.entry, displayValue(closing.entry));
		closing.trigger.setMessage(dropdownTitle(closing.entry, value).copy().append(" ▾"));
		if (returnFocus) setFocused(closing.trigger);
	}

	private void focusRow(Entry entry) {
		for (Row row : rows) {
			if (row.entry() == entry) {
				reveal(row.y(), row.height());
				focusControl(row.control());
				return;
			}
		}
	}

	private void reveal(int y, int size) {
		int available = bodyBottom - contentTop;
		int target = y < scroll || size > available ? y : Math.max(scroll, y + size - available);
		moveScroll(false, target - scroll);
	}

	private void closeColorPicker(boolean cancel) {
		Entry entry = pickerEntry;
		if (cancel && beforePicker == null) drafts.remove(entry);
		if (cancel && beforePicker != null) drafts.put(entry, beforePicker);
		pickerEntry = null;
		beforePicker = null;
		rebuildWidgets();
		focusRow(entry);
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
		widget.active = enabled && !saving;
		items.add(new Placement(addRenderableWidget(widget), y));
	}

	private void updatePlacements(List<Placement> items, int offset) {
		int top = items == navigation ? bodyTop : contentTop;
		for (Placement item : items) {
			AbstractWidget widget = item.widget();
			int y = top + item.y() - offset;
			widget.setY(y);
			widget.visible = y >= top && y + widget.getHeight() <= bodyBottom;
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
		pickerEntry = null;
		beforePicker = null;
		closeDropdown(false);
		previewOpened = false;
		previewPlaying = false;
		previewTick = 0;
		if (!group.path().get(0).equals(selected.path().get(0))) navScroll = 0;
		selected = group;
		showNavigation = false;
		scroll = 0;
		query = "";
		jumpTo = entry;
		selectedEntry = entry;
		rebuildWidgets();
	}

	@Override
	public void setFocused(GuiEventListener focus) {
		super.setFocused(focus);
		if (focus == null) return;
		for (Row row : rows) {
			if (row.control() == focus || row.reset() == focus) {
				selectedEntry = row.entry();
				break;
			}
		}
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
		selectedEntry = entry;
		if (Objects.equals(entry.currentValue(), draft.value())) drafts.remove(entry);
		else drafts.put(entry, draft);
		notice = null;
		saveFailed = false;
		updateButtons();
	}

	private boolean remoteConnection() {
		return minecraft.getConnection() != null && minecraft.getSingleplayerServer() == null;
	}

	private boolean editable(Entry entry) {
		return entry.owner().isLoaded() && (entry.localOnly() || !remoteConnection());
	}

	private void updateButtons() {
		if (apply == null || discard == null || resetAll == null) return;
		boolean valid = drafts.values().stream().noneMatch(draft -> draft.value() == null);
		apply.active = !saving && !drafts.isEmpty() && valid && drafts.keySet().stream().allMatch(this::editable);
		discard.active = !saving && !drafts.isEmpty();
		resetAll.active = !saving && entries.stream().anyMatch(entry -> editable(entry) && canReset(entry));
		for (Row row : rows) {
			boolean changed = canReset(row.entry());
			row.reset().active = !saving && editable(row.entry()) && changed;
			row.reset().setMessage(tr(changed ? "reset" : "at_default"));
			row.reset().kind = changed ? Kind.SELECTED : Kind.QUIET;
			if (!row.reset().active && getFocused() == row.reset()) setFocused(null);
		}
		if (!valid) apply.setTooltip(Tooltip.create(tr("invalid_drafts")));
		else apply.setTooltip(null);
	}

	private boolean canReset(Entry entry) {
		return invalid(entry) || !Objects.equals(displayValue(entry), entry.spec().getDefault());
	}

	private void confirmResetAll() {
		if (!resetAll.active) return;
		minecraft.setScreen(new ConfirmScreen(confirmed -> {
			if (confirmed && !saving) {
				// 重新生成默认值草稿，直接丢弃旧草稿中的改动和无效输入。
				drafts.clear();
				for (Entry entry : entries) {
					Object defaultValue = entry.spec().getDefault();
					if (editable(entry) && !Objects.equals(defaultValue, entry.currentValue())) {
						drafts.put(entry, new Draft(null, defaultValue));
					}
				}
				saveFailed = false;
				notice = drafts.isEmpty() ? tr("all_defaults") : null;
			}
			minecraft.setScreen(this);
		}, tr("reset_all_title"), tr(remoteConnection() ? "reset_all_message_remote" : "reset_all_message"),
				tr("reset_all_confirm"), tr("cancel")));
	}

	private void applyChanges() {
		if (!apply.active) return;
		pickerEntry = null;
		beforePicker = null;
		closeDropdown(false);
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
		// 单人世界的玩法配置由集成服务端写入，纯特效设置留在客户端保存。
		var server = game.getSingleplayerServer();
		if (server != null && updates.keySet().stream().anyMatch(entry -> !entry.localOnly())) server.execute(save);
		else save.run();
	}

	@Override
	public void tick() {
		if (refreshSearch) {
			refreshSearch = false;
			if (!query.isBlank()) {
				pickerEntry = null;
				beforePicker = null;
				closeDropdown(false);
				previewPlaying = false;
			}
			scroll = 0;
			if (narrow) {
				for (Placement item : navigation) removeWidget(item.widget());
				navigation.clear();
			}
			buildContent();
			updateButtons();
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
		if (dropdown != null) {
			switch (keyCode) {
				case GLFW.GLFW_KEY_ESCAPE -> closeDropdown(true);
				case GLFW.GLFW_KEY_UP -> dropdown.move(-1);
				case GLFW.GLFW_KEY_DOWN -> dropdown.move(1);
				case GLFW.GLFW_KEY_TAB -> dropdown.move(hasShiftDown() ? -1 : 1);
				case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> dropdown.choose(dropdown.focus);
				default -> { return false; }
			}
			return true;
		}
		if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
			if (pickerEntry != null) {
				closeColorPicker(true);
				return true;
			}
		}
		if (hasControlDown() && keyCode == GLFW.GLFW_KEY_F) {
			setFocused(search);
			return true;
		}
		if (getFocused() != search && (keyCode == GLFW.GLFW_KEY_PAGE_UP || keyCode == GLFW.GLFW_KEY_PAGE_DOWN)) {
			moveScroll(narrow && showNavigation || navigation.stream().anyMatch(item -> item.widget() == getFocused()),
					(keyCode == GLFW.GLFW_KEY_PAGE_UP ? -1 : 1) * Math.max(20, bodyBottom - bodyTop - 15));
			return true;
		}
		boolean handled = super.keyPressed(keyCode, scanCode, modifiers);
		if (dropdown != null) dropdown.focusChoice(dropdown.focus);
		return handled;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
		if (dropdown != null) {
			if (vertical != 0 && dropdown.contains(mouseX, mouseY) && dropdown.maxOffset() > 0) {
				dropdown.scroll(vertical > 0 ? -1 : 1);
			}
			return true;
		}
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
		if (dropdown != null) {
			if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
				for (ThemedButton choice : dropdown.choices) {
					if (choice.mouseClicked(mouseX, mouseY, button)) return true;
				}
				closeDropdown(true);
			}
			return true;
		}
		if (button == 0) {
			Scrollbar track = scrollbarAt(mouseX, mouseY);
			if (track != null) {
				dragging = track;
				dragScrollbar(mouseY);
				return true;
			}
		}
		// 按钮重建列表后，原版事件还会尝试把焦点交回旧控件。
		pendingWidgetFocus = null;
		boolean handled = super.mouseClicked(mouseX, mouseY, button);
		if (dropdown != null) {
			dropdown.focusChoice(dropdown.focus);
		} else if (pendingWidgetFocus != null && children().contains(pendingWidgetFocus)) {
			setFocused(pendingWidgetFocus);
		}
		pendingWidgetFocus = null;
		return handled;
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
		// 背景由本页绘制，避免原版模糊覆盖自绘内容。
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(0, 0, width, height, BACKGROUND);
		graphics.fill(left, top + 1, right, top + 3, palette.accent());
		graphics.drawString(font, title, left + 2, top + 11, TEXT);
		boolean drawer = narrow && showNavigation;
		Component tooltip = null;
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
				if (mouseX >= contentLeft + 10 && mouseX < (up.visible ? up.getX() - 4 : right - 9)
						&& mouseY >= bodyTop && mouseY < contentTop) tooltip = groupTooltip;
			}
			graphics.enableScissor(contentLeft, contentTop, right, bodyBottom);
			if (palettePreviewY >= 0) renderPalettePreview(graphics);
			if (effectPreviewY >= 0) renderEffectPreview(graphics);
			for (Row row : rows) {
				int y = contentTop + row.y() - scroll;
				if (y + row.height() < contentTop || y > bodyBottom) continue;
				boolean selected = row.entry().equals(selectedEntry);
				int rowRight = row.x() + row.width();
				int rowBottom = y + row.height();
				graphics.fill(row.x(), y, rowRight, rowBottom, selected ? palette.selected() : palette.row());
				if (selected) {
					graphics.renderOutline(row.x(), y, row.width(), row.height(), palette.accent());
				}
				if (drafts.containsKey(row.entry())) {
					int edge = selected ? row.x() + 1 : row.x();
					graphics.fill(edge, y + 1, edge + 2, rowBottom - 1, invalid(row.entry()) ? ERROR : palette.accent());
				}
				if (mouseX >= row.x() && mouseX < row.titleRight() && mouseY >= Math.max(y, contentTop)
						&& mouseY < bodyBottom && mouseY < contentTop + row.titleBottom() - scroll) {
					tooltip = entryDetails(row.entry());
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
		for (ColorSwatch swatch : colorSwatches) {
			int rgb = previewColor(swatch.entry(), true);
			swatch.button().setMessage(Component.literal("■").withStyle(style -> style.withColor(rgb)));
		}
		if (dropdown == null) {
			super.render(graphics, mouseX, mouseY, partialTick);
			if (tooltip != null) setTooltipForNextRenderPass(font.split(tooltip, Math.min(250, right - left - 16)));
		} else {
			super.render(graphics, -1, -1, partialTick);
			dropdown.render(graphics, mouseX, mouseY, partialTick);
		}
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
		else if (invalidCount > 0) {
			status = tr("invalid_count", invalidCount);
			// 在底栏显示正在编辑的字段范围，避免输入途中改变行高。
			if (selectedEntry != null && invalid(selectedEntry) && !selectedEntry.range().isEmpty()) {
				status = status.copy().append("  ").append(tr("number_range", selectedEntry.range()));
			}
		}
		else if (!drafts.isEmpty()) status = tr("pending_count", drafts.size());
		else if (notice != null) status = notice;
		else if (remoteConnection()) status = tr("remote");
		else if (entries.stream().noneMatch(this::editable)) status = tr("unavailable");
		else status = tr("local");
		int y = bodyBottom + 6;
		for (FormattedCharSequence line : font.split(status, right - left - 4)) {
			graphics.drawString(font, line, left + 2, y, invalidCount > 0 || saveFailed ? ERROR : MUTED, false);
			y += font.lineHeight;
		}
	}

	private void renderPalettePreview(GuiGraphics graphics) {
		var colorEntries = selected.entries();
		boolean custom = Boolean.TRUE.equals(displayValue(colorEntries.get(0)));
		Entry mainEntry = colorEntries.get(1);
		Entry accentEntry = colorEntries.get(2);
		int main = previewColor(mainEntry, custom);
		int accent = previewColor(accentEntry, custom);
		int x = contentLeft + 10;
		int end = effectPreviewY >= 0 && previewX > x ? previewX - 9 : right - 12;
		int y = contentTop + palettePreviewY - scroll;
		graphics.drawString(font, tr(custom ? "palette_preview" : "palette_original"), x, y, TEXT, false);
		int length = end - x;
		for (int offset = 0; offset < length; offset++) {
			float energy = offset / (float) Math.max(1, length - 1);
			int color = EffectPalette.color(main, accent, energy);
			int column = x + offset;
			int background = (offset / 8) % 2 == 0 ? 0xFFC4C5CA : 0xFF81838D;
			graphics.fill(column, y + 13, column + 1, y + 35, background);
			graphics.fill(column, y + 13, column + 1, y + 24, 0xFF000000 | color);
			graphics.fill(column, y + 24, column + 1, y + 35,
					Math.round((.17F + .68F * energy) * 255F) << 24 | color);
		}
	}

	private int addEffectPreview(int normalY, int y, int x, int availableWidth) {
		int openWidth = buttonWidth(tr("palette_play"));
		if (!previewOpened) {
			place(editors, button(x, 0, openWidth, tr("palette_play"), Kind.NORMAL, b -> {
				previewOpened = true;
				startPreview();
				rebuildWidgets();
				reveal(effectPreviewY - BUTTON_HEIGHT * 2 - 7, previewHeight + BUTTON_HEIGHT * 2 + 8);
			}), normalY, true);
			return normalY + BUTTON_HEIGHT + 4;
		}
		previewX = x;
		previewWidth = availableWidth;
		previewHeight = Math.min(132, Math.max(62, Math.round(availableWidth * 0.50F)));
		int half = (availableWidth - 4) / 2;
		previewPlay = button(x, 0, half, tr(previewPlaying ? "palette_pause" : "palette_play"), Kind.NORMAL, b -> {
			if (!previewPlaying && previewTick >= EffectPreviewRenderer.duration(previewEffect)) startPreview();
			else {
				previewPlaying = !previewPlaying;
				previewClock = System.nanoTime();
			}
			b.setMessage(tr(previewPlaying ? "palette_pause" : "palette_play"));
		});
		place(editors, previewPlay, y, true);
		place(editors, button(x + half + 4, 0, half, tr("palette_replay"), Kind.NORMAL, b -> startPreview()), y, true);
		y += BUTTON_HEIGHT + 2;
		place(editors, button(x, 0, half, tr(previewLight ? "palette_background_light" : "palette_background_dark"),
				Kind.NORMAL, b -> {
			previewLight = !previewLight;
			b.setMessage(tr(previewLight ? "palette_background_light" : "palette_background_dark"));
		}), y, true);
		place(editors, button(x + half + 4, 0, half,
				tr(previewOriginal ? "palette_compare_original" : "palette_compare_draft"), Kind.NORMAL, b -> {
			previewOriginal = !previewOriginal;
			b.setMessage(tr(previewOriginal ? "palette_compare_original" : "palette_compare_draft"));
		}), y, true);
		effectPreviewY = y + BUTTON_HEIGHT + 4;
		return effectPreviewY + previewHeight + 4;
	}

	private void startPreview() {
		previewTick = 0;
		previewClock = System.nanoTime();
		previewPlaying = true;
		if (previewPlay != null) previewPlay.setMessage(tr("palette_pause"));
	}

	private void renderEffectPreview(GuiGraphics graphics) {
		int y = contentTop + effectPreviewY - scroll;
		if (y >= bodyBottom || y + previewHeight <= contentTop) return;
		long now = System.nanoTime();
		if (previewPlaying) {
			float end = EffectPreviewRenderer.duration(previewEffect);
			previewTick = Math.min(end, previewTick + Math.min(1F, (now - previewClock) / 50_000_000F));
			if (previewTick >= end) {
				previewPlaying = false;
				previewPlay.setMessage(tr("palette_play"));
			}
		}
		previewClock = now;
		var colorEntries = selected.entries();
		boolean custom = !previewOriginal && Boolean.TRUE.equals(displayValue(colorEntries.get(0)));
		var colors = previewEffect.renderPalette(custom, previewColor(colorEntries.get(1), custom),
				previewColor(colorEntries.get(2), custom));
		float tick = previewTick;
		if (tick >= EffectPreviewRenderer.duration(previewEffect)) {
			// 播完停在辨色清楚的一帧，便于继续调色。
			tick = switch (previewEffect) {
				case SACRED_VERDICT -> 10;
				case DIVINE_BARRIER, SALVATION, REVELATION, DEMON_FLAME -> 21;
				case HOLY_LIGHT, SPEAR_IMPACT, SHADOW_FINISHER -> 5;
				case HEX_SEAL -> 9;
				case RETREAT_MIST, VENGEFUL_SPIRIT -> 30;
			};
		}
		if (!effectPreview.render(graphics, previewX, y, previewWidth, previewHeight,
				previewEffect, tick, colors, previewLight)) {
			graphics.fill(previewX, y, previewX + previewWidth, y + previewHeight, BACKGROUND);
			graphics.drawCenteredString(font, tr("palette_preview_unavailable"), previewX + previewWidth / 2,
					y + previewHeight / 2, MUTED);
		}
	}

	@Override
	public void removed() {
		effectPreview.close();
		super.removed();
	}

	private int previewColor(Entry entry, boolean custom) {
		Object color = custom ? displayValue(entry) : entry.spec().getDefault();
		String hex = ReliquaryClientConfig.isColor(color) ? (String) color : (String) entry.currentValue();
		return ReliquaryClientConfig.rgb(hex);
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

	private static Component unit(Entry entry) {
		String comment = entry.spec().getComment();
		if (comment == null) return null;
		String unit;
		if (comment.contains("（%）")) unit = "percent";
		else if (comment.contains("（秒）")) unit = "seconds";
		else if (comment.contains("（游戏刻）")) unit = "ticks";
		else if (comment.contains("（格）")) unit = "blocks";
		else return null;
		return tr("unit." + unit);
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
		else {
			Component unit = unit(entry);
			if (unit != null) detail.append(tr("unit_label", unit)).append("\n");
		}
		detail.append(tr("default_value", formattedValue(entry, entry.spec().getDefault())));
		if (!entry.range().isEmpty()) detail.append("\n").append(tr("number_range", entry.range()));
		return detail.append("\n").append(Component.literal(entry.key()));
	}

	private static boolean isHudLayout(Entry entry) {
		return entry.path().get(entry.path().size() - 1).equals("soul_heart_hud_layout");
	}

	private static boolean isPaletteColor(Entry entry) {
		var path = entry.path();
		return path.size() == 4 && path.subList(0, 2).equals(List.of("effects", "colors"))
				&& (path.get(3).equals("main") || path.get(3).equals("accent"));
	}

	private static List<String> dropdownOptions(Entry entry) {
		if (isHudLayout(entry)) return HUD_LAYOUTS;
		if (entry.path().equals(List.of("effects", "near_light_mode"))) {
			return List.of("dimmed", "full", "full_with_first_person");
		}
		return List.of();
	}

	private static String dropdownValue(Entry entry, Object value) {
		String raw = value.toString().strip().toLowerCase(Locale.ROOT);
		List<String> options = dropdownOptions(entry);
		return options.contains(raw) ? raw : options.get(0);
	}

	private static Component dropdownTitle(Entry entry, String value) {
		return isHudLayout(entry) ? tr("hud." + value) : Component.translatable(LIGHT_MODE + "." + value);
	}

	private static Component formattedValue(Entry entry, Object value) {
		if (value instanceof Boolean enabled) return tr(enabled ? "on" : "off");
		if (value instanceof List<?> list) return tr("list_count", list.size());
		if (!dropdownOptions(entry).isEmpty()) return dropdownTitle(entry, dropdownValue(entry, value));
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
			case "effects" -> SummyReliquary.SACRED_VERDICT.get();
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

	private record ColorSwatch(Entry entry, Button button) {}

	private record Draft(String text, Object value) {
	}

	private record Placement(AbstractWidget widget, int y) {
	}

	private record Row(Entry entry, AbstractWidget control, ThemedButton reset, int y, int height, int x, int width,
					   int titleRight, int titleBottom) {
	}

	private record Scrollbar(boolean navigation, int top, int total, int position) {
	}

	private record Label(int x, int y, FormattedCharSequence text, int color) {
	}

	private enum Kind {
		NORMAL, SELECTED, PRIMARY, QUIET
	}

	private final class Dropdown {
		private final Entry entry;
		private final Button trigger;
		private final List<String> options;
		private final List<ThemedButton> choices = new ArrayList<>();
		private final int x, y, menuWidth, visibleCount;
		private int focus, offset;

		private Dropdown(Entry entry, Button trigger, List<String> options) {
			this.entry = entry;
			this.trigger = trigger;
			this.options = options;
			int inset = 4;
			visibleCount = Math.min(options.size(), Math.max(1, (height - 2 * inset) / BUTTON_HEIGHT));
			int menuHeight = visibleCount * BUTTON_HEIGHT;
			int desiredWidth = options.stream().map(option -> dropdownTitle(entry, option))
					.mapToInt(ReliquaryConfigScreen.this::buttonWidth).max().orElse(0);
			menuWidth = Math.min(width - 2 * inset, Math.max(trigger.getWidth(), desiredWidth));
			x = Mth.clamp(trigger.getX() + trigger.getWidth() - menuWidth, inset, width - menuWidth - inset);
			int below = trigger.getY() + trigger.getHeight() + 2;
			int above = trigger.getY() - 2 - menuHeight;
			y = below + menuHeight <= height - inset ? below : Math.max(inset, above);
			focus = Math.max(0, options.indexOf(dropdownValue(entry, displayValue(entry))));
			for (int i = 0; i < options.size(); i++) {
				int index = i;
				var choice = new ThemedButton(x, 0, menuWidth, dropdownTitle(entry, options.get(i)),
						b -> choose(index), i == focus ? Kind.PRIMARY : Kind.NORMAL, true, ItemStack.EMPTY);
				choice.narrationContext = entryTitle(entry);
				choices.add(addWidget(choice));
			}
		}

		private int maxOffset() {
			return options.size() - visibleCount;
		}

		private boolean contains(double mouseX, double mouseY) {
			return mouseX >= x && mouseX < x + menuWidth && mouseY >= y && mouseY < y + visibleCount * BUTTON_HEIGHT;
		}

		private void focusChoice(int index) {
			focus = index;
			offset = Mth.clamp(offset, Math.max(0, index - visibleCount + 1), Math.min(index, maxOffset()));
			for (int i = 0; i < choices.size(); i++) {
				ThemedButton choice = choices.get(i);
				choice.setY(y + (i - offset) * BUTTON_HEIGHT);
				choice.visible = i >= offset && i < offset + visibleCount;
			}
			setFocused(choices.get(focus));
		}

		private void move(int amount) {
			focusChoice(Math.floorMod(focus + amount, options.size()));
		}

		private void scroll(int amount) {
			offset = Mth.clamp(offset + amount, 0, maxOffset());
			focusChoice(Mth.clamp(focus, offset, offset + visibleCount - 1));
		}

		private void choose(int index) {
			stage(entry, new Draft(null, options.get(index)));
			closeDropdown(true);
		}

		private void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
			// 浮层抬高以盖住后方输入框文字，正文布局和滚动位置不参与菜单定位。
			graphics.pose().pushPose();
			graphics.pose().translate(0, 0, 200);
			graphics.fill(x - 2, y - 2, x + menuWidth + 2, y + visibleCount * BUTTON_HEIGHT + 2, BACKGROUND);
			for (ThemedButton choice : choices) choice.render(graphics, mouseX, mouseY, partialTick);
			graphics.pose().popPose();
		}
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
			if (kind == Kind.QUIET) {
				graphics.drawCenteredString(font, getMessage(), x + getWidth() / 2, y + (getHeight() - 8) / 2, color);
				return;
			}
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
			if (entry.key().matches(".*\\.(low|middle|high)_entities")) {
				this.hint = tr("drop_list_hint", "minecraft:zombie", "#summy_threat:bosses");
			} else {
				this.hint = tr("list_hint", entry.key().endsWith(".kill_weights") ? "minecraft:zombie=2" : listExample(entry));
			}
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
			// 背景由列表编辑页绘制，避免原版模糊覆盖自绘内容。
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
