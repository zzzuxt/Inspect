package gg.zuxt.inspect.config;

import gg.zuxt.inspect.Inspect;
import gg.zuxt.inspect.InspectController;
import gg.zuxt.inspect.anim.ItemCategory;
import gg.zuxt.inspect.compat.Compat;
import gg.zuxt.inspect.config.core.Widgets;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NonNull;
import gg.zuxt.inspect.compat.Keys;

import java.util.ArrayList;
import java.util.List;

import static gg.zuxt.inspect.config.core.Animation.*;
import static gg.zuxt.inspect.config.core.Widgets.*;

/**
 * The settings screen. Abstract because the methods Minecraft calls to draw a screen changed signature
 * in 26.4: each version's {@code VersionMenu} overrides them and calls {@link #drawBackground} and
 * {@link #drawMenu}. Create one with {@code Compat.get().createMenu(parent)}.
 */
public abstract class InspectMenu extends Screen implements Widgets.Host {

	private static final int PANEL_W = 236;
	private static final int HEADER_H = 22;
	private static final int TABS_H = 16;
	private static final int FOOTER_H_FULL = 46;
	private static final int FOOTER_H_SMALL = 22;
	private static final int MENU_TAB = 3;

	private static final Identifier LOGO = Inspect.id("logo.png");
	private static final Identifier LOGO_SHADOW = Inspect.id("logo_shadow.png");
	private static final int LOGO_SIZE = 16;

	private static final String[] TAB_NAMES = {"General", "Behaviour", "Items"};

	private final Screen parent;
	private final InspectConfig cfg = InspectConfig.get();
	private final List<List<Row>> tabs = new ArrayList<>();
	private final GearButton gear = new GearButton();
	private final Dropdown dropdown = new Dropdown();
	private final ColorPicker picker = new ColorPicker();
	private final Button[] buttons = new Button[3];

	private int tab;
	private int prevTab;
	private float tabSwitch = 1.0f;
	private float underlineX = -1, underlineW;
	private final float[] tabHover = new float[TAB_NAMES.length + 1];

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

	private int mainTab;

	private int px, py, ph, cx, cy, cw, ch, footY;

	protected InspectMenu(Screen parent) {
		super(Component.literal("Inspect Settings"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		tabs.clear();

		List<Row> general = new ArrayList<>();
		general.add(new Toggle("Enable Inspect", "Master switch for the inspect animation.",
				() -> cfg.enabled, v -> cfg.enabled = v));

		general.add(new Section("Timing"));
		general.add(new Slider("Animation Speed", "Playback rate of every Inspect animation.",
				0.25f, 3.0f, 0.05f, () -> cfg.speed, v -> cfg.speed = v, v -> String.format("%.2fx", v)));
		general.add(new Slider("Duration", "Stretches the middle of the animation so it lasts longer.",
				0.5f, 3.0f, 0.05f, () -> cfg.duration, v -> cfg.duration = v, v -> String.format("%.2fx", v)));
		general.add(new Slider("Ease In", "How long the hand takes to blend from whatever it was doing into the inspect.",
				0.05f, 0.8f, 0.01f, () -> cfg.easeIn, v -> cfg.easeIn = v, v -> String.format("%.2fs", v)));
		general.add(new Slider("Ease Out", "How quickly an interrupted inspect smoothly fades out.",
				0.05f, 0.6f, 0.01f, () -> cfg.easeOut, v -> cfg.easeOut = v, v -> String.format("%.2fs", v)));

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
		general.add(new Toggle("Visual Effects", "Swipes/slashes drawn behind the item when it moves quickly.",
				() -> cfg.effects, v -> cfg.effects = v));
		general.add(new Slider("Scale", "Overall size of the swipes, slashes and flecks.",
				0.5f, 2.0f, 0.05f, () -> cfg.effectsScale, v -> cfg.effectsScale = v, v -> String.format("%.2fx", v)));
		general.add(new Slider("Duration", "How long each part of a swipe stays before fading. Longer values give longer trails.",
				0.10f, 1.00f, 0.01f, () -> cfg.effectsDuration, v -> cfg.effectsDuration = v, v -> String.format("%.2fs", v)));
		general.add(new ColorRow("Color", "Color of the swipes, slashes and flecks.", "Effect Colour",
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
		tabs.add(behaviour);

		List<Row> items = new ArrayList<>();
		items.add(new Section("Unique Animations"));
		for (ItemCategory category : ItemCategory.values()) {
			if (category == ItemCategory.GLOBAL) continue;
			items.add(new Toggle(category.label, "ON: " + category.label.toLowerCase() + " use their own inspect. OFF: they use the global one.",
					() -> cfg.usesUnique(category), v -> cfg.setUnique(category, v)));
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

		float ease = easeOutCubic(open) * (1 - easeInCubic(close));
		px = baseX + dir * Math.round((1 - ease) * 14);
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

	protected void drawBackground(GuiGraphicsExtractor graphics) {
		int alpha = Math.round(alpha() * cfg.menuDim * 255);
		graphics.fill(0, 0, this.width, this.height, alpha << 24);
	}

	/** Draws the menu. Returns false when the screen closed and Screen's own drawing should be skipped. */
	protected boolean drawMenu(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		long now = System.nanoTime();
		dt = lastNanos == 0 ? 0 : Math.min(0.1f, (now - lastNanos) / 1.0E9f);
		lastNanos = now;
		float rawDt = dt;
		dt = cfg.menuReduceMotion ? 1.0f : dt * cfg.menuAnimSpeed;

		open = advance(open, dt, 0.22f);
		if (closing) {
			close = advance(close, dt, 0.14f);
			if (close >= 1) {
				this.minecraft.gui.setScreen(parent);
				return false;
			}
		}

		tabSwitch = advance(tabSwitch, dt, 0.18f);
		descAnim = advance(descAnim, dt, 0.15f);
		if (resetConfirm > 0) resetConfirm = Math.max(0, resetConfirm - rawDt);

		layout();
		float alpha = alpha();
		if (alpha <= 0.01f) return false;

		drawPanel(graphics, alpha);
		drawHeader(graphics, mouseX, mouseY, alpha);
		drawTabs(graphics, mouseX, mouseY, alpha);
		drawContent(graphics, mouseX, mouseY, alpha);
		drawFooter(graphics, mouseX, mouseY, alpha);
		dropdown.draw(this, graphics, cy, cy + ch, py + ph - 4, mouseX, mouseY, alpha);
		drawPicker(graphics, mouseX, mouseY, alpha);
		return true;
	}

	private void drawPanel(GuiGraphicsExtractor graphics, float alpha) {
		int x1 = px, y1 = py, x2 = px + PANEL_W, y2 = py + ph;
		float opacity = alpha * cfg.menuOpacity;
		graphics.fill(x1 + 2, y1 + 2, x2 + 2, y2 + 2, col(0x66000000, opacity));
		graphics.fill(x1, y1 + 1, x1 + 1, y2 - 1, col(C_BLACK, alpha));
		graphics.fill(x2 - 1, y1 + 1, x2, y2 - 1, col(C_BLACK, alpha));
		graphics.fill(x1, y1, x2, y1 + 1, col(C_BLACK, alpha));
		graphics.fill(x1, y2 - 1, x2, y2, col(C_BLACK, alpha));

		graphics.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, col(C_FILL, opacity));
		graphics.fill(x1 + 1, y1 + 1, x2 - 1, y1 + 2, col(C_BEVEL_HI, opacity));
		graphics.fill(x1 + 1, y1 + 2, x1 + 2, y2 - 1, col(C_BEVEL_HI, opacity));
		graphics.fill(x1 + 2, y2 - 2, x2 - 1, y2 - 1, col(C_BEVEL_LO, opacity));
		graphics.fill(x2 - 2, y1 + 2, x2 - 1, y2 - 2, col(C_BEVEL_LO, opacity));
	}

	private void drawHeader(GuiGraphicsExtractor graphics, int mx, int my, float alpha) {
		int x1 = px + 2, y1 = py + 2, x2 = px + PANEL_W - 2, y2 = py + HEADER_H;
		graphics.fill(x1, y1, x2, y2, col(C_HEADER, alpha * cfg.menuOpacity));
		graphics.fill(x1, y2, x2, y2 + 1, col(C_BLACK, alpha));
		Compat.get().blit(graphics, cfg.menuTextShadow ? LOGO_SHADOW : LOGO, px + 4, py + 4, 0.0f, 0.0f, LOGO_SIZE, LOGO_SIZE, LOGO_SIZE, LOGO_SIZE, col(0xFFFFFFFF, alpha));

		int titleX = px + 4 + LOGO_SIZE + 6;
		graphics.text(font, "Inspect", titleX, py + 8, col(C_TEXT, alpha), cfg.menuTextShadow);
		graphics.text(font, modVersion, titleX + font.width("Inspect") + 4, py + 8, col(C_TEXT_FAINT, alpha), false);
		gear.x = gearX();
		gear.y = gearY();
		gear.draw(this, graphics, tab == MENU_TAB, mx, my, alpha);
	}

	private int gearX() {
		return px + PANEL_W - 3 - GearButton.SIZE - 2;
	}

	private int gearY() {
		return py + 5;
	}

	private void drawTabs(GuiGraphicsExtractor graphics, int mx, int my, float alpha) {
		int textY = py + HEADER_H + 1;
		if (tab >= MENU_TAB) {
			boolean hover = !closing && mx >= cx && mx < cx + 40 && my >= textY && my < textY + TABS_H;
			drawTabHover(graphics, TAB_NAMES.length, hover, cx, 40, textY, alpha);
			graphics.text(font, "← Back", cx + 2, textY + 4, col(hover ? C_TEXT : C_TEXT_DIM, alpha), hover && cfg.menuTextShadow);
			String text = "Menu Settings";
			graphics.text(font, text, cx + cw - 2 - font.width(text), textY + 4, col(accent(), alpha), cfg.menuTextShadow);

			int labelW = font.width(text) - 1;
			moveTabHighlight(cx + cw - 2 - font.width(text) - 3, labelW + 6);
			drawTabHighlight(graphics, textY, alpha);
			return;
		}

		int segW = cw / TAB_NAMES.length;
		for (int i = 0; i < TAB_NAMES.length; i++) {
			int segX = cx + i * segW;
			boolean hover = !closing && mx >= segX && mx < segX + segW && my >= textY && my < textY + TABS_H;
			drawTabHover(graphics, i, hover, segX, segW, textY, alpha);
			int color = i == tab ? accent() : hover ? 0xFFC8C8C8 : C_TEXT_DIM;
			int textWidth = font.width(TAB_NAMES[i]);
			graphics.text(font, TAB_NAMES[i], segX + (segW - textWidth) / 2, textY + 4, col(color, alpha), i == tab && cfg.menuTextShadow);
		}

		moveTabHighlight(cx + tab * segW, segW);
		drawTabHighlight(graphics, textY, alpha);
	}

	private void moveTabHighlight(float targetX, float targetW) {
		if (underlineX < 0) {
			underlineX = targetX;
			underlineW = targetW;
		}

		float k = factor(dt, 0.045f);
		underlineX += (targetX - underlineX) * k;
		underlineW += (targetW - underlineW) * k;
	}

	private void drawTabHover(GuiGraphicsExtractor graphics, int index, boolean hover, int x, int width, int ty, float alpha) {
		tabHover[index] = approach(tabHover[index], hover ? 1 : 0, dt, 0.05f);
		if (tabHover[index] > 0.01f) graphics.fill(x, ty, x + width, ty + TABS_H, col(0x14FFFFFF, alpha * tabHover[index]));
	}

	private void drawTabHighlight(GuiGraphicsExtractor graphics, int ty, float alpha) {
		int x1 = Math.round(underlineX), x2 = Math.round(underlineX + underlineW);
		graphics.fill(cx, ty + TABS_H, cx + cw, ty + TABS_H + 1, col(0xFF2C2C2C, alpha));
		graphics.fill(x1, ty, x2, ty + 1, col(accent(), alpha));
	}

	private void drawContent(GuiGraphicsExtractor graphics, int mx, int my, float alpha) {
		List<Row> rows = tabs.get(tab);
		int total = 0;
		for (Row r : rows) total += r.height();
		float maxScroll = Math.max(0, total - ch);
		scrollTarget = clamp(scrollTarget, 0, maxScroll);
		scroll = approach(scroll, scrollTarget, dt, 0.06f);
		if (Math.abs(scroll - scrollTarget) < 0.2f) scroll = scrollTarget;

		float te = easeOutCubic(tabSwitch);
		float ca = alpha * te;
		int slideX = Math.round((1 - te) * 8 * Integer.signum(tab - prevTab));
		if (cfg.menuReduceMotion) slideX = 0;

		for (Row r : tabs.get(tab)) if (r instanceof Cycle<?> c) c.drawn = false;
		boolean mouseIn = !dropdown.isVisible() && !closing && mx >= cx && mx < cx + cw && my >= cy && my < cy + ch;
		hoveredRow = null;

		graphics.enableScissor(cx - 3, cy, cx + cw + 3, cy + ch);
		int y = cy - Math.round(scroll);
		for (Row row : rows) {
			int h = row.height();
			boolean hover = mouseIn && dragging == null && my >= y && my < y + h && row.interactive();

			if (dragging == row) hover = true;
			if (hover) hoveredRow = row;
			row.hover = approach(row.hover, hover ? 1 : 0, dt, 0.05f);

			if (y + h > cy && y < cy + ch) {
				row.draw(this, graphics, cx + slideX, y, cw, mx, my, ca);
			}

			y += h;
		}
		graphics.disableScissor();

		if (maxScroll > 0) {
			int barH = Math.max(12, Math.round(ch * (ch / (float) total)));
			int barY = cy + Math.round((ch - barH) * (scroll / maxScroll));
			graphics.fill(px + PANEL_W - 5, cy, px + PANEL_W - 3, cy + ch, col(0xFF141414, alpha));
			graphics.fill(px + PANEL_W - 5, barY, px + PANEL_W - 3, barY + barH, col(0xFF555555, alpha));
		}
	}

	private void drawPicker(GuiGraphicsExtractor graphics, int mx, int my, float alpha) {
		boolean leftSide = cfg.menuPosition == InspectConfig.MenuPosition.RIGHT && this.width >= PANEL_W * 2 + 40;
		int x = leftSide ? px - ColorPicker.PK_W - 6 : px + PANEL_W + 6;
		x = Math.max(4, Math.min(this.width - ColorPicker.PK_W - 4, x));
		int y = Math.max(4, Math.min(this.height - ColorPicker.PK_H - 4, py + 18));
		picker.draw(this, graphics, x, y, x < px, mx, my, alpha);
	}

	private void drawFooter(GuiGraphicsExtractor graphics, int mx, int my, float alpha) {
		graphics.fill(px + 2, footY, px + PANEL_W - 2, footY + 1, col(C_BLACK, alpha));
		graphics.fill(px + 2, footY + 1, px + PANEL_W - 2, py + ph - 2, col(0xFF181818, alpha * cfg.menuOpacity));

		if (cfg.menuDescriptions) drawDescription(graphics, alpha);
		drawButtons(graphics, mx, my, alpha);
	}

	private void drawDescription(GuiGraphicsExtractor graphics, float alpha) {
		String desc = hoveredRow != null ? hoveredRow.desc : "Hover a setting for details.";
		if (!desc.equals(descShown)) {
			descShown = desc;
			descAnim = 0;
		}

		int descColor = hoveredRow != null ? C_TEXT_DIM : C_TEXT_FAINT;
		Compat.get().textWithWordWrap(graphics, font, Component.literal(descShown), cx, footY + 5, cw, col(descColor, alpha * (0.25f + 0.75f * easeOutCubic(descAnim))), false);
	}

	private void drawButtons(GuiGraphicsExtractor graphics, int mx, int my, float alpha) {
		int buttonY = py + ph - 20;
		int gap = 4;
		int buttonWidth = (cw - gap * 2) / 3;
		for (int i = 0; i < 3; i++) {
			Button b = buttons[i];
			b.x = cx + i * (buttonWidth + gap);
			b.y = buttonY;
			b.w = buttonWidth;
			b.h = 16;
		}

		buttons[0].enabled = minecraft.player != null && cfg.enabled;
		buttons[0].label = "Preview";
		buttons[1].label = resetConfirm > 0 ? "Confirm?" : "Reset";
		for (Button b : buttons) b.draw(this, graphics, mx, my, alpha);
	}

	@Override
	public boolean mouseClicked(@NonNull MouseButtonEvent event, boolean doubleClick) {
		if (closing) return true;
		double mouseX = event.x(), mouseY = event.y();
		int button = Compat.get().mouseButton(event);

		if (picker.isActive()) {
			if (picker.contains(mouseX, mouseY)) return picker.mouseClicked(this, mouseX, mouseY, button);
			boolean onRow = hoveredRow instanceof ColorRow;
			picker.close();
			if (onRow) return true;
		}

		if (dropdown.isActive()) return dropdown.mouseClicked(this, mouseX, mouseY, button);

		if (button == 0 && gear.contains(mouseX, mouseY)) {
			switchTab(tab == MENU_TAB ? mainTab : MENU_TAB);
			click();
			return true;
		}

		int textY = py + HEADER_H + 1;
		int segW = cw / TAB_NAMES.length;
		if (tab >= MENU_TAB) {
			if (button == 0 && mouseY >= textY && mouseY < textY + TABS_H && mouseX >= cx && mouseX < cx + 40) {
				switchTab(mainTab);
				click();
				return true;
			}
		} else if (button == 0 && mouseY >= textY && mouseY < textY + TABS_H && mouseX >= cx && mouseX < cx + cw) {
			int i = (int) ((mouseX - cx) / segW);
			if (i >= 0 && i < TAB_NAMES.length && i != tab) {
				switchTab(i);
				click();
			}
			return true;
		}

		for (Button b : buttons) {
			if (button == 0 && b.enabled && b.contains(mouseX, mouseY)) {
				click();
				b.action.run();
				return true;
			}
		}

		if (mouseX >= cx && mouseX < cx + cw && mouseY >= cy && mouseY < cy + ch) {
			int y = cy - Math.round(scroll);
			for (Row r : tabs.get(tab)) {
				int h = r.height();
				if (mouseY >= y && mouseY < y + h && r.interactive()) {
					if (r.mouseDown(this, mouseX, cx, cw, button)) {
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
		if (picker.mouseDragged(event.x(), event.y())) return true;

		if (dragging != null) {
			dragging.drag(event.x(), cx, cw);
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(@NonNull MouseButtonEvent event) {
		if (picker.mouseReleased()) return true;

		if (dragging != null) {
			dragging = null;
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double height, double value) {
		dropdown.close();
		scrollTarget -= (float) value * ROW_H * 1.5f;
		return true;
	}

	@Override
	public boolean keyPressed(@NonNull KeyEvent event) {
		if (picker.isActive() && picker.keyPressed(event)) return true;

		if (dropdown.isActive() && dropdown.keyPressed(this, event.key())) return true;

		if (hoveredRow instanceof Slider s && (event.key() == Keys.LEFT || event.key() == Keys.RIGHT)) {
			s.nudge(event.key() == Keys.RIGHT ? 1 : -1);
			return true;
		}

		if (event.key() == Keys.TAB && tab < MENU_TAB) {
			switchTab((tab + 1) % TAB_NAMES.length);
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(@NonNull CharacterEvent event) {
		if (picker.charTyped(event)) return true;
		return super.charTyped(event);
	}

	private void switchTab(int to) {
		if (to == tab) return;
		picker.close();
		dropdown.dismiss();

		if (to < MENU_TAB) mainTab = to;
		prevTab = tab;
		tab = to;
		tabSwitch = 0;
		resetConfirm = 0;
		scroll = scrollTarget = 0;
	}

	@Override
	public void click() {
		if (!cfg.menuSounds) return;
		Compat.get().playClickSound(minecraft);
	}

	@Override
	public Font font() {
		return font;
	}

	@Override
	public InspectConfig config() {
		return cfg;
	}

	@Override
	public float delta() {
		return dt;
	}

	@Override
	public boolean isClosing() {
		return closing;
	}

	@Override
	public boolean isDropdownOpen(Cycle<?> cycle) {
		return dropdown.isOpenFor(cycle);
	}

	@Override
	public void toggleDropdown(Cycle<?> cycle) {
		if (isDropdownOpen(cycle)) dropdown.close();
		else dropdown.open(this, cycle, py + ph - 4);
	}

	@Override
	public boolean isPickerOpen(ColorRow row) {
		return picker.isOpenFor(row);
	}

	@Override
	public void togglePicker(ColorRow row) {
		if (isPickerOpen(row)) {
			picker.close();
		} else {
			dropdown.dismiss();
			picker.open(row);
		}
	}

	@Override
	public int accent() {
		return cfg.menuAccent | 0xFF000000;
	}

	@Override
	public int accentDark() {
		int color = accent();
		int red = ((color >> 16) & 0xFF) * 85 / 100, green = ((color >> 8) & 0xFF) * 85 / 100, blue = (color & 0xFF) * 85 / 100;
		return 0xFF000000 | (red << 16) | (green << 8) | blue;
	}
}
