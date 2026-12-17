package gg.zuxt.inspect.config.core;

import gg.zuxt.inspect.config.InspectConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import static gg.zuxt.inspect.config.core.Animation.*;

public final class Widgets {
	public static final int C_BLACK = 0xFF000000;
	public static final int C_FILL = 0xFF1C1C1C;
	public static final int C_HEADER = 0xFF262626;
	public static final int C_BEVEL_HI = 0xFF3D3D3D;
	public static final int C_BEVEL_LO = 0xFF111111;
	public static final int C_TEXT = 0xFFE4E4E4;
	public static final int C_TEXT_DIM = 0xFF9C9C9C;
	public static final int C_TEXT_FAINT = 0xFF626262;
	public static final int DEFAULT_ACCENT = 0xFFF48D31;
	public static final int C_TRACK = 0xFF2E2E2E;
	public static final int C_KNOB = 0xFFC4C4C4;
	public static final int C_KNOB_HI = 0xFFF0F0F0;
	public static final int C_KNOB_LO = 0xFF6E6E6E;
	public static final int ROW_H = 18;
	public static final int SECTION_H = 14;

	private Widgets() {}

	public interface Host {
		Font font();
		InspectConfig config();
		float delta();
		int accent();
		int accentDark();
		boolean isClosing();
		boolean isDropdownOpen(Cycle<?> cycle);
		void toggleDropdown(Cycle<?> cycle);
		boolean isPickerOpen(ColorRow row);
		void togglePicker(ColorRow row);
		void click();
	}

	public static void outline(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int color) {
		graphics.fill(x1, y1, x2, y1 + 1, color);
		graphics.fill(x1, y2 - 1, x2, y2, color);
		graphics.fill(x1, y1 + 1, x1 + 1, y2 - 1, color);
		graphics.fill(x2 - 1, y1 + 1, x2, y2 - 1, color);
	}

	public static void chevron(GuiGraphicsExtractor graphics, int x, int y, boolean up, int color) {
		for (int row = 0; row < 3; row++) {
			int rowY = up ? y + 2 - row : y + row;
			graphics.fill(x + row, rowY - 1, x + 5 - row, rowY, color);
		}
	}

	public static void knob(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color, float alpha) {
		graphics.fill(x, y, x + width, y + height, col(color, alpha));
		graphics.fill(x, y, x + width, y + 1, col(C_KNOB_HI, alpha));
		graphics.fill(x, y, x + 1, y + height, col(C_KNOB_HI, alpha));
		graphics.fill(x, y + height - 1, x + width, y + height, col(C_KNOB_LO, alpha));
		graphics.fill(x + width - 1, y, x + width, y + height, col(C_KNOB_LO, alpha));
	}

	public static void ring(GuiGraphicsExtractor graphics, int x, int y, int size, int color) {
		graphics.fill(x, y, x + size, y + 1, color);
		graphics.fill(x, y + size - 1, x + size, y + size, color);
		graphics.fill(x, y + 1, x + 1, y + size - 1, color);
		graphics.fill(x + size - 1, y + 1, x + size, y + size - 1, color);
	}

	public static int col(int argb, float alpha) {
		int a = Math.round(((argb >>> 24) & 0xFF) * Math.max(0, Math.min(1, alpha)));
		return (a << 24) | (argb & 0xFFFFFF);
	}

	public static int lerpColor(int color1, int color2, float time) {
		time = Math.max(0, Math.min(1, time));
		int alpha = Math.round(((color1 >>> 24) & 0xFF) + (((color2 >>> 24) & 0xFF) - ((color1 >>> 24) & 0xFF)) * time);
		int red = Math.round(((color1 >> 16) & 0xFF) + (((color2 >> 16) & 0xFF) - ((color1 >> 16) & 0xFF)) * time);
		int green = Math.round(((color1 >> 8) & 0xFF) + (((color2 >> 8) & 0xFF) - ((color1 >> 8) & 0xFF)) * time);
		int blue = Math.round((color1 & 0xFF) + ((color2 & 0xFF) - (color1 & 0xFF)) * time);
		return (alpha << 24) | (red << 16) | (green << 8) | blue;
	}

	public static String hex(int argb) {
		return String.format("%06X", argb & 0xFFFFFF);
	}

	public static float[] rgbToHsv(int color) {
		float red = ((color >> 16) & 0xFF) / 255f, green = ((color >> 8) & 0xFF) / 255f, blue = (color & 0xFF) / 255f;
		float max = Math.max(red, Math.max(green, blue)), min = Math.min(red, Math.min(green, blue)), d = max - min;
		float h = 0;
		if (d > 1.0E-5f) {
			if (max == red) h = ((green - blue) / d) % 6;
			else if (max == green) h = (blue - red) / d + 2;
			else h = (red - green) / d + 4;
			h *= 60;
			if (h < 0) h += 360;
		}

		return new float[]{h, max <= 0 ? 0 : d / max, max};
	}

	public static int hsvToRgb(float hue, float sat, float value) {
		hue = ((hue % 360f) + 360f) % 360f;
		float color = value * sat, x = color * (1 - Math.abs((hue / 60f) % 2 - 1)), m = value - color;
		float r, g, b;
		if (hue < 60) { r = color; g = x; b = 0; }
		else if (hue < 120) { r = x; g = color; b = 0; }
		else if (hue < 180) { r = 0; g = color; b = x; }
		else if (hue < 240) { r = 0; g = x; b = color; }
		else if (hue < 300) { r = x; g = 0; b = color; }
		else { r = color; g = 0; b = x; }
		return 0xFF000000 | (Math.round((r + m) * 255) << 16) | (Math.round((g + m) * 255) << 8) | Math.round((b + m) * 255);
	}

	public abstract static class Row {
		public final String label;
		public final String desc;
		public float hover;

		public Row(String label, String desc) {
			this.label = label;
			this.desc = desc;
		}

		public int height() {
			return ROW_H;
		}

		public boolean interactive() {
			return true;
		}

		public void draw(Host host, GuiGraphicsExtractor graphics, int x, int y, int width, int mx, int my, float alpha) {
			if (hover > 0.01f) {
				graphics.fill(x - 4, y, x + width + 3, y + ROW_H, col(0x14FFFFFF, alpha * hover));
				graphics.fill(x - 4, y, x - 2, y + ROW_H, col(host.accent(), alpha * hover));
			}

			graphics.text(host.font(), label, x + 2, y + 5, col(C_TEXT, alpha), host.config().menuTextShadow);
		}

		public boolean mouseDown(Host host, double mx, int x, int width, int button) {
			return false;
		}

		public void drag(double mx, int x, int width) {}
	}

	public static final class Section extends Row {
		public Section(String label) {
			super(label, "");
		}

		@Override
		public int height() {
			return SECTION_H;
		}

		@Override
		public boolean interactive() {
			return false;
		}

		@Override
		public void draw(Host host, GuiGraphicsExtractor graphics, int x, int y, int width, int mx, int my, float alpha) {
			int textY = y + 4;
			graphics.text(host.font(), label, x + 2, textY, col(C_TEXT_FAINT, alpha), false);

			int labelX = x + 6 + host.font().width(label);
			graphics.fill(labelX, textY + 4, x + width, textY + 5, col(0xFF2C2C2C, alpha));
		}
	}

	public static final class Toggle extends Row {
		public final Supplier<Boolean> get;
		public final Consumer<Boolean> set;
		public float k = -1;

		public Toggle(String label, String desc, Supplier<Boolean> get, Consumer<Boolean> set) {
			super(label, desc);
			this.get = get;
			this.set = set;
		}

		@Override
		public void draw(Host host, GuiGraphicsExtractor graphics, int x, int y, int width, int mx, int my, float alpha) {
			super.draw(host, graphics, x, y, width, mx, my, alpha);
			float target = get.get() ? 1 : 0;
			if (k < 0) k = target;
			k = approach(k, target, host.delta(), 0.04f);

			int textX = x + width - 24, textY = y + 4;
			graphics.fill(textX, textY, textX + 22, textY + 10, col(C_BLACK, alpha));
			graphics.fill(textX + 1, textY + 1, textX + 21, textY + 9, col(lerpColor(C_TRACK, host.accentDark(), k), alpha));

			int knobX = textX + 1 + Math.round(k * 12);
			graphics.fill(knobX - 1, textY + 1, knobX, textY + 9, col(C_BLACK, alpha));
			graphics.fill(knobX + 8, textY + 1, knobX + 9, textY + 9, col(C_BLACK, alpha));
			knob(graphics, knobX, textY + 1, 8, 8, lerpColor(C_KNOB, host.accent(), k * hover * 0.6f), alpha);
		}

		@Override
		public boolean mouseDown(Host host, double mx, int x, int width, int button) {
			if (button != 0) return false;
			set.accept(!get.get());
			return true;
		}
	}

	public static final class Slider extends Row {
		public static final int TRACK_W = 86;
		public final float min, max, step;
		public final Supplier<Float> get;
		public final Consumer<Float> set;
		public final Function<Float, String> fmt;
		public float shown = Float.NaN;

		public Slider(String label, String desc, float min, float max, float step, Supplier<Float> get, Consumer<Float> set, Function<Float, String> fmt) {
			super(label, desc);
			this.min = min;
			this.max = max;
			this.step = step;
			this.get = get;
			this.set = set;
			this.fmt = fmt;
		}

		@Override
		public void draw(Host host, GuiGraphicsExtractor graphics, int x, int y, int width, int mx, int my, float alpha) {
			super.draw(host, graphics, x, y, width, mx, my, alpha);
			float frac = (get.get() - min) / (max - min);
			if (Float.isNaN(shown)) shown = frac;
			shown = approach(shown, frac, host.delta(), 0.035f);

			int textX = x + width - TRACK_W - 2, textY = y + 9;
			String value = fmt.apply(get.get());

			graphics.text(host.font(), value, textX - 6 - host.font().width(value), y + 5, col(hover > 0.5f ? C_TEXT : C_TEXT_DIM, alpha), host.config().menuTextShadow);
			graphics.fill(textX, textY - 2, textX + TRACK_W, textY + 2, col(C_BLACK, alpha));
			graphics.fill(textX + 1, textY - 1, textX + TRACK_W - 1, textY + 1, col(C_TRACK, alpha));

			int hx = textX + Math.round(shown * (TRACK_W - 6));
			graphics.fill(textX + 1, textY - 1, hx + 1, textY + 1, col(host.accentDark(), alpha));
			graphics.fill(hx, textY - 5, hx + 6, textY + 5, col(C_BLACK, alpha));
			knob(graphics, hx + 1, textY - 4, 4, 8, lerpColor(C_KNOB, host.accent(), hover * 0.6f), alpha);
		}

		@Override
		public boolean mouseDown(Host host, double mx, int x, int width, int button) {
			if (button != 0) return false;
			int textX = x + width - TRACK_W - 2;
			if (mx < textX - 4) return false;

			drag(mx, x, width);
			return true;
		}

		@Override
		public void drag(double mx, int x, int width) {
			int textX = x + width - TRACK_W - 2;
			float f = clamp((float) ((mx - textX - 3) / (TRACK_W - 6)), 0, 1);
			set.accept(snap(min + f * (max - min)));
		}

		public void nudge(int direction) {
			set.accept(snap(get.get() + direction * step));
		}

		public float snap(float value) {
			float snap = Math.round((value - min) / step) * step + min;
			return clamp(snap, min, max);
		}
	}

	public static final class Cycle<T> extends Row {
		public final T[] values;
		public final Supplier<T> get;
		public final Consumer<T> set;
		public final Function<T, String> name;
		public int rowY, valueRight;
		public boolean drawn;

		public Cycle(String label, String desc, T[] values, Supplier<T> get, Consumer<T> set, Function<T, String> name) {
			super(label, desc);
			this.values = values;
			this.get = get;
			this.set = set;
			this.name = name;
		}

		@Override
		public void draw(Host host, GuiGraphicsExtractor graphics, int x, int y, int width, int mx, int my, float alpha) {
			super.draw(host, graphics, x, y, width, mx, my, alpha);
			rowY = y;
			valueRight = x + width - 2;
			drawn = true;
			boolean open = host.isDropdownOpen(this);
			String value = name.apply(get.get());
			int chevronX = valueRight - 7;
			int textX = chevronX - 5 - host.font().width(value);
			int boxL = textX - 5, boxR = valueRight + 1, boxT = y + 2, boxB = y + 16;
			float lit = open ? 1 : hover;

			graphics.fill(boxL, boxT, boxR, boxB, col(lerpColor(0xFF4A4A4A, host.accent(), lit), alpha));
			graphics.fill(boxL + 1, boxT + 1, boxR - 1, boxB - 1, col(lerpColor(0xFF161616, 0xFF202020, lit), alpha));
			graphics.fill(boxL + 1, boxB - 2, boxR - 1, boxB - 1, col(0xFF0C0C0C, alpha));

			int color = col(lerpColor(C_TEXT_FAINT, host.accent(), lit), alpha);
			chevron(graphics, chevronX - 1, y + 8, open, color);

			graphics.text(host.font(), value, textX, y + 5, col(C_TEXT, alpha), host.config().menuTextShadow);
		}

		@Override
		public boolean mouseDown(Host host, double mx, int x, int width, int button) {
			if (button == 1) {
				int n = values.length;
				set.accept(values[(selectedIndex() + n - 1) % n]);
				return true;
			}

			if (button != 0) return false;
			host.toggleDropdown(this);

			return true;
		}

		public int count() {
			return values.length;
		}

		public String nameAt(int i) {
			return name.apply(values[i]);
		}

		public int selectedIndex() {
			T v = get.get();
			for (int i = 0; i < values.length; i++) if (values[i] == v) return i;
			return 0;
		}

		public void select(int i) {
			if (i >= 0 && i < values.length) set.accept(values[i]);
		}
	}

	public static final class ColorRow extends Row {
		public final String title;
		public final IntSupplier get;
		public final IntConsumer set;
		public final int def;

		public ColorRow(String label, String desc, String title, IntSupplier get, IntConsumer set, int def) {
			super(label, desc);
			this.title = title;
			this.get = get;
			this.set = set;
			this.def = def;
		}

		public int value() {
			return get.getAsInt() | 0xFF000000;
		}

		public int swatchX(int x, int w) {
			return x + w - 2 - 38;
		}

		@Override
		public void draw(Host host, GuiGraphicsExtractor graphics, int x, int y, int width, int mx, int my, float alpha) {
			super.draw(host, graphics, x, y, width, mx, my, alpha);
			int sx = swatchX(x, width), sy = y + 4;
			boolean open = host.isPickerOpen(this);

			graphics.fill(sx, sy, sx + 38, sy + 10, col(open ? 0xFFFFFFFF : lerpColor(C_BLACK, 0xFF8A8A8A, hover), alpha));
			graphics.fill(sx + 1, sy + 1, sx + 37, sy + 9, col(value(), alpha));
			graphics.fill(sx + 1, sy + 1, sx + 37, sy + 2, col(0x40FFFFFF, alpha));
			graphics.fill(sx + 1, sy + 8, sx + 37, sy + 9, col(0x30000000, alpha));

			String hex = "#" + hex(value());
			graphics.text(host.font(), hex, sx - 5 - host.font().width(hex), y + 5, col(hover > 0.5f ? C_TEXT : C_TEXT_DIM, alpha), false);
		}

		@Override
		public boolean mouseDown(Host host, double mx, int x, int width, int button) {
			if (button != 0) return false;
			host.togglePicker(this);
			return true;
		}
	}

	public static final class Button {
		public String label;
		public final Runnable action;
		public int x, y, w, h;
		public boolean enabled = true;
		public float hover;

		public Button(String label, Runnable action) {
			this.label = label;
			this.action = action;
		}

		public boolean contains(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}

		public void draw(Host host, GuiGraphicsExtractor graphics, int mx, int my, float alpha) {
			boolean hover = enabled && !host.isClosing() && contains(mx, my);
			this.hover = approach(this.hover, hover ? 1 : 0, host.delta(), 0.05f);

			float opacity = alpha * host.config().menuOpacity;
			outline(graphics, x, y, x + w, y + h, col(C_BLACK, alpha));
			graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, col(lerpColor(0xFF2B2B2B, 0xFF363636, this.hover), opacity));
			graphics.fill(x + 1, y + 1, x + w - 1, y + 2, col(lerpColor(0xFF444444, 0xFF525252, this.hover), opacity));
			graphics.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, col(lerpColor(0xFF1A1A1A, host.accent(), this.hover), alpha));

			int textColor = !enabled ? C_TEXT_FAINT : lerpColor(C_TEXT_DIM, C_TEXT, this.hover);
			graphics.text(host.font(), label, x + (w - host.font().width(label)) / 2, y + 4, col(textColor, alpha), enabled && host.config().menuTextShadow);
		}
	}

	public static final class GearButton {
		public static final int SIZE = 14;
		public int x, y;
		private float gearHover;
		private float gearSpin;

		public boolean contains(double mx, double my) {
			return mx >= x && mx < x + SIZE && my >= y && my < y + SIZE;
		}

		public void draw(Host host, GuiGraphicsExtractor graphics, boolean on, int mx, int my, float alpha) {
			boolean hover = !host.isClosing() && contains(mx, my);
			gearHover = approach(gearHover, hover ? 1 : 0, host.delta(), 0.05f);
			gearSpin = approach(gearSpin, on ? 1 : 0, host.delta(), 0.06f);

			graphics.fill(x, y, x + SIZE, y + SIZE, col(C_BLACK, alpha));
			graphics.fill(x + 1, y + 1, x + SIZE - 1, y + SIZE - 1, col(lerpColor(0xFF2B2B2B, 0xFF383838, Math.max(gearHover, gearSpin)), alpha));
			graphics.fill(x + 1, y + 1, x + SIZE - 1, y + 2, col(0xFF464646, alpha));
			graphics.fill(x + 1, y + SIZE - 2, x + SIZE - 1, y + SIZE - 1, col(lerpColor(0xFF1A1A1A, host.accent(), Math.max(gearHover, gearSpin)), alpha));

			int color = col(lerpColor(C_TEXT_DIM, host.accent(), Math.max(gearSpin, gearHover * 0.6f)), alpha);
			int ox = x + 3, oy = y + 3;
			graphics.fill(ox + 2, oy + 1, ox + 6, oy + 7, color);
			graphics.fill(ox + 1, oy + 2, ox + 7, oy + 6, color);
			graphics.fill(ox + 3, oy, ox + 5, oy + 8, color);
			graphics.fill(ox, oy + 3, ox + 8, oy + 5, color);

			graphics.fill(ox + 1, oy + 1, ox + 2, oy + 2, color);
			graphics.fill(ox + 6, oy + 1, ox + 7, oy + 2, color);
			graphics.fill(ox + 1, oy + 6, ox + 2, oy + 7, color);
			graphics.fill(ox + 6, oy + 6, ox + 7, oy + 7, color);

			graphics.fill(ox + 3, oy + 3, ox + 5, oy + 5, col(lerpColor(0xFF2B2B2B, 0xFF383838, Math.max(gearHover, gearSpin)), alpha));
		}
	}

	public static final class Dropdown {
		public static final int DD_ITEM_H = 13;
		private Cycle<?> dropdown;
		private boolean dropdownClosing;
		private float dropdownAnim;
		private int ddHover = -1;
		private int ddX, ddY, ddW, ddH;
		private int bottom;

		public boolean isActive() {
			return dropdown != null && !dropdownClosing;
		}

		public boolean isVisible() {
			return dropdown != null;
		}

		public boolean isOpenFor(Cycle<?> cycle) {
			return dropdown == cycle && !dropdownClosing;
		}

		public void dismiss() {
			dropdown = null;
		}

		public void open(Host host, Cycle<?> cycle, int bottom) {
			this.bottom = bottom;
			dropdown = cycle;
			dropdownClosing = false;
			dropdownAnim = 0;
			ddHover = cycle.selectedIndex();
			layout(host);
		}

		public void close() {
			if (dropdown != null) dropdownClosing = true;
		}

		private void layout(Host host) {
			Cycle<?> c = dropdown;
			int widest = 0;
			for (int i = 0; i < c.count(); i++) widest = Math.max(widest, host.font().width(c.nameAt(i)));
			ddW = widest + 22;
			ddH = c.count() * DD_ITEM_H + 2;
			ddX = c.valueRight + 2 - ddW;
			ddY = c.rowY + ROW_H - 1;
			if (ddY + ddH > bottom) ddY = c.rowY + 1 - ddH;
		}

		public boolean contains(double mx, double my) {
			return dropdown != null && !dropdownClosing && mx >= ddX && mx < ddX + ddW && my >= ddY && my < ddY + ddH;
		}

		private int dropdownIndexAt(double mx, double my) {
			if (!contains(mx, my)) return -1;
			int i = (int) ((my - ddY - 1) / DD_ITEM_H);
			return i >= 0 && i < dropdown.count() ? i : -1;
		}

		public boolean mouseClicked(Host host, double mx, double my, int button) {
			int index = dropdownIndexAt(mx, my);
			if (index >= 0 && button == 0) {
				dropdown.select(index);
				host.click();
			}

			if (contains(mx, my) && index < 0) return true;
			close();
			return true;
		}

		public boolean keyPressed(Host host, int k) {
			if (k == GLFW.GLFW_KEY_ESCAPE) {
				close();
				return true;
			}

			if (k == GLFW.GLFW_KEY_DOWN || k == GLFW.GLFW_KEY_UP) {
				int n = dropdown.count();
				ddHover = ((ddHover < 0 ? dropdown.selectedIndex() : ddHover) + (k == GLFW.GLFW_KEY_DOWN ? 1 : n - 1)) % n;
				return true;
			}

			if (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER || k == GLFW.GLFW_KEY_SPACE) {
				dropdown.select(ddHover);
				host.click();
				close();
				return true;
			}
			return false;
		}

		public void draw(Host host, GuiGraphicsExtractor graphics, int viewTop, int viewBottom, int bottom, int mx, int my, float alpha) {
			this.bottom = bottom;
			if (dropdown == null) return;
			if (!dropdown.drawn || dropdown.rowY + ROW_H <= viewTop || dropdown.rowY >= viewBottom) close();
			dropdownAnim = dropdownClosing ? retreat(dropdownAnim, host.delta(), 0.10f) : advance(dropdownAnim, host.delta(), 0.14f);

			if (dropdownClosing && dropdownAnim <= 0) {
				dropdown = null;
				return;
			}

			layout(host);
			float e = easeOutCubic(dropdownAnim);
			float o = alpha * e;
			boolean up = ddY < dropdown.rowY;
			int visible = Math.max(1, Math.round(ddH * e));
			int slide = Math.round((1 - e) * 4) * (up ? 1 : -1);
			int top = up ? ddY + ddH - visible : ddY;

			int hoverIdx = dropdownIndexAt(mx, my);
			if (hoverIdx >= 0) ddHover = hoverIdx;

			graphics.enableScissor(ddX - 1, top - 1, ddX + ddW + 3, top + visible + 3);
			int y0 = ddY + slide;

			graphics.fill(ddX + 2, y0 + 2, ddX + ddW + 2, y0 + ddH + 2, col(0x66000000, o));
			outline(graphics, ddX, y0, ddX + ddW, y0 + ddH, col(C_BLACK, o));
			graphics.fill(ddX + 1, y0 + 1, ddX + ddW - 1, y0 + ddH - 1, col(0xFF222222, o * host.config().menuOpacity));
			graphics.fill(ddX + 1, y0 + 1, ddX + ddW - 1, y0 + 2, col(C_BEVEL_HI, o));

			int sel = dropdown.selectedIndex();
			for (int i = 0; i < dropdown.count(); i++) {
				int iy = y0 + 1 + i * DD_ITEM_H;

				if (i == ddHover) {
					graphics.fill(ddX + 1, iy, ddX + ddW - 1, iy + DD_ITEM_H, col(0x1CFFFFFF, o));
					graphics.fill(ddX + 1, iy, ddX + 2, iy + DD_ITEM_H, col(host.accent(), o));
				}

				if (i == sel) graphics.fill(ddX + 6, iy + 5, ddX + 9, iy + 8, col(host.accent(), o));
				int tc = i == sel ? host.accent() : i == ddHover ? C_TEXT : C_TEXT_DIM;

				graphics.text(host.font(), dropdown.nameAt(i), ddX + 13, iy + 3, col(tc, o), (i == sel || i == ddHover) && host.config().menuTextShadow);
			}
			graphics.disableScissor();
		}
	}

	public static final class ColorPicker {
		public static final int PK_W = 146;
		public static final int PK_H = 226;
		public static final int PK_SV = 110;
		private boolean pickerOpen;
		private boolean pickerClosing;
		private float pickerAnim;
		private int pkX, pkY, pickerOriginal;
		private float pkH, pkS, pkV;
		private int pkDrag;
		private String hexText = "";
		private boolean hexFocused;
		private boolean hexSelected;
		private float caret;
		private ColorRow pickerRow;
		private final Button pkReset = new Button("Reset", () -> setPickerColor(pickerRow != null ? pickerRow.def : DEFAULT_ACCENT));
		private final Button pkDone = new Button("Done", this::close);

		private int picked() {
			return pickerRow == null ? DEFAULT_ACCENT : pickerRow.get.getAsInt() | 0xFF000000;
		}

		public void open(ColorRow row) {
			pickerRow = row;
			pickerOpen = true;
			pickerClosing = false;
			pickerAnim = 0;
			pickerOriginal = picked();

			float[] hsv = rgbToHsv(picked());

			pkH = hsv[0];
			pkS = hsv[1];
			pkV = hsv[2];
			hexText = hex(picked());
			hexFocused = false;
		}

		public void close() {
			if (pickerOpen) pickerClosing = true;
			hexFocused = false;
			pkDrag = 0;
		}

		public boolean isActive() {
			return pickerOpen && !pickerClosing;
		}

		public boolean mouseDragged(double mx, double my) {
			if (pkDrag <= 0 || !isActive()) return false;
			pickerDrag(mx, my);
			return true;
		}

		public boolean mouseReleased() {
			if (pkDrag <= 0) return false;
			pkDrag = 0;
			return true;
		}

		public boolean isOpenFor(ColorRow row) {
			return isActive() && pickerRow == row;
		}

		private void setPickerColor(int argb) {
			float[] hsv = rgbToHsv(argb);
			if (hsv[1] > 0.001f && hsv[2] > 0.001f) pkH = hsv[0];
			pkS = hsv[1];
			pkV = hsv[2];
			if (pickerRow != null) pickerRow.set.accept(0xFF000000 | (argb & 0xFFFFFF));
			if (!hexFocused) hexText = hex(picked());
		}

		private void applyHsv() {
			if (pickerRow != null) pickerRow.set.accept(hsvToRgb(pkH, pkS, pkV));
			if (!hexFocused) hexText = hex(picked());
		}

		private int svX() { return pkX + 8; }
		private int svY() { return pkY + 22; }
		private int hueX() { return pkX + 8 + PK_SV + 6; }
		private int barX() { return pkX + 18; }
		private int barW() { return 92; }
		private int barY(int i) { return pkY + 22 + PK_SV + 10 + i * 12; }
		private int hexX() { return pkX + 18; }
		private int hexY() { return pkY + 22 + PK_SV + 10 + 3 * 12 + 2; }

		public boolean contains(double mx, double my) {
			return pickerOpen && mx >= pkX && mx < pkX + PK_W && my >= pkY && my < pkY + PK_H;
		}

		private boolean overPickerClose(double mx, double my) {
			int bx = pkX + PK_W - 4 - 12, by = pkY + 3;
			return mx >= bx && mx < bx + 12 && my >= by && my < by + 12;
		}

		private void pickerDrag(double mx, double my) {
			switch (pkDrag) {
				case 1 -> {
					pkS = clamp((float) (mx - svX()) / (PK_SV - 1), 0, 1);
					pkV = 1 - clamp((float) (my - svY()) / (PK_SV - 1), 0, 1);
					applyHsv();
				}

				case 2 -> {
					pkH = clamp((float) (my - svY()) / (PK_SV - 1), 0, 1) * 360f;
					if (pkH >= 360f) pkH = 359.9f;
					applyHsv();
				}

				case 3, 4, 5 -> {
					int v = Math.round(clamp((float) (mx - barX()) / (barW() - 1), 0, 1) * 255);
					int c = picked();
					int shift = pkDrag == 3 ? 16 : pkDrag == 4 ? 8 : 0;
					c = (c & ~(0xFF << shift)) | (v << shift);
					setPickerColor(c);
				}
				default -> {}
			}
		}

		public boolean mouseClicked(Host host, double mx, double my, int button) {
			if (button != 0) return true;
			if (overPickerClose(mx, my)) {
				host.click();
				close();
				return true;
			}

			boolean wasFocused = hexFocused;
			hexFocused = false;
			if (wasFocused) commitHex();
			if (mx >= svX() && mx < svX() + PK_SV && my >= svY() && my < svY() + PK_SV) pkDrag = 1;
			else if (mx >= hueX() - 1 && mx < hueX() + 13 && my >= svY() && my < svY() + PK_SV) pkDrag = 2;
			else {
				for (int i = 0; i < 3; i++) {
					if (mx >= barX() - 2 && mx < barX() + barW() + 2 && my >= barY(i) - 2 && my < barY(i) + 8) pkDrag = 3 + i;
				}
			}

			if (pkDrag > 0) {
				pickerDrag(mx, my);
				return true;
			}

			if (mx >= hexX() && mx < hexX() + 56 && my >= hexY() && my < hexY() + 13) {
				hexFocused = true;
				hexSelected = false;
				caret = 0;
				return true;
			}

			for (Button b : new Button[]{pkReset, pkDone}) {
				if (b.contains(mx, my)) {
					host.click();
					b.action.run();
					return true;
				}
			}
			return true;
		}

		private void commitHex() {
			if (hexText.length() == 6) {
				try {
					setPickerColor(0xFF000000 | Integer.parseInt(hexText, 16));
				} catch (NumberFormatException ignored) {}
			}
			hexText = hex(picked());
		}

		public boolean keyPressed(KeyEvent event) {
			int key = event.key();
			if (hexFocused) {
				if (event.isSelectAll()) {
					hexSelected = !hexText.isEmpty();
					return true;
				}

				if (event.isCopy() || event.isCut()) {
					if (!hexText.isEmpty()) Minecraft.getInstance().keyboardHandler.setClipboard("#" + hexText.toUpperCase());
					if (event.isCut()) {
						hexText = "";
						hexSelected = false;
					}
					return true;
				}

				if (event.isPaste()) {
					String digits = Minecraft.getInstance().keyboardHandler.getClipboard().replaceAll("(?i)^\\s*(#|0x)", "").replaceAll("[^0-9a-fA-F]", "").toUpperCase();
					String base = hexSelected ? "" : hexText;
					hexText = (base + digits).substring(0, Math.min(6, base.length() + digits.length()));
					hexSelected = false;
					caret = 0;
					if (hexText.length() == 6) {
						try {
							setPickerColor(0xFF000000 | Integer.parseInt(hexText, 16));
						} catch (NumberFormatException ignored) {}
					}
					return true;
				}

				if (key == GLFW.GLFW_KEY_BACKSPACE) {
					if (hexSelected || event.hasControlDownWithQuirk()) hexText = "";
					else if (!hexText.isEmpty()) hexText = hexText.substring(0, hexText.length() - 1);
					hexSelected = false;
					caret = 0;
					return true;
				}

				if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_HOME || key == GLFW.GLFW_KEY_END) {
					hexSelected = false;
					return true;
				}

				if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_ESCAPE) {
					hexFocused = false;
					commitHex();
					return true;
				}
				return true;
			}

			if (key == GLFW.GLFW_KEY_ESCAPE) {
				close();
				return true;
			}
			return false;
		}

		public boolean charTyped(CharacterEvent event) {
			if (isActive() && hexFocused) {
				String character = event.codepointAsString();
				if (character.length() == 1 && "0123456789abcdefABCDEF".contains(character) && (hexSelected || hexText.length() < 6)) {
					if (hexSelected) hexText = "";
					hexSelected = false;
					hexText += character.toUpperCase();
					caret = 0;
					if (hexText.length() == 6) {
						try {
							setPickerColor(0xFF000000 | Integer.parseInt(hexText, 16));
						} catch (NumberFormatException ignored) {}
					}
				}
				return true;
			}
			return false;
		}

		public void draw(Host host, GuiGraphicsExtractor graphics, int x, int y, boolean leftSide, int mx, int my, float alpha) {
			if (!pickerOpen) return;
			pickerAnim = pickerClosing ? retreat(pickerAnim, host.delta(), 0.12f) : advance(pickerAnim, host.delta(), 0.16f);
			if (pickerClosing && pickerAnim <= 0) {
				pickerOpen = false;
				return;
			}

			pkX = x;
			pkY = y;
			float ease = easeOutCubic(pickerAnim);
			float o = alpha * ease;
			int slide = host.config().menuReduceMotion ? 0 : Math.round((1 - ease) * 8) * (leftSide ? 1 : -1);
			int x0 = pkX;
			pkX += slide;
			caret += host.delta();

			int x1 = pkX, y1 = pkY, x2 = pkX + PK_W, y2 = pkY + PK_H;
			float fo = o * host.config().menuOpacity;
			graphics.fill(x1 + 2, y1 + 2, x2 + 2, y2 + 2, col(0x66000000, fo));
			outline(graphics, x1, y1, x2, y2, col(C_BLACK, o));
			graphics.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, col(C_FILL, fo));
			graphics.fill(x1 + 1, y1 + 1, x2 - 1, y1 + 2, col(C_BEVEL_HI, fo));
			graphics.fill(x1 + 1, y1 + 2, x1 + 2, y2 - 1, col(C_BEVEL_HI, fo));
			graphics.fill(x1 + 2, y2 - 2, x2 - 1, y2 - 1, col(C_BEVEL_LO, fo));
			graphics.fill(x2 - 2, y1 + 2, x2 - 1, y2 - 2, col(C_BEVEL_LO, fo));
			graphics.fill(x1 + 2, y1 + 2, x2 - 2, y1 + 17, col(C_HEADER, fo));
			graphics.fill(x1 + 2, y1 + 17, x2 - 2, y1 + 18, col(C_BLACK, o));
			graphics.text(host.font(), pickerRow != null ? pickerRow.title : "Colour", x1 + 7, y1 + 6, col(C_TEXT, o), host.config().menuTextShadow);

			int bx = x2 - 4 - 12, by = y1 + 3;
			boolean closeHov = overPickerClose(mx, my);
			outline(graphics, bx, by, bx + 12, by + 12, col(C_BLACK, o));
			graphics.fill(bx + 1, by + 1, bx + 11, by + 11, col(closeHov ? 0xFF383838 : 0xFF2B2B2B, fo));

			int xc = col(closeHov ? host.accent() : C_TEXT_DIM, o);
			for (int i = 0; i < 6; i++) {
				graphics.fill(bx + 3 + i, by + 3 + i, bx + 4 + i, by + 4 + i, xc);
				graphics.fill(bx + 8 - i, by + 3 + i, bx + 9 - i, by + 4 + i, xc);
			}

			int sx = svX(), sy = svY();
			graphics.fill(sx - 1, sy - 1, sx + PK_SV + 1, sy + PK_SV + 1, col(C_BLACK, o));
			for (int i = 0; i < PK_SV; i++) {
				int top = hsvToRgb(pkH, i / (float) (PK_SV - 1), 1);
				graphics.fillGradient(sx + i, sy, sx + i + 1, sy + PK_SV, col(top, o), col(0xFF000000, o));
			}

			int mxp = sx + Math.round(pkS * (PK_SV - 1)), myp = sy + Math.round((1 - pkV) * (PK_SV - 1));
			ring(graphics, mxp - 3, myp - 3, 7, col(C_BLACK, o));
			ring(graphics, mxp - 2, myp - 2, 5, col(0xFFFFFFFF, o));

			int hx = hueX();
			graphics.fill(hx - 1, sy - 1, hx + 13, sy + PK_SV + 1, col(C_BLACK, o));
			for (int k = 0; k < 6; k++) {
				int ya = sy + Math.round(k * PK_SV / 6f), yb = sy + Math.round((k + 1) * PK_SV / 6f);
				graphics.fillGradient(hx, ya, hx + 12, yb, col(hsvToRgb(k * 60f, 1, 1), o), col(hsvToRgb((k + 1) * 60f % 360f, 1, 1), o));
			}

			int hy = sy + Math.round(pkH / 360f * (PK_SV - 1));
			graphics.fill(hx - 2, hy - 1, hx + 14, hy + 2, col(C_BLACK, o));
			graphics.fill(hx - 1, hy, hx + 13, hy + 1, col(0xFFFFFFFF, o));

			int c = picked();
			String[] names = {"R", "G", "B"};
			for (int i = 0; i < 3; i++) {
				int shift = 16 - i * 8;
				int val = (c >> shift) & 0xFF;
				int yy = barY(i);
				graphics.text(host.font(), names[i], x1 + 8, yy - 1, col(C_TEXT_DIM, o), false);
				int bxx = barX(), bw = barW();
				graphics.fill(bxx - 1, yy - 1, bxx + bw + 1, yy + 7, col(C_BLACK, o));

				for (int j = 0; j < bw; j++) {
					int v = Math.round(j / (float) (bw - 1) * 255);
					int cc = 0xFF000000 | (c & ~(0xFF << shift)) | (v << shift);
					graphics.fill(bxx + j, yy, bxx + j + 1, yy + 6, col(cc, o));
				}

				int kx = bxx + Math.round(val / 255f * (bw - 1));
				graphics.fill(kx - 2, yy - 2, kx + 3, yy + 8, col(C_BLACK, o));
				graphics.fill(kx - 1, yy - 1, kx + 2, yy + 7, col(0xFFF0F0F0, o));

				String num = String.valueOf(val);
				graphics.text(host.font(), num, x2 - 8 - host.font().width(num), yy - 1, col(C_TEXT, o), false);
			}

			int ex = hexX(), ey = hexY();
			graphics.text(host.font(), "#", x1 + 8, ey + 3, col(C_TEXT_DIM, o), false);
			outline(graphics, ex, ey, ex + 56, ey + 13, col(hexFocused ? host.accent() : C_BLACK, o));
			graphics.fill(ex + 1, ey + 1, ex + 55, ey + 12, col(0xFF141414, fo));

			String shown = hexText.toUpperCase();
			if (hexFocused && hexSelected && !shown.isEmpty()) {
				graphics.fill(ex + 3, ey + 2, ex + 5 + host.font().width(shown), ey + 11, col(host.accentDark(), o));
			}

			graphics.text(host.font(), shown, ex + 4, ey + 3, col(C_TEXT, o), false);
			if (hexFocused && !hexSelected && (caret % 1.0f) < 0.55f) {
				int cxp = ex + 4 + host.font().width(shown);
				graphics.fill(cxp, ey + 2, cxp + 1, ey + 11, col(C_TEXT, o));
			}

			int pvx = ex + 62, pvw = x2 - 8 - pvx;
			graphics.fill(pvx - 1, ey - 1, pvx + pvw + 1, ey + 14, col(C_BLACK, o));
			graphics.fill(pvx, ey, pvx + pvw / 2, ey + 13, col(pickerOriginal, o));
			graphics.fill(pvx + pvw / 2, ey, pvx + pvw, ey + 13, col(c, o));

			int bw2 = (PK_W - 16 - 4) / 2, byy = y2 - 6 - 16;
			pkReset.x = x1 + 8;
			pkReset.y = byy;
			pkReset.w = bw2;
			pkReset.h = 16;
			pkDone.x = x1 + 8 + bw2 + 4;
			pkDone.y = byy;
			pkDone.w = bw2;
			pkDone.h = 16;
			pkReset.draw(host, graphics, mx, my, o);
			pkDone.draw(host, graphics, mx, my, o);

			pkX = x0;
		}
	}
}
