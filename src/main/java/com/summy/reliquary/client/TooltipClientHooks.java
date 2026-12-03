package com.summy.reliquary.client;

import com.ibm.icu.text.BreakIterator;
import com.ibm.icu.util.ULocale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * 客户端专用的提示辅助。
 *
 * <p>为什么要单独放一个类：专用服务端一旦在任何地方加载到引用 {@code Minecraft#player}
 * （类型是 {@code LocalPlayer}）或 {@code Screen} 的类，Forge 的 dist 校验会直接判为非法，
 * 导致整个模组加载失败。因此通用代码一律通过
 * {@code DistExecutor.unsafeRunWhenOn(Dist.CLIENT, ……)} 调用这里，服务器端根本不会加载本类。
 */
public final class TooltipClientHooks {
	private static final int TOOLTIP_MARGIN = 16;
	private static final Pattern NEWLINE = Pattern.compile("\\R");
	// 只匹配提示中使用的单位，数字和普通英文单词之间仍可换行。
	private static final Pattern NUMBER_GROUP = Pattern.compile(
			"(?<![A-Za-z0-9_])(?:[x×]\\h*)?[+−-]?(?:[0-9]+(?:[.,][0-9]+)*|[.,][0-9]+)"
					+ "(?:\\h*[%％°]|×|(?:\\h*|-)(?:(?:blocks?\\(s\\)|milliseconds?|msecs?|ms|seconds?|secs?|s|minutes?|mins?|"
					+ "hours?|hrs?|ticks?|blocks?|hearts?|hp)(?![A-Za-z0-9_])|毫秒|秒钟|秒|分钟|小时|刻|格|颗心|点|支|次))?",
			Pattern.CASE_INSENSITIVE);
	private static final String OPEN_PUNCTUATION = "（［｛【《〈「『〔〖〘〚“‘";
	private static final String CLOSE_PUNCTUATION = "、。，．！？：；）］｝】》〉」』〕〗〙〛”’…";

	private TooltipClientHooks() {
	}

	/** 本地玩家（没进世界时为 null） */
	public static LivingEntity localPlayer() {
		return Minecraft.getInstance().player;
	}

	/** 是否按住 Shift */
	public static boolean isShiftDown() {
		return Screen.hasShiftDown();
	}

	/** 是否按住 Alt */
	public static boolean isAltDown() {
		return Screen.hasAltDown();
	}

	/** 按游戏字体和窗口宽度折行，保留原始文本样式。 */
	public static List<Component> wrap(Component line) {
		Minecraft client = Minecraft.getInstance();
		Font font = client.font;
		var window = client.getWindow();
		int windowWidth = window.getGuiScaledWidth();
		int available = windowWidth - TOOLTIP_MARGIN;
		if (client.screen != null && window.getScreenWidth() > 0) {
			int mouseX = (int) (client.mouseHandler.xpos() * windowWidth / window.getScreenWidth());
			// 加载器按鼠标位置选择放置侧，留出其光标偏移和框边距，避免再次折行。
			available = Math.min(available, Math.max(windowWidth - mouseX - TOOLTIP_MARGIN, mouseX - 20));
		}
		available = Math.max(1, available);
		int target = Math.min(Math.max(200, windowWidth / 2), available);

		// 样式区间只用于量宽和重建组件，换色本身不产生断点。
		StringBuilder content = new StringBuilder();
		List<StyledSpan> spans = new ArrayList<>();
		line.visit((style, text) -> {
			if (!text.isEmpty()) {
				int start = content.length();
				content.append(text);
				spans.add(new StyledSpan(start, content.length(), style));
			}
			return Optional.empty();
		}, Style.EMPTY);

		String text = content.toString();
		var newlines = NEWLINE.matcher(text);
		boolean multiline = newlines.find();
		if (!multiline && font.width(line) <= target) {
			return List.of(line);
		}

		List<Component> lines = new ArrayList<>();
		int start = 0;
		while (multiline) {
			wrapParagraph(font, text, spans, start, newlines.start(), target, available, lines);
			start = newlines.end();
			multiline = newlines.find();
		}
		wrapParagraph(font, text, spans, start, text.length(), target, available, lines);
		return lines;
	}

	private static void wrapParagraph(Font font, String text, List<StyledSpan> spans, int start, int end,
			int target, int available, List<Component> lines) {
		Component paragraph = styledRange(text, spans, start, end);
		if (font.width(paragraph) <= target) {
			lines.add(paragraph);
			return;
		}

		BreakIterator breaks = BreakIterator.getLineInstance(ULocale.ROOT);
		breaks.setText(text.substring(start, end));
		var numbers = NUMBER_GROUP.matcher(text).region(start, end);
		boolean hasNumber = numbers.find();
		int previous = start;
		int lineStart = start;
		int lineEnd = start;
		float lineWidth = 0;
		int initialLineCount = lines.size();
		for (int offset = breaks.next(); offset != BreakIterator.DONE; offset = breaks.next()) {
			int boundary = start + offset;
			while (hasNumber && numbers.end() <= boundary) {
				hasNumber = numbers.find();
			}
			int groupEnd = boundary;
			while (groupEnd > previous && Character.isWhitespace(text.codePointBefore(groupEnd))) {
				groupEnd -= Character.charCount(text.codePointBefore(groupEnd));
			}
			if (boundary < end && ((hasNumber && numbers.start() < boundary)
					|| (groupEnd > previous && OPEN_PUNCTUATION.indexOf(text.codePointBefore(groupEnd)) >= 0)
					|| CLOSE_PUNCTUATION.indexOf(text.codePointAt(boundary)) >= 0)) {
				continue;
			}
			int groupStart = previous;
			previous = boundary;
			if (groupEnd == groupStart) {
				if (lineEnd == lineStart) {
					lineStart = lineEnd = boundary;
				}
				continue;
			}

			float nextWidth = lineWidth + width(font, text, spans, lineEnd, groupEnd);
			if (nextWidth > target && lineEnd > lineStart) {
				lines.add(styledRange(text, spans, lineStart, lineEnd));
				lineStart = groupStart;
				nextWidth = width(font, text, spans, groupStart, groupEnd);
			}
			lineEnd = groupEnd;
			lineWidth = nextWidth;
			if (lineWidth > target) {
				// 样式区间只用于量宽和重建组件，换色本身不产生断点。??
				if (lineWidth <= available) {
					lines.add(styledRange(text, spans, lineStart, lineEnd));
				} else {
					wrapGraphemes(font, text, spans, lineStart, lineEnd, available, lines);
				}
				lineStart = lineEnd = boundary;
				lineWidth = 0;
			}
		}
		if (lineEnd > lineStart || lines.size() == initialLineCount) {
			lines.add(styledRange(text, spans, lineStart, lineEnd));
		}
	}

	private static void wrapGraphemes(Font font, String text, List<StyledSpan> spans, int start, int end,
			int available, List<Component> lines) {
		BreakIterator graphemes = BreakIterator.getCharacterInstance(ULocale.ROOT);
		graphemes.setText(text.substring(start, end));
		int lineStart = start;
		int previous = start;
		float lineWidth = 0;
		for (int offset = graphemes.next(); offset != BreakIterator.DONE; offset = graphemes.next()) {
			int boundary = start + offset;
			float nextWidth = width(font, text, spans, previous, boundary);
			if (lineWidth + nextWidth > available && previous > lineStart) {
				lines.add(styledRange(text, spans, lineStart, previous));
				lineStart = previous;
				lineWidth = 0;
			}
			lineWidth += nextWidth;
			previous = boundary;
		}
		lines.add(styledRange(text, spans, lineStart, end));
	}

	private static float width(Font font, String text, List<StyledSpan> spans, int start, int end) {
		return font.getSplitter().stringWidth(styledRange(text, spans, start, end));
	}

	private static Component styledRange(String text, List<StyledSpan> spans, int start, int end) {
		MutableComponent result = Component.empty();
		for (StyledSpan span : spans) {
			if (span.start() >= end) break;
			int from = Math.max(start, span.start());
			int to = Math.min(end, span.end());
			if (from < to) {
				result.append(Component.literal(text.substring(from, to)).withStyle(span.style()));
			}
		}
		return result;
	}

	private record StyledSpan(int start, int end, Style style) {
	}
}
