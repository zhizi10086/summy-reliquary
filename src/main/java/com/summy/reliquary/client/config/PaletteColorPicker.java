package com.summy.reliquary.client.config;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.awt.Color;
import java.util.Locale;
import java.util.function.IntConsumer;

/** 主副色共用的 HSV 选色盘。变更只交给配置页的当前草稿。 */
final class PaletteColorPicker extends AbstractWidget {
	static final int HEIGHT = 71;
	private static final int INSET = 2;
	private static final int HUE_WIDTH = 10;
	private static final int GAP = 3;
	private static final int BORDER = 0xFF687C92;

	private final int original;
	private final IntConsumer onColor;
	private int color;
	private float hue, saturation, value;
	private Area dragging;

	PaletteColorPicker(int x, int y, int width, int height, Component label, int rgb, IntConsumer onColor) {
		super(x, y, width, height, label);
		this.original = rgb;
		this.onColor = onColor;
		setColor(rgb);
	}

	void setColor(int rgb) {
		rgb &= 0xFFFFFF;
		if (rgb == color) return;
		float[] hsv = Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
		if (hsv[1] > 0) hue = hsv[0];
		saturation = hsv[1];
		value = hsv[2];
		color = rgb;
	}

	static String hex(int rgb) {
		return ("#" + Integer.toHexString(0x1000000 | (rgb & 0xFFFFFF)).substring(1)).toUpperCase(Locale.ROOT);
	}

	@Override
	@SuppressWarnings("deprecation")
	protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		int x = getX(), y = getY(), width = getWidth(), height = getHeight();
		int left = x + INSET, top = y + INSET;
		int plane = planeWidth(), track = trackHeight(), hueX = hueX();
		int sampleY = y + height - 13, sampleWidth = (width - INSET * 2 - GAP) / 2;
		graphics.drawManaged(() -> {
			graphics.fill(x, y, x + width, y + height, 0xFF1D242D);
			graphics.renderOutline(x, y, width, height, isFocused() ? 0xFFCBD9E8 : BORDER);
			// 按列绘制色面，列内连续插值，整盘合并到同一绘制批次。
			int step = Math.max(1, (plane + 95) / 96);
			for (int column = 0; column < plane; column += step) {
				int end = Math.min(plane, column + step);
				float s = Mth.clamp((column + (end - column - 1) * 0.5F) / Math.max(1, plane - 1), 0, 1);
				graphics.fillGradient(left + column, top, left + end, top + track,
						Color.HSBtoRGB(hue, s, 1), 0xFF000000);
			}
			for (int row = 0; row < track; row++) {
				float h = row / (float) Math.max(1, track - 1);
				graphics.fill(hueX, top + row, hueX + HUE_WIDTH, top + row + 1, Color.HSBtoRGB(h, 1, 1));
			}
			int markerX = left + Math.round(saturation * (plane - 1));
			int markerY = top + Math.round((1 - value) * (track - 1));
			graphics.fill(markerX - 2, markerY - 2, markerX + 3, markerY + 3, 0xFF000000);
			graphics.renderOutline(markerX - 2, markerY - 2, 5, 5, 0xFFFFFFFF);
			int hueY = top + Math.round(hue * (track - 1));
			graphics.fill(hueX - 1, hueY - 1, hueX + HUE_WIDTH + 1, hueY + 2, 0xFF000000);
			graphics.fill(hueX - 1, hueY, hueX + HUE_WIDTH + 1, hueY + 1, 0xFFFFFFFF);
			renderSample(graphics, left, sampleY, sampleWidth, original);
			renderSample(graphics, left + sampleWidth + GAP, sampleY, sampleWidth, color);
		});
	}

	private static void renderSample(GuiGraphics graphics, int x, int y, int width, int rgb) {
		graphics.fill(x, y, x + width, y + 11, 0xFF000000 | rgb);
		graphics.renderOutline(x, y, width, 11, BORDER);
		var font = Minecraft.getInstance().font;
		String text = hex(rgb);
		int textWidth = font.width(text);
		if (textWidth + 4 > width) return;
		int brightness = 299 * (rgb >> 16 & 255) + 587 * (rgb >> 8 & 255) + 114 * (rgb & 255);
		graphics.drawString(font, text, x + (width - textWidth) / 2, y + 2,
				brightness >= 142000 ? 0xFF000000 : 0xFFFFFFFF, false);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || !clicked(mouseX, mouseY)) return false;
		int top = getY() + INSET;
		if (mouseY < top || mouseY >= top + trackHeight()) return false;
		int left = getX() + INSET, bar = hueX();
		if (mouseX >= left && mouseX < left + planeWidth()) {
			dragging = Area.PLANE;
		} else if (mouseX >= bar && mouseX < bar + HUE_WIDTH) {
			dragging = Area.HUE;
		} else {
			return false;
		}
		updateAt(mouseX, mouseY);
		return true;
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
		if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || dragging == null || !visible || !active) return false;
		updateAt(mouseX, mouseY);
		return true;
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || dragging == null) return false;
		dragging = null;
		return true;
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (!isFocused() || !visible || !active) return false;
		float step = 0.025F;
		boolean adjustHue = (modifiers & GLFW.GLFW_MOD_SHIFT) != 0;
		switch (keyCode) {
			case GLFW.GLFW_KEY_LEFT -> saturation -= step;
			case GLFW.GLFW_KEY_RIGHT -> saturation += step;
			case GLFW.GLFW_KEY_UP -> {
				if (adjustHue) hue -= step;
				else value += step;
			}
			case GLFW.GLFW_KEY_DOWN -> {
				if (adjustHue) hue += step;
				else value -= step;
			}
			default -> {
				return false;
			}
		}
		hue -= (float) Math.floor(hue);
		saturation = Mth.clamp(saturation, 0, 1);
		value = Mth.clamp(value, 0, 1);
		emitColor();
		return true;
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		output.add(NarratedElementType.TITLE, Component.empty().append(getMessage()).append(" ").append(hex(color)));
	}

	private void updateAt(double x, double y) {
		float progress = Mth.clamp((float) ((y - getY() - INSET) / Math.max(1, trackHeight() - 1)), 0, 1);
		if (dragging == Area.HUE) {
			hue = progress;
		} else {
			saturation = Mth.clamp((float) ((x - getX() - INSET) / Math.max(1, planeWidth() - 1)), 0, 1);
			value = 1 - progress;
		}
		emitColor();
	}

	private void emitColor() {
		int rgb = Color.HSBtoRGB(hue, saturation, value) & 0xFFFFFF;
		if (rgb == color) return;
		color = rgb;
		onColor.accept(rgb);
	}

	private int planeWidth() {
		return getWidth() - 2 * INSET - HUE_WIDTH - GAP;
	}

	private int trackHeight() {
		return getHeight() - 19;
	}

	private int hueX() {
		return getX() + getWidth() - INSET - HUE_WIDTH;
	}

	private enum Area {
		PLANE, HUE
	}
}
