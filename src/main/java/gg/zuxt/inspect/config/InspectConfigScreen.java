package gg.zuxt.inspect.config;

import gg.zuxt.inspect.Inspect;
import gg.zuxt.inspect.InspectController;
import gg.zuxt.inspect.anim.ItemCategory;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import org.jspecify.annotations.NonNull;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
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
	private static final int DEFAULT_ACCENT = 0xFFF48D31;
	private static final int C_TRACK = 0xFF2E2E2E;
	private static final int C_KNOB = 0xFFC4C4C4;
	private static final int C_KNOB_HI = 0xFFF0F0F0;
	private static final int C_KNOB_LO = 0xFF6E6E6E;

	private static final int PANEL_W = 236;
	private static final int HEADER_H = 22;
	private static final int TABS_H = 16;
	private static final int FOOTER_H_FULL = 46;
	private static final int FOOTER_H_SMALL = 22;
	private static final int GEAR = 14;
	private static final int MENU_TAB = 3;
	private static final int ROW_H = 18;
	private static final int SECTION_H = 14;

	private static final Identifier LOGO = Inspect.id("logo.png");
	private static final Identifier LOGO_SHADOW = Inspect.id("logo_shadow.png");
	private static final int LOGO_SIZE = 16;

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
	private final String modVersion = FabricLoader.getInstance().getModContainer(Inspect.MOD_ID)
			.map(m -> "v" + m.getMetadata().getVersion().getFriendlyString()).orElse("");

	private static final int DD_ITEM_H = 13;

	private static final int PK_W = 146;
	private static final int PK_H = 226;
	private static final int PK_SV = 110;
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
	private final Button pkDone = new Button("Done", this::closePicker);
	private Cycle<?> dropdown;
	private boolean dropdownClosing;
	private float dropdownAnim;
	private int ddHover = -1;
	private int ddX, ddY, ddW, ddH;
	private int mainTab;

	private int px, py, ph, cx, cy, cw, ch, footY;

	public InspectConfigScreen(Screen parent) {
		super(Component.literal("Inspect Settings"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		tabs.clear();

		List<Row> general = new ArrayList<>();
		general.add(new Toggle("Enabled", "Master switch for the inspect animation.",
				() -> cfg.enabled, v -> cfg.enabled = v));

		general.add(new Section("Timing"));
		general.add(new Slider("Animation Speed", "Playback rate of every Inspect animation.",
				0.25f, 3.0f, 0.05f, () -> cfg.speed, v -> cfg.speed = v, v -> String.format("%.2fx", v)));
		general.add(new Slider("Duration", "Stretches the middle of the animation so it lasts longer.",
				0.5f, 3.0f, 0.05f, () -> cfg.duration, v -> cfg.duration = v, v -> String.format("%.2fx", v)));
		general.add(new Slider("Ease In", "How long the hand takes to blend from whatever it was doing into the inspect.",
				0.05f, 0.8f, 0.01f, () -> cfg.easeIn, v -> cfg.easeIn = v, v -> String.format("%.2fs", v)));

		general.add(new Section("Rare"));
		general.add(new Toggle("Rare Animations", "Sometimes play a special variant instead of the usual inspect.",
				() -> cfg.rareEnabled, v -> cfg.rareEnabled = v));
		general.add(new Slider("Chance", "Chance that an inspect uses the rare variant.",
				0.0f, 1.0f, 0.01f, () -> cfg.rareChance, v -> cfg.rareChance = v, v -> Math.round(v * 100) + "%"));
		general.add(new Toggle("Sparkle", "A quick burst of pixel sparkles on the item when a rare inspect plays.",
				() -> cfg.rareSparkle, v -> cfg.rareSparkle = v));

		general.add(new Section("Hand"));
		general.add(new Cycle<>("Show Arm", "Renders your arm holding the item in first person.",
				InspectConfig.ArmMode.values(), () -> cfg.armMode, v -> cfg.armMode = v, m -> m.label));
		general.add(new Slider("Distance", "How far in front of the player the item is held while inspecting.",
				0.0f, 0.50f, 0.005f, () -> cfg.distance, v -> cfg.distance = v, v -> String.format("%.3f", v)));

		general.add(new Section("Effects"));
		general.add(new Toggle("Motion Effects", "Swipes, slashes and flecks drawn behind the item when it moves quickly.",
				() -> cfg.effects, v -> cfg.effects = v));
		general.add(new Slider("Effect Scale", "Overall size of the swipes, slashes and flecks.",
				0.5f, 2.0f, 0.05f, () -> cfg.effectsScale, v -> cfg.effectsScale = v, v -> String.format("%.2fx", v)));
		general.add(new Slider("Effect Duration", "How long each part of a swipe stays before fading. Longer values give longer trails.",
				0.10f, 1.00f, 0.01f, () -> cfg.effectsDuration, v -> cfg.effectsDuration = v, v -> String.format("%.2fs", v)));
		general.add(new ColorRow("Effect Color", "Color of the swipes, slashes and flecks.", "Effect Colour",
				() -> cfg.effectsColor, v -> cfg.effectsColor = v, 0xFFFFFFFF));
		tabs.add(general);

		List<Row> behaviour = new ArrayList<>();
		behaviour.add(new Section("Playback"));
		behaviour.add(new Toggle("Repeat Animation", "Loop the animation repeatedly until something cancels it.",
				() -> cfg.repeat, v -> cfg.repeat = v));
		behaviour.add(new Toggle("Re-press Restarts", "Pressing the keybind again restarts the animation.",
				() -> cfg.restartOnPress, v -> cfg.restartOnPress = v));
		behaviour.add(new Toggle("Idle Sway", "Adds a slight sway along with the animation so it never looks static.",
				() -> cfg.idleSway, v -> cfg.idleSway = v));

		behaviour.add(new Section("Interrupts"));
		behaviour.add(new Toggle("Swing Cancel", "Attacking cancels the current animation.",
				() -> cfg.swingCancel, v -> cfg.swingCancel = v));

		behaviour.add(new Section("Misc"));
		behaviour.add(new Toggle("Lower Off Hand", "Lowers the off hand item down while inspecting the main hand.",
				() -> cfg.lowerOffhand, v -> cfg.lowerOffhand = v));
		behaviour.add(new Slider("Ease Out", "How quickly an interrupted inspect smoothly fades out.",
				0.05f, 0.6f, 0.01f, () -> cfg.easeOut, v -> cfg.easeOut = v, v -> String.format("%.2fs", v)));
		tabs.add(behaviour);

		List<Row> items = new ArrayList<>();
		items.add(new Section("Unique Animations"));
		for (ItemCategory c : ItemCategory.values()) {
			if (c == ItemCategory.GLOBAL) continue;
			items.add(new Toggle(c.label, "ON: " + c.label.toLowerCase() + " use their own inspect. OFF: they use the global one.",
					() -> cfg.usesUnique(c), v -> cfg.setUnique(c, v)));
		}
		tabs.add(items);

		List<Row> menu = new ArrayList<>();
		menu.add(new Section("Display"));
		menu.add(new Cycle<>("Menu Position", "Which side of the screen the Inspect menu appears on.",
				InspectConfig.MenuPosition.values(), () -> cfg.menuPosition, v -> cfg.menuPosition = v, m -> m.label));
		menu.add(new ColorRow("Accent Color", "Color used for menu highlights, toggles and sliders.", "Accent Colour",
				() -> cfg.menuAccent, v -> cfg.menuAccent = v, DEFAULT_ACCENT));
		menu.add(new Slider("Panel Opacity", "The opacity of the Inspect menu's background panel.",
				0.4f, 1.0f, 0.01f, () -> cfg.menuOpacity, v -> cfg.menuOpacity = v, v -> Math.round(v * 100) + "%"));
		menu.add(new Slider("Background Dim", "How much the screen is darkened behind the Inspect menu.",
				0.0f, 0.8f, 0.01f, () -> cfg.menuDim, v -> cfg.menuDim = v, v -> Math.round(v * 100) + "%"));

		menu.add(new Section("Animations"));
		menu.add(new Slider("Animation Speed", "Speed of the Inspect menu's transitions/animations.",
				0.5f, 2.0f, 0.05f, () -> cfg.menuAnimSpeed, v -> cfg.menuAnimSpeed = v, v -> String.format("%.2fx", v)));
		menu.add(new Toggle("Disable Animations", "Turn off the Inspect menu's transitions/animations.",
				() -> cfg.menuReduceMotion, v -> cfg.menuReduceMotion = v));

		menu.add(new Section("Misc"));
		menu.add(new Toggle("Menu Sounds", "Play click sound when interacting with the Inspect menu.",
				() -> cfg.menuSounds, v -> cfg.menuSounds = v));
		menu.add(new Toggle("Descriptions", "Show the description strip at the bottom of the Inspect menu.",
				() -> cfg.menuDescriptions, v -> cfg.menuDescriptions = v));
		menu.add(new Toggle("Text Shadow", "Draws the menu's text with Minecraft's drop shadow.",
				() -> cfg.menuTextShadow, v -> cfg.menuTextShadow = v));
		tabs.add(menu);


		buttons[0] = new Button("Preview", () -> {
			if (minecraft.player != null) InspectController.preview();
		});
		buttons[1] = new Button("Reset", () -> {
			if (resetConfirm > 0) {
				if (tab == MENU_TAB) cfg.resetMenuToDefaults();
				else cfg.resetToDefaults();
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
			InspectConfig.save();
		}
	}

	@Override
	public void removed() {
		InspectConfig.save();
	}

	private void layout() {
		ph = Math.min(296, this.height - 16);
		int baseX;
		int dir;

		InspectConfig.MenuPosition pos = this.width < PANEL_W * 2 + 40 ? InspectConfig.MenuPosition.CENTER : cfg.menuPosition;
		switch (pos) {
			case RIGHT -> {
				baseX = this.width - PANEL_W - 14;
				dir = 1;
			}
			case CENTER -> {
				baseX = (this.width - PANEL_W) / 2;
				dir = 0;
			}
			default -> {
				baseX = 14;
				dir = -1;
			}
		}

		float e = easeOutCubic(open) * (1 - easeInCubic(close));
		px = baseX + dir * Math.round((1 - e) * 14);
		py = (this.height - ph) / 2;
		cx = px + 7;
		cw = PANEL_W - 14;
		cy = py + HEADER_H + TABS_H + 4;
		footY = py + ph - footerH();
		ch = footY - cy - 2;
	}

	private int footerH() {
		return cfg.menuDescriptions ? FOOTER_H_FULL : FOOTER_H_SMALL;
	}

	private float alpha() {
		return easeOutCubic(open) * (1 - easeInCubic(close));
	}

	@Override
	public void extractBackground(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		int a = Math.round(alpha() * cfg.menuDim * 255);
		graphics.fill(0, 0, this.width, this.height, a << 24);
	}

	@Override
	public void extractRenderState(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		long now = System.nanoTime();
		dt = lastNanos == 0 ? 0 : Math.min(0.1f, (now - lastNanos) / 1.0E9f);
		lastNanos = now;
		float rawDt = dt;
		dt = cfg.menuReduceMotion ? 1.0f : dt * cfg.menuAnimSpeed;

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
		if (resetConfirm > 0) resetConfirm = Math.max(0, resetConfirm - rawDt);

		layout();
		float a = alpha();
		if (a <= 0.01f) return;

		drawPanel(graphics, a);
		drawHeader(graphics, mouseX, mouseY, a);
		drawTabs(graphics, mouseX, mouseY, a);
		drawContent(graphics, mouseX, mouseY, a);
		drawFooter(graphics, mouseX, mouseY, a);
		drawDropdown(graphics, mouseX, mouseY, a);
		drawPicker(graphics, mouseX, mouseY, a);

		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
	}

	private void drawPanel(GuiGraphicsExtractor graphics, float a) {
		int x1 = px, y1 = py, x2 = px + PANEL_W, y2 = py + ph;
		float o = a * cfg.menuOpacity;
		graphics.fill(x1 + 2, y1 + 2, x2 + 2, y2 + 2, col(0x66000000, o));
		graphics.fill(x1, y1 + 1, x1 + 1, y2 - 1, col(C_BLACK, a));
		graphics.fill(x2 - 1, y1 + 1, x2, y2 - 1, col(C_BLACK, a));
		graphics.fill(x1, y1, x2, y1 + 1, col(C_BLACK, a));
		graphics.fill(x1, y2 - 1, x2, y2, col(C_BLACK, a));

		graphics.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, col(C_FILL, o));
		graphics.fill(x1 + 1, y1 + 1, x2 - 1, y1 + 2, col(C_BEVEL_HI, o));
		graphics.fill(x1 + 1, y1 + 2, x1 + 2, y2 - 1, col(C_BEVEL_HI, o));
		graphics.fill(x1 + 2, y2 - 2, x2 - 1, y2 - 1, col(C_BEVEL_LO, o));
		graphics.fill(x2 - 2, y1 + 2, x2 - 1, y2 - 2, col(C_BEVEL_LO, o));
	}

	private void drawHeader(GuiGraphicsExtractor graphics, int mx, int my, float a) {
		int x1 = px + 2, y1 = py + 2, x2 = px + PANEL_W - 2, y2 = py + HEADER_H;
		graphics.fill(x1, y1, x2, y2, col(C_HEADER, a * cfg.menuOpacity));
		graphics.fill(x1, y2, x2, y2 + 1, col(C_BLACK, a));
		graphics.blit(RenderPipelines.GUI_TEXTURED, cfg.menuTextShadow ? LOGO_SHADOW : LOGO, px + 4, py + 4, 0.0f, 0.0f, LOGO_SIZE, LOGO_SIZE, LOGO_SIZE, LOGO_SIZE, col(0xFFFFFFFF, a));

		int titleX = px + 4 + LOGO_SIZE + 6;
		graphics.text(font, "Inspect", titleX, py + 8, col(C_TEXT, a), cfg.menuTextShadow);
		graphics.text(font, modVersion, titleX + font.width("Inspect") + 4, py + 8, col(C_TEXT_FAINT, a), false);

		String key = Inspect.INSPECT_KEY != null ? Inspect.INSPECT_KEY.getTranslatedKeyMessage().getString() : "?";
		String hint = "Keybind [" + key + "]";
		//graphics.text(font, hint, gearX() - 6 - font.width(hint) - 2, py + 8, col(C_TEXT_FAINT, a), false);

		drawGear(graphics, mx, my, a);
	}

	private int gearX() {
		return px + PANEL_W - 3 - GEAR - 2;
	}

	private int gearY() {
		return py + 5;
	}

	private boolean overGear(double mx, double my) {
		return mx >= gearX() && mx < gearX() + GEAR && my >= gearY() && my < gearY() + GEAR;
	}

	private float gearHover;
	private float gearSpin;

	private void drawGear(GuiGraphicsExtractor g, int mx, int my, float a) {
		boolean on = tab == MENU_TAB;
		boolean hov = !closing && overGear(mx, my);
		gearHover += ((hov ? 1 : 0) - gearHover) * (1 - (float) Math.exp(-dt / 0.05f));
		gearSpin += ((on ? 1 : 0) - gearSpin) * (1 - (float) Math.exp(-dt / 0.06f));

		int x = gearX(), y = gearY();
		g.fill(x, y, x + GEAR, y + GEAR, col(C_BLACK, a));
		g.fill(x + 1, y + 1, x + GEAR - 1, y + GEAR - 1, col(lerpColor(0xFF2B2B2B, 0xFF383838, Math.max(gearHover, gearSpin)), a));
		g.fill(x + 1, y + 1, x + GEAR - 1, y + 2, col(0xFF464646, a));
		g.fill(x + 1, y + GEAR - 2, x + GEAR - 1, y + GEAR - 1, col(lerpColor(0xFF1A1A1A, accent(), Math.max(gearHover, gearSpin)), a));

		int c = col(lerpColor(C_TEXT_DIM, accent(), Math.max(gearSpin, gearHover * 0.6f)), a);
		int ox = x + 3, oy = y + 3;
		g.fill(ox + 2, oy + 1, ox + 6, oy + 7, c);
		g.fill(ox + 1, oy + 2, ox + 7, oy + 6, c);
		g.fill(ox + 3, oy, ox + 5, oy + 8, c);
		g.fill(ox, oy + 3, ox + 8, oy + 5, c);


		g.fill(ox + 1, oy + 1, ox + 2, oy + 2, c);
		g.fill(ox + 6, oy + 1, ox + 7, oy + 2, c);
		g.fill(ox + 1, oy + 6, ox + 2, oy + 7, c);
		g.fill(ox + 6, oy + 6, ox + 7, oy + 7, c);

		g.fill(ox + 3, oy + 3, ox + 5, oy + 5, col(lerpColor(0xFF2B2B2B, 0xFF383838, Math.max(gearHover, gearSpin)), a));
	}

	private void drawTabs(GuiGraphicsExtractor g, int mx, int my, float a) {
		int ty = py + HEADER_H + 1;
		if (tab >= MENU_TAB) {
			boolean hov = !closing && mx >= cx && mx < cx + 40 && my >= ty && my < ty + TABS_H;
			g.text(font, "← Back", cx + 2, ty + 4, col(hov ? C_TEXT : C_TEXT_DIM, a), hov && cfg.menuTextShadow);
			String t = "Menu Settings";
			g.text(font, t, cx + cw - 2 - font.width(t), ty + 4, col(C_TEXT, a), true && cfg.menuTextShadow);
			float targetX = cx + cw - 4 - font.width(t);
			float targetW = font.width(t) + 4;
			moveUnderline(targetX, targetW);
			drawUnderline(g, ty, a);
			return;
		}

		int segW = cw / TAB_NAMES.length;
		for (int i = 0; i < TAB_NAMES.length; i++) {
			int sx = cx + i * segW;
			boolean hover = !closing && mx >= sx && mx < sx + segW && my >= ty && my < ty + TABS_H;
			int c = i == tab ? C_TEXT : hover ? 0xFFC8C8C8 : C_TEXT_DIM;
			int tw = font.width(TAB_NAMES[i]);
			g.text(font, TAB_NAMES[i], sx + (segW - tw) / 2, ty + 4, col(c, a), i == tab && cfg.menuTextShadow);
		}

		int tw = font.width(TAB_NAMES[tab]);
		moveUnderline(cx + tab * segW + (segW - tw) / 2.0f - 2, tw + 4);
		drawUnderline(g, ty, a);
	}

	private void moveUnderline(float targetX, float targetW) {
		if (underlineX < 0) {
			underlineX = targetX;
			underlineW = targetW;
		}

		float k = 1 - (float) Math.exp(-dt / 0.045f);
		underlineX += (targetX - underlineX) * k;
		underlineW += (targetW - underlineW) * k;
	}

	private void drawUnderline(GuiGraphicsExtractor g, int ty, float a) {
		int ux = Math.round(underlineX);
		g.fill(cx, ty + TABS_H, cx + cw, ty + TABS_H + 1, col(0xFF2C2C2C, a));
		g.fill(ux, ty + TABS_H - 1, ux + Math.round(underlineW), ty + TABS_H + 1, col(accent(), a));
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
		if (cfg.menuReduceMotion) slideX = 0;

		for (Row r : tabs.get(tab)) if (r instanceof Cycle<?> c) c.drawn = false;
		boolean mouseIn = dropdown == null && !closing && mx >= cx && mx < cx + cw && my >= cy && my < cy + ch;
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

		if (maxScroll > 0) {
			int barH = Math.max(12, Math.round(ch * (ch / (float) total)));
			int barY = cy + Math.round((ch - barH) * (scroll / maxScroll));
			g.fill(px + PANEL_W - 5, cy, px + PANEL_W - 3, cy + ch, col(0xFF141414, a));
			g.fill(px + PANEL_W - 5, barY, px + PANEL_W - 3, barY + barH, col(0xFF555555, a));
		}
	}

	private void openDropdown(Cycle<?> c) {
		dropdown = c;
		dropdownClosing = false;
		dropdownAnim = 0;
		ddHover = c.selectedIndex();
		layoutDropdown();
	}

	private void closeDropdown() {
		if (dropdown != null) dropdownClosing = true;
	}

	private void layoutDropdown() {
		Cycle<?> c = dropdown;
		int widest = 0;
		for (int i = 0; i < c.count(); i++) widest = Math.max(widest, font.width(c.nameAt(i)));
		ddW = widest + 22;
		ddH = c.count() * DD_ITEM_H + 2;
		ddX = c.valueRight + 2 - ddW;
		ddY = c.rowY + ROW_H - 1;
		if (ddY + ddH > py + ph - 4) ddY = c.rowY + 1 - ddH;
	}

	private boolean overDropdown(double mx, double my) {
		return dropdown != null && !dropdownClosing && mx >= ddX && mx < ddX + ddW && my >= ddY && my < ddY + ddH;
	}

	private int dropdownIndexAt(double mx, double my) {
		if (!overDropdown(mx, my)) return -1;
		int i = (int) ((my - ddY - 1) / DD_ITEM_H);
		return i >= 0 && i < dropdown.count() ? i : -1;
	}

	private void drawDropdown(GuiGraphicsExtractor g, int mx, int my, float a) {
		if (dropdown == null) return;
		if (!dropdown.drawn || dropdown.rowY + ROW_H <= cy || dropdown.rowY >= cy + ch) closeDropdown();
		dropdownAnim = dropdownClosing ? Math.max(0, dropdownAnim - dt / 0.10f) : Math.min(1, dropdownAnim + dt / 0.14f);
		if (dropdownClosing && dropdownAnim <= 0) {
			dropdown = null;
			return;
		}
		layoutDropdown();
		float e = easeOutCubic(dropdownAnim);
		float o = a * e;
		boolean up = ddY < dropdown.rowY;
		int visible = Math.max(1, Math.round(ddH * e));
		int slide = Math.round((1 - e) * 4) * (up ? 1 : -1);
		int top = up ? ddY + ddH - visible : ddY;

		int hoverIdx = dropdownIndexAt(mx, my);
		if (hoverIdx >= 0) ddHover = hoverIdx;

		g.enableScissor(ddX - 1, top - 1, ddX + ddW + 3, top + visible + 3);
		int y0 = ddY + slide;
		g.fill(ddX + 2, y0 + 2, ddX + ddW + 2, y0 + ddH + 2, col(0x66000000, o));
		g.fill(ddX, y0, ddX + ddW, y0 + ddH, col(C_BLACK, o));
		g.fill(ddX + 1, y0 + 1, ddX + ddW - 1, y0 + ddH - 1, col(0xFF222222, o * cfg.menuOpacity));
		g.fill(ddX + 1, y0 + 1, ddX + ddW - 1, y0 + 2, col(C_BEVEL_HI, o));
		int sel = dropdown.selectedIndex();
		for (int i = 0; i < dropdown.count(); i++) {
			int iy = y0 + 1 + i * DD_ITEM_H;
			if (i == ddHover) {
				g.fill(ddX + 1, iy, ddX + ddW - 1, iy + DD_ITEM_H, col(0x1CFFFFFF, o));
				g.fill(ddX + 1, iy, ddX + 2, iy + DD_ITEM_H, col(accent(), o));
			}
			if (i == sel) g.fill(ddX + 6, iy + 5, ddX + 9, iy + 8, col(accent(), o));
			int tc = i == sel ? accent() : i == ddHover ? C_TEXT : C_TEXT_DIM;
			g.text(font, dropdown.nameAt(i), ddX + 13, iy + 3, col(tc, o), (i == sel || i == ddHover) && cfg.menuTextShadow);
		}
		g.disableScissor();
	}

	private int picked() {
		return pickerRow == null ? accent() : pickerRow.get.getAsInt() | 0xFF000000;
	}

	private void openPicker(ColorRow row) {
		dropdown = null;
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

	private void closePicker() {
		if (pickerOpen) pickerClosing = true;
		hexFocused = false;
		pkDrag = 0;
	}

	private boolean pickerActive() {
		return pickerOpen && !pickerClosing;
	}

	private void layoutPicker() {
		boolean leftSide = cfg.menuPosition == InspectConfig.MenuPosition.RIGHT && this.width >= PANEL_W * 2 + 40;
		pkX = leftSide ? px - PK_W - 6 : px + PANEL_W + 6;
		pkX = Math.max(4, Math.min(this.width - PK_W - 4, pkX));
		pkY = Math.max(4, Math.min(this.height - PK_H - 4, py + 18));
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

	private boolean overPicker(double mx, double my) {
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

	private boolean pickerClick(double mx, double my, int button) {
		if (button != 0) return true;
		if (overPickerClose(mx, my)) {
			click();
			closePicker();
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
				click();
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

	private void drawPicker(GuiGraphicsExtractor g, int mx, int my, float a) {
		if (!pickerOpen) return;
		pickerAnim = pickerClosing ? Math.max(0, pickerAnim - dt / 0.12f) : Math.min(1, pickerAnim + dt / 0.16f);
		if (pickerClosing && pickerAnim <= 0) {
			pickerOpen = false;
			return;
		}
		layoutPicker();
		float e = easeOutCubic(pickerAnim);
		float o = a * e;
		boolean leftSide = pkX < px;
		int slide = cfg.menuReduceMotion ? 0 : Math.round((1 - e) * 8) * (leftSide ? 1 : -1);
		int x0 = pkX;
		pkX += slide;
		caret += dt;

		int x1 = pkX, y1 = pkY, x2 = pkX + PK_W, y2 = pkY + PK_H;
		float fo = o * cfg.menuOpacity;
		g.fill(x1 + 2, y1 + 2, x2 + 2, y2 + 2, col(0x66000000, fo));
		g.fill(x1, y1, x2, y2, col(C_BLACK, o));
		g.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, col(C_FILL, fo));
		g.fill(x1 + 1, y1 + 1, x2 - 1, y1 + 2, col(C_BEVEL_HI, fo));
		g.fill(x1 + 1, y1 + 2, x1 + 2, y2 - 1, col(C_BEVEL_HI, fo));
		g.fill(x1 + 2, y2 - 2, x2 - 1, y2 - 1, col(C_BEVEL_LO, fo));
		g.fill(x2 - 2, y1 + 2, x2 - 1, y2 - 2, col(C_BEVEL_LO, fo));
		g.fill(x1 + 2, y1 + 2, x2 - 2, y1 + 17, col(C_HEADER, fo));
		g.fill(x1 + 2, y1 + 17, x2 - 2, y1 + 18, col(C_BLACK, o));
		g.text(font, pickerRow != null ? pickerRow.title : "Colour", x1 + 7, y1 + 6, col(C_TEXT, o), true && cfg.menuTextShadow);

		int bx = x2 - 4 - 12, by = y1 + 3;
		boolean closeHov = overPickerClose(mx, my);
		g.fill(bx, by, bx + 12, by + 12, col(C_BLACK, o));
		g.fill(bx + 1, by + 1, bx + 11, by + 11, col(closeHov ? 0xFF383838 : 0xFF2B2B2B, fo));
		int xc = col(closeHov ? accent() : C_TEXT_DIM, o);
		for (int i = 0; i < 6; i++) {
			g.fill(bx + 3 + i, by + 3 + i, bx + 4 + i, by + 4 + i, xc);
			g.fill(bx + 8 - i, by + 3 + i, bx + 9 - i, by + 4 + i, xc);
		}

		int sx = svX(), sy = svY();
		g.fill(sx - 1, sy - 1, sx + PK_SV + 1, sy + PK_SV + 1, col(C_BLACK, o));
		for (int i = 0; i < PK_SV; i++) {
			int top = hsvToRgb(pkH, i / (float) (PK_SV - 1), 1);
			g.fillGradient(sx + i, sy, sx + i + 1, sy + PK_SV, col(top, o), col(0xFF000000, o));
		}
		int mxp = sx + Math.round(pkS * (PK_SV - 1)), myp = sy + Math.round((1 - pkV) * (PK_SV - 1));
		ring(g, mxp - 3, myp - 3, 7, col(C_BLACK, o));
		ring(g, mxp - 2, myp - 2, 5, col(0xFFFFFFFF, o));

		int hx = hueX();
		g.fill(hx - 1, sy - 1, hx + 13, sy + PK_SV + 1, col(C_BLACK, o));
		for (int k = 0; k < 6; k++) {
			int ya = sy + Math.round(k * PK_SV / 6f), yb = sy + Math.round((k + 1) * PK_SV / 6f);
			g.fillGradient(hx, ya, hx + 12, yb, col(hsvToRgb(k * 60f, 1, 1), o), col(hsvToRgb((k + 1) * 60f % 360f, 1, 1), o));
		}
		int hy = sy + Math.round(pkH / 360f * (PK_SV - 1));
		g.fill(hx - 2, hy - 1, hx + 14, hy + 2, col(C_BLACK, o));
		g.fill(hx - 1, hy, hx + 13, hy + 1, col(0xFFFFFFFF, o));

		int c = picked();
		String[] names = {"R", "G", "B"};
		for (int i = 0; i < 3; i++) {
			int shift = 16 - i * 8;
			int val = (c >> shift) & 0xFF;
			int yy = barY(i);
			g.text(font, names[i], x1 + 8, yy - 1, col(C_TEXT_DIM, o), false);
			int bxx = barX(), bw = barW();
			g.fill(bxx - 1, yy - 1, bxx + bw + 1, yy + 7, col(C_BLACK, o));
			for (int j = 0; j < bw; j++) {
				int v = Math.round(j / (float) (bw - 1) * 255);
				int cc = 0xFF000000 | (c & ~(0xFF << shift)) | (v << shift);
				g.fill(bxx + j, yy, bxx + j + 1, yy + 6, col(cc, o));
			}
			int kx = bxx + Math.round(val / 255f * (bw - 1));
			g.fill(kx - 2, yy - 2, kx + 3, yy + 8, col(C_BLACK, o));
			g.fill(kx - 1, yy - 1, kx + 2, yy + 7, col(0xFFF0F0F0, o));
			String num = String.valueOf(val);
			g.text(font, num, x2 - 8 - font.width(num), yy - 1, col(C_TEXT, o), false);
		}

		int ex = hexX(), ey = hexY();
		g.text(font, "#", x1 + 8, ey + 3, col(C_TEXT_DIM, o), false);
		g.fill(ex, ey, ex + 56, ey + 13, col(hexFocused ? accent() : C_BLACK, o));
		g.fill(ex + 1, ey + 1, ex + 55, ey + 12, col(0xFF141414, fo));
		String shown = hexText.toUpperCase();
		if (hexFocused && hexSelected && !shown.isEmpty()) {
			g.fill(ex + 3, ey + 2, ex + 5 + font.width(shown), ey + 11, col(accentDark(), o));
		}
		g.text(font, shown, ex + 4, ey + 3, col(C_TEXT, o), false);
		if (hexFocused && !hexSelected && (caret % 1.0f) < 0.55f) {
			int cxp = ex + 4 + font.width(shown);
			g.fill(cxp, ey + 2, cxp + 1, ey + 11, col(C_TEXT, o));
		}

		int pvx = ex + 62, pvw = x2 - 8 - pvx;
		g.fill(pvx - 1, ey - 1, pvx + pvw + 1, ey + 14, col(C_BLACK, o));
		g.fill(pvx, ey, pvx + pvw / 2, ey + 13, col(pickerOriginal, o));
		g.fill(pvx + pvw / 2, ey, pvx + pvw, ey + 13, col(c, o));

		int bw2 = (PK_W - 16 - 4) / 2, byy = y2 - 6 - 16;
		pkReset.x = x1 + 8;
		pkReset.y = byy;
		pkReset.w = bw2;
		pkReset.h = 16;
		pkDone.x = x1 + 8 + bw2 + 4;
		pkDone.y = byy;
		pkDone.w = bw2;
		pkDone.h = 16;
		pkReset.draw(g, mx, my, o);
		pkDone.draw(g, mx, my, o);

		pkX = x0;
	}

	private static void ring(GuiGraphicsExtractor g, int x, int y, int size, int c) {
		g.fill(x, y, x + size, y + 1, c);
		g.fill(x, y + size - 1, x + size, y + size, c);
		g.fill(x, y + 1, x + 1, y + size - 1, c);
		g.fill(x + size - 1, y + 1, x + size, y + size - 1, c);
	}

	private static String hex(int argb) {
		return String.format("%06X", argb & 0xFFFFFF);
	}

	private static float[] rgbToHsv(int c) {
		float r = ((c >> 16) & 0xFF) / 255f, g = ((c >> 8) & 0xFF) / 255f, b = (c & 0xFF) / 255f;
		float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), d = max - min;
		float h = 0;
		if (d > 1.0E-5f) {
			if (max == r) h = ((g - b) / d) % 6;
			else if (max == g) h = (b - r) / d + 2;
			else h = (r - g) / d + 4;
			h *= 60;
			if (h < 0) h += 360;
		}
		return new float[]{h, max <= 0 ? 0 : d / max, max};
	}

	private static int hsvToRgb(float h, float s, float v) {
		h = ((h % 360f) + 360f) % 360f;
		float c = v * s, x = c * (1 - Math.abs((h / 60f) % 2 - 1)), m = v - c;
		float r, g, b;
		if (h < 60) { r = c; g = x; b = 0; }
		else if (h < 120) { r = x; g = c; b = 0; }
		else if (h < 180) { r = 0; g = c; b = x; }
		else if (h < 240) { r = 0; g = x; b = c; }
		else if (h < 300) { r = x; g = 0; b = c; }
		else { r = c; g = 0; b = x; }
		return 0xFF000000 | (Math.round((r + m) * 255) << 16) | (Math.round((g + m) * 255) << 8) | Math.round((b + m) * 255);
	}

	private void drawFooter(GuiGraphicsExtractor g, int mx, int my, float a) {
		g.fill(px + 2, footY, px + PANEL_W - 2, footY + 1, col(C_BLACK, a));
		g.fill(px + 2, footY + 1, px + PANEL_W - 2, py + ph - 2, col(0xFF181818, a * cfg.menuOpacity));

		if (cfg.menuDescriptions) drawDescription(g, a);
		drawButtons(g, mx, my, a);
	}

	private void drawDescription(GuiGraphicsExtractor g, float a) {
		String desc = hoveredRow != null ? hoveredRow.desc : "Hover a setting for details.";
		if (!desc.equals(descShown)) {
			descShown = desc;
			descAnim = 0;
		}
		int dc = hoveredRow != null ? C_TEXT_DIM : C_TEXT_FAINT;
		g.textWithWordWrap(font, Component.literal(descShown), cx, footY + 5, cw, col(dc, a * (0.25f + 0.75f * easeOutCubic(descAnim))), false);
	}

	private void drawButtons(GuiGraphicsExtractor g, int mx, int my, float a) {
		int by = py + ph - 20;
		int gap = 4;
		int bw = (cw - gap * 2) / 3;
		for (int i = 0; i < 3; i++) {
			Button b = buttons[i];
			b.x = cx + i * (bw + gap);
			b.y = by;
			b.w = bw;
			b.h = 16;
		}
		buttons[0].enabled = minecraft.player != null && cfg.enabled;
		buttons[0].label = "Preview";
		buttons[1].label = resetConfirm > 0 ? "Confirm?" : "Reset";
		for (Button b : buttons) b.draw(g, mx, my, a);
	}

	@Override
	public boolean mouseClicked(@NonNull MouseButtonEvent event, boolean doubleClick) {
		if (closing) return true;
		double mx = event.x(), my = event.y();
		int button = event.button();

		if (pickerActive()) {
			if (overPicker(mx, my)) return pickerClick(mx, my, button);
			boolean onRow = hoveredRow instanceof ColorRow;
			closePicker();
			if (onRow) return true;
		}

		if (dropdown != null && !dropdownClosing) {
			int idx = dropdownIndexAt(mx, my);
			if (idx >= 0 && button == 0) {
				dropdown.select(idx);
				click();
			}
			if (overDropdown(mx, my) && idx < 0) return true;
			closeDropdown();
			return true;
		}

		if (button == 0 && overGear(mx, my)) {
			switchTab(tab == MENU_TAB ? mainTab : MENU_TAB);
			click();
			return true;
		}

		int ty = py + HEADER_H + 1;
		int segW = cw / TAB_NAMES.length;
		if (tab >= MENU_TAB) {
			if (button == 0 && my >= ty && my < ty + TABS_H && mx >= cx && mx < cx + 40) {
				switchTab(mainTab);
				click();
				return true;
			}
		} else if (button == 0 && my >= ty && my < ty + TABS_H && mx >= cx && mx < cx + cw) {
			int i = (int) ((mx - cx) / segW);
			if (i >= 0 && i < TAB_NAMES.length && i != tab) {
				switchTab(i);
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
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(@NonNull MouseButtonEvent event, double dx, double dy) {
		if (pkDrag > 0 && pickerActive()) {
			pickerDrag(event.x(), event.y());
			return true;
		}
		if (dragging != null) {
			dragging.drag(event.x(), cx, cw);
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(@NonNull MouseButtonEvent event) {
		if (pkDrag > 0) {
			pkDrag = 0;
			return true;
		}
		if (dragging != null) {
			dragging = null;
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double h, double v) {
		closeDropdown();
		scrollTarget -= (float) v * ROW_H * 1.5f;
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (pickerActive()) {
			int k = e.key();
			if (hexFocused) {
				if (e.isSelectAll()) {
					hexSelected = !hexText.isEmpty();
					return true;
				}
				if (e.isCopy() || e.isCut()) {
					if (!hexText.isEmpty()) minecraft.keyboardHandler.setClipboard("#" + hexText.toUpperCase());
					if (e.isCut()) {
						hexText = "";
						hexSelected = false;
					}
					return true;
				}
				if (e.isPaste()) {
					String digits = minecraft.keyboardHandler.getClipboard().replaceAll("(?i)^\\s*(#|0x)", "").replaceAll("[^0-9a-fA-F]", "").toUpperCase();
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
				if (k == GLFW.GLFW_KEY_BACKSPACE) {
					if (hexSelected || e.hasControlDownWithQuirk()) hexText = "";
					else if (!hexText.isEmpty()) hexText = hexText.substring(0, hexText.length() - 1);
					hexSelected = false;
					caret = 0;
					return true;
				}
				if (k == GLFW.GLFW_KEY_LEFT || k == GLFW.GLFW_KEY_RIGHT || k == GLFW.GLFW_KEY_HOME || k == GLFW.GLFW_KEY_END) {
					hexSelected = false;
					return true;
				}
				if (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER || k == GLFW.GLFW_KEY_ESCAPE) {
					hexFocused = false;
					commitHex();
					return true;
				}
				return true;
			}
			if (k == GLFW.GLFW_KEY_ESCAPE) {
				closePicker();
				return true;
			}
		}
		if (dropdown != null && !dropdownClosing) {
			int k = e.key();
			if (k == GLFW.GLFW_KEY_ESCAPE) {
				closeDropdown();
				return true;
			}
			if (k == GLFW.GLFW_KEY_DOWN || k == GLFW.GLFW_KEY_UP) {
				int n = dropdown.count();
				ddHover = ((ddHover < 0 ? dropdown.selectedIndex() : ddHover) + (k == GLFW.GLFW_KEY_DOWN ? 1 : n - 1)) % n;
				return true;
			}
			if (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER || k == GLFW.GLFW_KEY_SPACE) {
				dropdown.select(ddHover);
				click();
				closeDropdown();
				return true;
			}
		}
		if (hoveredRow instanceof Slider s && (e.key() == GLFW.GLFW_KEY_LEFT || e.key() == GLFW.GLFW_KEY_RIGHT)) {
			s.nudge(e.key() == GLFW.GLFW_KEY_RIGHT ? 1 : -1);
			return true;
		}
		if (e.key() == GLFW.GLFW_KEY_TAB && tab < MENU_TAB) {
			switchTab((tab + 1) % TAB_NAMES.length);
			return true;
		}
		return super.keyPressed(e);
	}

	@Override
	public boolean charTyped(CharacterEvent e) {
		if (pickerActive() && hexFocused) {
			String ch = e.codepointAsString();
			if (ch.length() == 1 && "0123456789abcdefABCDEF".contains(ch) && (hexSelected || hexText.length() < 6)) {
				if (hexSelected) hexText = "";
				hexSelected = false;
				hexText += ch.toUpperCase();
				caret = 0;
				if (hexText.length() == 6) {
					try {
						setPickerColor(0xFF000000 | Integer.parseInt(hexText, 16));
					} catch (NumberFormatException ignored) {}
				}
			}
			return true;
		}
		return super.charTyped(e);
	}

	private void switchTab(int to) {
		if (to == tab) return;
		closePicker();
		dropdown = null;
		if (to < MENU_TAB) mainTab = to;
		prevTab = tab;
		tab = to;
		tabSwitch = 0;
		resetConfirm = 0;
		scroll = scrollTarget = 0;
	}

	private void click() {
		if (!cfg.menuSounds) return;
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
				g.fill(x - 3, y, x - 2, y + ROW_H, col(accent(), a * hover));
			}
			g.text(font, label, x + 2, y + 5, col(C_TEXT, a), true && cfg.menuTextShadow);
		}

		boolean mouseDown(double mx, int x, int w, int button) {
			return false;
		}

		void drag(double mx, int x, int w) {}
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
			g.fill(tx + 1, ty + 1, tx + 21, ty + 9, col(lerpColor(C_TRACK, accentDark(), k), a));
			int kx = tx + 1 + Math.round(k * 12);
			knob(g, kx, ty + 1, 8, 8, lerpColor(C_KNOB, accent(), k * hover * 0.6f), a);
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
			g.text(font, v, tx - 6 - font.width(v), y + 5, col(hover > 0.5f ? C_TEXT : C_TEXT_DIM, a), true && cfg.menuTextShadow);

			g.fill(tx, cyy - 2, tx + TRACK_W, cyy + 2, col(C_BLACK, a));
			g.fill(tx + 1, cyy - 1, tx + TRACK_W - 1, cyy + 1, col(C_TRACK, a));

			int hx = tx + Math.round(shown * (TRACK_W - 6));
			g.fill(tx + 1, cyy - 1, hx + 1, cyy + 1, col(accentDark(), a));
			g.fill(hx, cyy - 6, hx + 6, cyy + 6, col(C_BLACK, a));
			knob(g, hx + 1, cyy - 5, 4, 10, lerpColor(C_KNOB, accent(), hover * 0.6f), a);
		}

		@Override
		boolean mouseDown(double mx, int x, int w, int button) {
			if (button != 0) return false;
			int tx = x + w - TRACK_W - 2;
			if (mx < tx - 4) return false;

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
		int rowY, valueRight;
		boolean drawn;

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
			rowY = y;
			valueRight = x + w - 2;
			drawn = true;
			boolean open = dropdown == this && !dropdownClosing;
			String v = name.apply(get.get());
			int chevronX = valueRight - 7;
			int textX = chevronX - 5 - font.width(v);
			int boxL = textX - 5, boxR = valueRight + 1, boxT = y + 2, boxB = y + 16;
			float lit = open ? 1 : hover;
			g.fill(boxL, boxT, boxR, boxB, col(lerpColor(0xFF4A4A4A, accent(), lit), a));
			g.fill(boxL + 1, boxT + 1, boxR - 1, boxB - 1, col(lerpColor(0xFF161616, 0xFF202020, lit), a));
			g.fill(boxL + 1, boxB - 2, boxR - 1, boxB - 1, col(0xFF0C0C0C, a));
			int c = col(lerpColor(C_TEXT_FAINT, accent(), lit), a);
			chevron(g, chevronX, y + 8, open, c);
			g.text(font, v, textX, y + 5, col(C_TEXT, a), true && cfg.menuTextShadow);
		}

		@Override
		boolean mouseDown(double mx, int x, int w, int button) {
			if (button == 1) {
				int n = values.length;
				set.accept(values[(selectedIndex() + n - 1) % n]);
				return true;
			}
			if (button != 0) return false;
			if (dropdown == this && !dropdownClosing) closeDropdown();
			else openDropdown(this);
			return true;
		}

		int count() {
			return values.length;
		}

		String nameAt(int i) {
			return name.apply(values[i]);
		}

		int selectedIndex() {
			T v = get.get();
			for (int i = 0; i < values.length; i++) if (values[i] == v) return i;
			return 0;
		}

		void select(int i) {
			if (i >= 0 && i < values.length) set.accept(values[i]);
		}
	}

	private final class ColorRow extends Row {
		final String title;
		final IntSupplier get;
		final IntConsumer set;
		final int def;

		ColorRow(String label, String desc, String title, IntSupplier get, IntConsumer set, int def) {
			super(label, desc);
			this.title = title;
			this.get = get;
			this.set = set;
			this.def = def;
		}

		int value() {
			return get.getAsInt() | 0xFF000000;
		}

		int swatchX(int x, int w) {
			return x + w - 2 - 38;
		}

		@Override
		void draw(GuiGraphicsExtractor g, int x, int y, int w, int mx, int my, float a) {
			super.draw(g, x, y, w, mx, my, a);
			int sx = swatchX(x, w), sy = y + 4;
			boolean open = pickerActive() && pickerRow == this;
			g.fill(sx, sy, sx + 38, sy + 10, col(open ? 0xFFFFFFFF : lerpColor(C_BLACK, 0xFF8A8A8A, hover), a));
			g.fill(sx + 1, sy + 1, sx + 37, sy + 9, col(value(), a));
			g.fill(sx + 1, sy + 1, sx + 37, sy + 2, col(0x40FFFFFF, a));
			g.fill(sx + 1, sy + 8, sx + 37, sy + 9, col(0x30000000, a));
			String h = "#" + hex(value());
			g.text(font, h, sx - 5 - font.width(h), y + 5, col(hover > 0.5f ? C_TEXT : C_TEXT_DIM, a), false);
		}

		@Override
		boolean mouseDown(double mx, int x, int w, int button) {
			if (button != 0) return false;
			if (pickerActive() && pickerRow == this) closePicker();
			else openPicker(this);
			return true;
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
			g.fill(x + 1, y + 1, x + w - 1, y + h - 1, col(lerpColor(0xFF2B2B2B, 0xFF363636, hover), a * cfg.menuOpacity));
			g.fill(x + 1, y + 1, x + w - 1, y + 2, col(lerpColor(0xFF444444, 0xFF525252, hover), a));
			g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, col(lerpColor(0xFF1A1A1A, accent(), hover), a));
			int tc = !enabled ? C_TEXT_FAINT : lerpColor(C_TEXT_DIM, C_TEXT, hover);
			g.text(font, label, x + (w - font.width(label)) / 2, y + 4, col(tc, a), enabled && cfg.menuTextShadow);
		}
	}


	private int accent() {
		return cfg.menuAccent | 0xFF000000;
	}

	private int accentDark() {
		int c = accent();
		int r = ((c >> 16) & 0xFF) * 85 / 100, gg = ((c >> 8) & 0xFF) * 85 / 100, b = (c & 0xFF) * 85 / 100;
		return 0xFF000000 | (r << 16) | (gg << 8) | b;
	}


	private static void chevron(GuiGraphicsExtractor g, int x, int y, boolean up, int c) {
		for (int row = 0; row < 3; row++) {
			int ry = up ? y + 2 - row : y + row;
			g.fill(x + row, ry - 1, x + 5 - row, ry, c);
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
