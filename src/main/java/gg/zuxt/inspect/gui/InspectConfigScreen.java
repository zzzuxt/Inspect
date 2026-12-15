package gg.zuxt.inspect.gui;

import gg.zuxt.inspect.Inspect;
import gg.zuxt.inspect.InspectController;
import gg.zuxt.inspect.anim.ItemCategory;
import gg.zuxt.inspect.config.InspectConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.jspecify.annotations.NonNull;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public class InspectConfigScreen extends Screen {
	private static final int C_BLACK = 0xFF000000;
	private static final int C_FILL = 0xFF1C1C1C;
	private static final int C_HEADER = 0xFF262626;
	private static final int C_BEVEL_HI = 0xFF3D3D3D;
	private static final int C_BEVEL_LO = 0xFF111111;
	private static final int C_TEXT = 0xFFE4E4E4;
	private static final int C_TEXT_DIM = 0xFF9C9C9C;
	private static final int C_TEXT_FAINT = 0xFF626262;
	private static final int C_ACCENT = 0xFFE3B341;
	private static final int C_ACCENT_DARK = 0xFF7A5E1F;
	private static final int C_TRACK = 0xFF2E2E2E;
	private static final int C_KNOB = 0xFFC4C4C4;
	private static final int C_KNOB_HI = 0xFFF0F0F0;
	private static final int C_KNOB_LO = 0xFF6E6E6E;

	private static final int PANEL_W = 236;
	private static final int HEADER_H = 18;
	private static final int TABS_H = 15;
	private static final int FOOTER_H = 46;
	private static final int ROW_H = 18;
	private static final int SECTION_H = 14;

	private static final String[] TAB_NAMES = {"General", "Behaviour", "Items"};

	private final Screen parent;
	private final InspectConfig cfg = InspectConfig.get();
	private final List<List<Row>> tabs = new ArrayList<>();
	private final Button[] buttons = new Button[3];

	private int tab;
	private int prevTab;
	private float tabSwitch = 1.0f;
	private float underlineX = -1, underlineW;

	private float scroll, scrollTarget;
	private Row dragging;
	private Row hoveredRow;
	private String descShown = "";
	private float descAnim = 1.0f;

	private float open;
	private boolean closing;
	private float close;
	private long lastNanos;
	private float dt;
	private float resetConfirm;

	// layout (recomputed each frame)
	private int px, py, ph, cx, cy, cw, ch, footY;

	public InspectConfigScreen(Screen parent) {
		super(Component.literal("Inspect Settings"));
		this.parent = parent;
	}

	// ------------------------------------------------------------------ setup

	@Override
	protected void init() {
		tabs.clear();

		List<Row> general = new ArrayList<>();
		general.add(new Toggle("Enabled", "Master switch for the inspect animation.",
				() -> cfg.enabled, v -> cfg.enabled = v));
		general.add(new Section("Timing"));
		general.add(new Slider("Speed", "Playback speed of every inspect animation.",
				0.25f, 3.0f, 0.05f, () -> cfg.speed, v -> cfg.speed = v, v -> String.format("%.2fx", v)));
		general.add(new Slider("Duration", "Stretches the middle of the inspect so it lingers longer. Raising and lowering keep their speed.",
				0.5f, 3.0f, 0.05f, () -> cfg.duration, v -> cfg.duration = v, v -> String.format("%.2fx", v)));
		general.add(new Slider("Ease In", "How long the hand takes to blend from whatever it was doing into the inspect.",
				0.05f, 0.8f, 0.01f, () -> cfg.easeIn, v -> cfg.easeIn = v, v -> String.format("%.2fs", v)));
		general.add(new Section("Rare"));
		general.add(new Toggle("Rare Animations", "Sometimes play a special variant instead of the usual inspect.",
				() -> cfg.rareEnabled, v -> cfg.rareEnabled = v));
		general.add(new Slider("Chance", "Chance that an inspect uses the rare variant.",
				0.0f, 1.0f, 0.01f, () -> cfg.rareChance, v -> cfg.rareChance = v, v -> Math.round(v * 100) + "%"));
		general.add(new Section("Hand"));
		general.add(new Cycle<>("Show Arm", "Draw your arm holding the item. Vanilla only shows it when your hand is empty.",
				InspectConfig.ArmMode.values(), () -> cfg.armMode, v -> cfg.armMode = v, m -> m.label));
		tabs.add(general);

		List<Row> behaviour = new ArrayList<>();
		behaviour.add(new Section("Playback"));
		behaviour.add(new Toggle("Repeat Animation", "Loop the inspect until something interrupts it.",
				() -> cfg.repeat, v -> cfg.repeat = v));
		behaviour.add(new Toggle("Re-press Restarts", "Pressing the key again restarts the inspect, blending smoothly into the new one.",
				() -> cfg.restartOnPress, v -> cfg.restartOnPress = v));
		behaviour.add(new Toggle("Idle Sway", "Adds a faint hand drift on top of the animation so it never looks frozen.",
				() -> cfg.idleSway, v -> cfg.idleSway = v));
		behaviour.add(new Section("Interrupts"));
		behaviour.add(new Toggle("Swing Interrupts", "Attacking or punching fades the inspect out under the swing.",
				() -> cfg.swingInterrupts, v -> cfg.swingInterrupts = v));
		behaviour.add(new Toggle("Inspect While Digging", "Allow inspecting while mining a block. Off: mining cancels it.",
				() -> cfg.allowWhileDigging, v -> cfg.allowWhileDigging = v));
		behaviour.add(new Slider("Interrupt Fade Out", "How quickly an interrupted inspect fades out.",
				0.05f, 0.6f, 0.01f, () -> cfg.interruptFade, v -> cfg.interruptFade = v, v -> String.format("%.2fs", v)));
		behaviour.add(new Toggle("Lower Off-Hand", "Tucks the off-hand item down while inspecting.",
				() -> cfg.lowerOffhand, v -> cfg.lowerOffhand = v));
		tabs.add(behaviour);

		List<Row> items = new ArrayList<>();
		items.add(new Section("Unique Animations"));
		for (ItemCategory c : ItemCategory.values()) {
			if (c == ItemCategory.GLOBAL) continue;
			items.add(new Toggle(c.label, "On: " + c.label.toLowerCase() + " use their own inspect. Off: they use the global one.",
					() -> cfg.usesUnique(c), v -> cfg.setUnique(c, v)));
		}
		tabs.add(items);

		buttons[0] = new Button("Preview", () -> {
			if (minecraft.player != null) InspectController.preview();
		});
		buttons[1] = new Button("Reset", () -> {
			if (resetConfirm > 0) {
				cfg.resetToDefaults();
				resetConfirm = 0;
			} else {
				resetConfirm = 2.5f;
			}
		});
		buttons[2] = new Button("Done", this::onClose);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		if (!closing) {
			closing = true;
			close = 0;
		}
	}

	@Override
	public void removed() {
		InspectConfig.save();
	}

	// ------------------------------------------------------------------ layout

	private void layout() {
		ph = Math.min(222, this.height - 16);
		int baseX = this.width < PANEL_W * 2 + 40 ? (this.width - PANEL_W) / 2 : 14;
		float e = easeOutCubic(open) * (1 - easeInCubic(close));
		px = baseX - Math.round((1 - e) * 14);
		py = (this.height - ph) / 2;
		cx = px + 7;
		cw = PANEL_W - 14;
		cy = py + HEADER_H + TABS_H + 4;
		footY = py + ph - FOOTER_H;
		ch = footY - cy - 2;
	}

	private float alpha() {
		return easeOutCubic(open) * (1 - easeInCubic(close));
	}

	// ------------------------------------------------------------------ rendering

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		int a = Math.round(alpha() * 0x50);
		g.fill(0, 0, this.width, this.height, a << 24);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		long now = System.nanoTime();
		dt = lastNanos == 0 ? 0 : Math.min(0.1f, (now - lastNanos) / 1.0E9f);
		lastNanos = now;

		open = Math.min(1, open + dt / 0.22f);
		if (closing) {
			close = Math.min(1, close + dt / 0.14f);
			if (close >= 1) {
				this.minecraft.gui.setScreen(parent);
				return;
			}
		}
		tabSwitch = Math.min(1, tabSwitch + dt / 0.18f);
		descAnim = Math.min(1, descAnim + dt / 0.15f);
		if (resetConfirm > 0) resetConfirm = Math.max(0, resetConfirm - dt);

		layout();
		float a = alpha();
		if (a <= 0.01f) return;

		drawPanel(g, a);
		drawHeader(g, a);
		drawTabs(g, mouseX, mouseY, a);
		drawContent(g, mouseX, mouseY, a);
		drawFooter(g, mouseX, mouseY, a);

		super.extractRenderState(g, mouseX, mouseY, partialTick);
	}

	private void drawPanel(GuiGraphicsExtractor g, float a) {
		int x1 = px, y1 = py, x2 = px + PANEL_W, y2 = py + ph;
		g.fill(x1 + 2, y1 + 2, x2 + 2, y2 + 2, col(0x66000000, a)); // hard drop shadow
		g.fill(x1, y1, x2, y2, col(C_BLACK, a));
		g.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, col(C_FILL, a));
		g.fill(x1 + 1, y1 + 1, x2 - 1, y1 + 2, col(C_BEVEL_HI, a));
		g.fill(x1 + 1, y1 + 1, x1 + 2, y2 - 1, col(C_BEVEL_HI, a));
		g.fill(x1 + 1, y2 - 2, x2 - 1, y2 - 1, col(C_BEVEL_LO, a));
		g.fill(x2 - 2, y1 + 1, x2 - 1, y2 - 1, col(C_BEVEL_LO, a));
	}

	private void drawHeader(GuiGraphicsExtractor g, float a) {
		int x1 = px + 2, y1 = py + 2, x2 = px + PANEL_W - 2, y2 = py + HEADER_H;
		g.fill(x1, y1, x2, y2, col(C_HEADER, a));
		g.fill(x1, y2, x2, y2 + 1, col(C_BLACK, a));
		g.fill(px + 7, py + 7, px + 11, py + 11, col(C_ACCENT, a));
		g.text(font, "Inspect", px + 15, py + 6, col(C_TEXT, a), true);
		String key = Inspect.inspectKey != null ? Inspect.inspectKey.getTranslatedKeyMessage().getString() : "?";
		String hint = "[" + key + "] to inspect";
		g.text(font, hint, px + PANEL_W - 8 - font.width(hint), py + 6, col(C_TEXT_FAINT, a), false);
	}

	private void drawTabs(GuiGraphicsExtractor g, int mx, int my, float a) {
		int ty = py + HEADER_H + 1;
		int segW = cw / TAB_NAMES.length;
		for (int i = 0; i < TAB_NAMES.length; i++) {
			int sx = cx + i * segW;
			boolean hover = !closing && mx >= sx && mx < sx + segW && my >= ty && my < ty + TABS_H;
			int c = i == tab ? C_TEXT : hover ? 0xFFC8C8C8 : C_TEXT_DIM;
			int tw = font.width(TAB_NAMES[i]);
			g.text(font, TAB_NAMES[i], sx + (segW - tw) / 2, ty + 4, col(c, a), i == tab);
		}
		int tw = font.width(TAB_NAMES[tab]);
		float targetX = cx + tab * segW + (segW - tw) / 2.0f - 2;
		float targetW = tw + 4;
		if (underlineX < 0) {
			underlineX = targetX;
			underlineW = targetW;
		}
		float k = 1 - (float) Math.exp(-dt / 0.045f);
		underlineX += (targetX - underlineX) * k;
		underlineW += (targetW - underlineW) * k;
		int ux = Math.round(underlineX);
		g.fill(cx, ty + TABS_H, cx + cw, ty + TABS_H + 1, col(0xFF2C2C2C, a));
		g.fill(ux, ty + TABS_H - 1, ux + Math.round(underlineW), ty + TABS_H + 1, col(C_ACCENT, a));
	}

	private void drawContent(GuiGraphicsExtractor g, int mx, int my, float a) {
		List<Row> rows = tabs.get(tab);
		int total = 0;
		for (Row r : rows) total += r.height();
		float maxScroll = Math.max(0, total - ch);
		scrollTarget = clamp(scrollTarget, 0, maxScroll);
		scroll += (scrollTarget - scroll) * (1 - (float) Math.exp(-dt / 0.06f));
		if (Math.abs(scroll - scrollTarget) < 0.2f) scroll = scrollTarget;

		float te = easeOutCubic(tabSwitch);
		float ca = a * te;
		int slideX = Math.round((1 - te) * 8 * Integer.signum(tab - prevTab));

		boolean mouseIn = !closing && mx >= cx && mx < cx + cw && my >= cy && my < cy + ch;
		hoveredRow = null;

		g.enableScissor(cx - 3, cy, cx + cw + 3, cy + ch);
		int y = cy - Math.round(scroll);
		for (Row r : rows) {
			int h = r.height();
			boolean hover = mouseIn && dragging == null && my >= y && my < y + h && r.interactive();
			if (dragging == r) hover = true;
			if (hover) hoveredRow = r;
			r.hover += ((hover ? 1 : 0) - r.hover) * (1 - (float) Math.exp(-dt / 0.05f));
			if (y + h > cy && y < cy + ch) {
				r.draw(g, cx + slideX, y, cw, mx, my, ca);
			}
			y += h;
		}
		g.disableScissor();

		// scrollbar: 2px, only when needed
		if (maxScroll > 0) {
			int barH = Math.max(12, Math.round(ch * (ch / (float) total)));
			int barY = cy + Math.round((ch - barH) * (scroll / maxScroll));
			g.fill(px + PANEL_W - 5, cy, px + PANEL_W - 3, cy + ch, col(0xFF141414, a));
			g.fill(px + PANEL_W - 5, barY, px + PANEL_W - 3, barY + barH, col(0xFF555555, a));
		}
	}

	private void drawFooter(GuiGraphicsExtractor g, int mx, int my, float a) {
		g.fill(px + 2, footY, px + PANEL_W - 2, footY + 1, col(C_BLACK, a));
		g.fill(px + 2, footY + 1, px + PANEL_W - 2, py + ph - 2, col(0xFF181818, a));

		String desc = hoveredRow != null ? hoveredRow.desc : "Hover a setting for details.";
		if (!desc.equals(descShown)) {
			descShown = desc;
			descAnim = 0;
		}
		int dc = hoveredRow != null ? C_TEXT_DIM : C_TEXT_FAINT;
		g.textWithWordWrap(font, Component.literal(descShown), cx, footY + 5, cw, col(dc, a * (0.25f + 0.75f * easeOutCubic(descAnim))), false);

		int by = py + ph - 19;
		int gap = 4;
		int bw = (cw - gap * 2) / 3;
		for (int i = 0; i < 3; i++) {
			Button b = buttons[i];
			b.x = cx + i * (bw + gap);
			b.y = by;
			b.w = bw;
			b.h = 14;
		}
		buttons[0].enabled = minecraft.player != null && cfg.enabled;
		buttons[1].label = resetConfirm > 0 ? "Confirm?" : "Reset";
		for (Button b : buttons) b.draw(g, mx, my, a);
	}

	// ------------------------------------------------------------------ input

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
		if (closing) return true;
		double mx = e.x(), my = e.y();
		int button = e.button();

		int ty = py + HEADER_H + 1;
		int segW = cw / TAB_NAMES.length;
		if (button == 0 && my >= ty && my < ty + TABS_H && mx >= cx && mx < cx + cw) {
			int i = (int) ((mx - cx) / segW);
			if (i >= 0 && i < TAB_NAMES.length && i != tab) {
				prevTab = tab;
				tab = i;
				tabSwitch = 0;
				scroll = scrollTarget = 0;
				click();
			}
			return true;
		}

		for (Button b : buttons) {
			if (button == 0 && b.enabled && b.contains(mx, my)) {
				click();
				b.action.run();
				return true;
			}
		}

		if (mx >= cx && mx < cx + cw && my >= cy && my < cy + ch) {
			int y = cy - Math.round(scroll);
			for (Row r : tabs.get(tab)) {
				int h = r.height();
				if (my >= y && my < y + h && r.interactive()) {
					if (r.mouseDown(mx, cx, cw, button)) {
						click();
						if (r instanceof Slider) dragging = r;
					}
					return true;
				}
				y += h;
			}
		}
		return super.mouseClicked(e, doubleClick);
	}

	@Override
	public boolean mouseDragged(@NonNull MouseButtonEvent e, double dx, double dy) {
		if (dragging != null) {
			dragging.drag(e.x(), cx, cw);
			return true;
		}
		return super.mouseDragged(e, dx, dy);
	}

	@Override
	public boolean mouseReleased(@NonNull MouseButtonEvent e) {
		if (dragging != null) {
			dragging = null;
			return true;
		}
		return super.mouseReleased(e);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double h, double v) {
		scrollTarget -= (float) v * ROW_H * 1.5f;
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (hoveredRow instanceof Slider s && (e.key() == GLFW.GLFW_KEY_LEFT || e.key() == GLFW.GLFW_KEY_RIGHT)) {
			s.nudge(e.key() == GLFW.GLFW_KEY_RIGHT ? 1 : -1);
			return true;
		}
		if (e.key() == GLFW.GLFW_KEY_TAB) {
			prevTab = tab;
			tab = (tab + 1) % TAB_NAMES.length;
			tabSwitch = 0;
			scroll = scrollTarget = 0;
			return true;
		}
		return super.keyPressed(e);
	}

	private void click() {
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
	}

	private abstract class Row {
		final String label;
		final String desc;
		float hover;

		Row(String label, String desc) {
			this.label = label;
			this.desc = desc;
		}

		int height() {
			return ROW_H;
		}

		boolean interactive() {
			return true;
		}

		void draw(GuiGraphicsExtractor g, int x, int y, int w, int mx, int my, float a) {
			if (hover > 0.01f) {
				g.fill(x - 3, y, x + w + 3, y + ROW_H, col(0x14FFFFFF, a * hover));
				g.fill(x - 3, y, x - 2, y + ROW_H, col(C_ACCENT, a * hover));
			}
			g.text(font, label, x + 2, y + 5, col(C_TEXT, a), true);
		}

		boolean mouseDown(double mx, int x, int w, int button) {
			return false;
		}

		void drag(double mx, int x, int w) {
		}
	}

	private final class Section extends Row {
		Section(String label) {
			super(label, "");
		}

		@Override
		int height() {
			return SECTION_H;
		}

		@Override
		boolean interactive() {
			return false;
		}

		@Override
		void draw(GuiGraphicsExtractor g, int x, int y, int w, int mx, int my, float a) {
			int ty = y + 4;
			g.text(font, label, x + 2, ty, col(C_TEXT_FAINT, a), false);
			int lx = x + 6 + font.width(label);
			g.fill(lx, ty + 4, x + w, ty + 5, col(0xFF2C2C2C, a));
		}
	}

	private final class Toggle extends Row {
		final Supplier<Boolean> get;
		final Consumer<Boolean> set;
		float k = -1;

		Toggle(String label, String desc, Supplier<Boolean> get, Consumer<Boolean> set) {
			super(label, desc);
			this.get = get;
			this.set = set;
		}

		@Override
		void draw(GuiGraphicsExtractor g, int x, int y, int w, int mx, int my, float a) {
			super.draw(g, x, y, w, mx, my, a);
			float target = get.get() ? 1 : 0;
			if (k < 0) k = target;
			k += (target - k) * (1 - (float) Math.exp(-dt / 0.04f));

			int tx = x + w - 24, ty = y + 4;
			g.fill(tx, ty, tx + 22, ty + 10, col(C_BLACK, a));
			g.fill(tx + 1, ty + 1, tx + 21, ty + 9, col(lerpColor(C_TRACK, C_ACCENT_DARK, k), a));
			int kx = tx + 1 + Math.round(k * 12);
			knob(g, kx, ty + 1, 8, 8, lerpColor(C_KNOB, 0xFFF2D27A, k * hover * 0.6f), a);
		}

		@Override
		boolean mouseDown(double mx, int x, int w, int button) {
			if (button != 0) return false;
			set.accept(!get.get());
			return true;
		}
	}

	private final class Slider extends Row {
		static final int TRACK_W = 86;
		final float min, max, step;
		final Supplier<Float> get;
		final Consumer<Float> set;
		final Function<Float, String> fmt;
		float shown = Float.NaN;

		Slider(String label, String desc, float min, float max, float step, Supplier<Float> get, Consumer<Float> set, Function<Float, String> fmt) {
			super(label, desc);
			this.min = min;
			this.max = max;
			this.step = step;
			this.get = get;
			this.set = set;
			this.fmt = fmt;
		}

		@Override
		void draw(GuiGraphicsExtractor g, int x, int y, int w, int mx, int my, float a) {
			super.draw(g, x, y, w, mx, my, a);
			float frac = (get.get() - min) / (max - min);
			if (Float.isNaN(shown)) shown = frac;
			shown += (frac - shown) * (1 - (float) Math.exp(-dt / 0.035f));

			int tx = x + w - TRACK_W - 2, cyy = y + 9;
			String v = fmt.apply(get.get());
			g.text(font, v, tx - 6 - font.width(v), y + 5, col(hover > 0.5f ? C_TEXT : C_TEXT_DIM, a), true);

			g.fill(tx, cyy - 2, tx + TRACK_W, cyy + 2, col(C_BLACK, a));
			g.fill(tx + 1, cyy - 1, tx + TRACK_W - 1, cyy + 1, col(C_TRACK, a));
			int hx = tx + Math.round(shown * (TRACK_W - 6));
			g.fill(tx + 1, cyy - 1, hx + 1, cyy + 1, col(C_ACCENT_DARK, a));
			g.fill(hx, cyy - 6, hx + 6, cyy + 6, col(C_BLACK, a));
			knob(g, hx + 1, cyy - 5, 4, 10, lerpColor(C_KNOB, 0xFFF2D27A, hover * 0.6f), a);
		}

		@Override
		boolean mouseDown(double mx, int x, int w, int button) {
			if (button != 0) return false;
			int tx = x + w - TRACK_W - 2;
			if (mx < tx - 4) {
				return false;
			}
			drag(mx, x, w);
			return true;
		}

		@Override
		void drag(double mx, int x, int w) {
			int tx = x + w - TRACK_W - 2;
			float f = clamp((float) ((mx - tx - 3) / (TRACK_W - 6)), 0, 1);
			set.accept(snap(min + f * (max - min)));
		}

		void nudge(int dir) {
			set.accept(snap(get.get() + dir * step));
		}

		float snap(float v) {
			float s = Math.round((v - min) / step) * step + min;
			return clamp(s, min, max);
		}
	}

	private final class Cycle<T> extends Row {
		final T[] values;
		final Supplier<T> get;
		final Consumer<T> set;
		final Function<T, String> name;

		Cycle(String label, String desc, T[] values, Supplier<T> get, Consumer<T> set, Function<T, String> name) {
			super(label, desc);
			this.values = values;
			this.get = get;
			this.set = set;
			this.name = name;
		}

		@Override
		void draw(GuiGraphicsExtractor g, int x, int y, int w, int mx, int my, float a) {
			super.draw(g, x, y, w, mx, my, a);
			String v = name.apply(get.get());
			int right = x + w - 2;
			int arrowC = col(lerpColor(C_TEXT_FAINT, C_ACCENT, hover), a);
			g.text(font, ">", right - font.width(">"), y + 5, arrowC, false);
			int vx = right - font.width(">") - 4 - font.width(v);
			g.text(font, v, vx, y + 5, col(C_TEXT, a), true);
			g.text(font, "<", vx - 4 - font.width("<"), y + 5, arrowC, false);
		}

		@Override
		boolean mouseDown(double mx, int x, int w, int button) {
			if (button != 0 && button != 1) return false;
			int i = indexOf(get.get());
			int n = values.length;
			set.accept(values[(i + (button == 0 ? 1 : n - 1)) % n]);
			return true;
		}

		int indexOf(T v) {
			for (int i = 0; i < values.length; i++) if (values[i] == v) return i;
			return 0;
		}
	}

	private final class Button {
		String label;
		final Runnable action;
		int x, y, w, h;
		boolean enabled = true;
		float hover;

		Button(String label, Runnable action) {
			this.label = label;
			this.action = action;
		}

		boolean contains(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}

		void draw(GuiGraphicsExtractor g, int mx, int my, float a) {
			boolean hov = enabled && !closing && contains(mx, my);
			hover += ((hov ? 1 : 0) - hover) * (1 - (float) Math.exp(-dt / 0.05f));
			g.fill(x, y, x + w, y + h, col(C_BLACK, a));
			g.fill(x + 1, y + 1, x + w - 1, y + h - 1, col(lerpColor(0xFF2B2B2B, 0xFF363636, hover), a));
			g.fill(x + 1, y + 1, x + w - 1, y + 2, col(lerpColor(0xFF444444, 0xFF525252, hover), a));
			g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, col(lerpColor(0xFF1A1A1A, C_ACCENT, hover), a));
			int tc = !enabled ? C_TEXT_FAINT : lerpColor(C_TEXT_DIM, C_TEXT, hover);
			g.text(font, label, x + (w - font.width(label)) / 2, y + 3, col(tc, a), enabled);
		}
	}

	private static void knob(GuiGraphicsExtractor g, int x, int y, int w, int h, int c, float a) {
		g.fill(x, y, x + w, y + h, col(c, a));
		g.fill(x, y, x + w, y + 1, col(C_KNOB_HI, a));
		g.fill(x, y, x + 1, y + h, col(C_KNOB_HI, a));
		g.fill(x, y + h - 1, x + w, y + h, col(C_KNOB_LO, a));
		g.fill(x + w - 1, y, x + w, y + h, col(C_KNOB_LO, a));
	}

	private static int col(int argb, float alpha) {
		int a = Math.round(((argb >>> 24) & 0xFF) * Math.max(0, Math.min(1, alpha)));
		return (a << 24) | (argb & 0xFFFFFF);
	}

	private static int lerpColor(int c1, int c2, float t) {
		t = Math.max(0, Math.min(1, t));
		int a = Math.round(((c1 >>> 24) & 0xFF) + (((c2 >>> 24) & 0xFF) - ((c1 >>> 24) & 0xFF)) * t);
		int r = Math.round(((c1 >> 16) & 0xFF) + (((c2 >> 16) & 0xFF) - ((c1 >> 16) & 0xFF)) * t);
		int gg = Math.round(((c1 >> 8) & 0xFF) + (((c2 >> 8) & 0xFF) - ((c1 >> 8) & 0xFF)) * t);
		int b = Math.round((c1 & 0xFF) + ((c2 & 0xFF) - (c1 & 0xFF)) * t);
		return (a << 24) | (r << 16) | (gg << 8) | b;
	}

	private static float clamp(float v, float lo, float hi) {
		return Math.max(lo, Math.min(hi, v));
	}

	private static float easeOutCubic(float t) {
		float u = 1 - clamp(t, 0, 1);
		return 1 - u * u * u;
	}

	private static float easeInCubic(float t) {
		t = clamp(t, 0, 1);
		return t * t * t;
	}
}
