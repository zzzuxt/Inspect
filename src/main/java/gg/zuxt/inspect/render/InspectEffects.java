package gg.zuxt.inspect.render;

import gg.zuxt.inspect.InspectController;
import gg.zuxt.inspect.anim.ItemCategory;
import gg.zuxt.inspect.config.InspectConfig;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import gg.zuxt.inspect.mixin.GuiGraphicsExtractorAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public final class InspectEffects {
	private static final float SPEED_START = 2.6f;
	private static final float SPEED_FULL = 6.5f;
	private static final float SLASH_SPEED = 7.5f;
	private static final float SLASH_DROP = 0.45f;
	private static final float SLASH_COOLDOWN = 0.28f;

	private static final float RIBBON_WIDTH = 0.62f;     // fraction of mid-blade -> tip distance at full strength
	private static final float HEAD_GAP = 0.035f;        // seconds of trail hidden right behind the item so it never covers the blade
	private static final float CORE_SPLIT = 0.40f;       // outer part of the ribbon that is drawn solid
	private static final float SOFT_ALPHA = 0.38f;       // opacity of the inner, softer part of the ribbon
	private static final float MAX_ALPHA = 0.72f;

	private static final float VARIATION = 0.10f;

	private static final int MAX_SAMPLES = 160;
	private static final int MAX_FLECKS = 48;

	private record Sample(float ix, float iy, float ox, float oy, long time, float strength) {}

	private record Slash(float x, float y, float dx, float dy, float length, float offset, int lines, long time, float life) {}

	private static final class Fleck {
		float x, y, vx, vy;
		final long time;
		final float life;
		final int size;

		Fleck(float x, float y, float vx, float vy, long time, float life, int size) {
			this.x = x;
			this.y = y;
			this.vx = vx;
			this.vy = vy;
			this.time = time;
			this.life = life;
			this.size = size;
		}
	}

	private static final ArrayDeque<Sample> samples = new ArrayDeque<>();
	private static final List<Slash> slashes = new ArrayList<>();
	private static final List<Fleck> flecks = new ArrayList<>();

	// All rectangles of one frame, submitted to the GUI as a single element.
	private static int[] rects = new int[5 * 512];
	private static int rectCount;
	private static int minX, minY, maxX, maxY;

	private static Random rng = new Random();
	private static float vSpeed = 1, vWidth = 1, vLife = 1, vBright = 1, vHue = 0, vFleck = 1, vSlashLen = 1;
	private static int vSlashLines = 2;

	private static boolean hasLast;
	private static float lastX, lastY;
	private static long lastTime, lastFleckTime;
	private static float speed, peak;
	private static long lastSlash;

	private InspectEffects() {}

	/** Rolls this inspect's variations. Call whenever a new inspect (or repeat) starts. */
	public static void begin() {
		rng = new Random(System.nanoTime() ^ 0x5DEECE66DL);
		vSpeed = vary(1);
		vWidth = vary(1);
		vLife = vary(1);
		vBright = 1 - rng.nextFloat() * VARIATION;
		vHue = (rng.nextFloat() * 2 - 1) * VARIATION * 60f;
		vFleck = vary(1);
		vSlashLen = vary(1);
		vSlashLines = rng.nextFloat() < 0.7f ? 2 : 3;
		peak = 0;
	}

	public static void clear() {
		samples.clear();
		slashes.clear();
		flecks.clear();
		hasLast = false;
		speed = 0;
		peak = 0;
	}

	private static float vary(float base) {
		return base * (1 + (rng.nextFloat() * 2 - 1) * VARIATION);
	}

	/**
	 * Tracks the held item for this frame.
	 *
	 * @param pose            pose of the main hand right before vanilla applies the item arm transform
	 * @param side            1 for the right arm, -1 for the left
	 * @param inverseArmHeight vanilla's equip offset
	 * @param category        the held item's category, used to pick the blade points
	 */
	public static void track(Matrix4f pose, float side, float inverseArmHeight, ItemCategory category) {
		InspectConfig cfg = InspectConfig.get();
		if (!cfg.effects || category == ItemCategory.HAND) {
			hasLast = false;
			return;
		}

		long now = System.nanoTime();
		Vector3f inner = itemPoint(category, true);
		Vector3f outer = itemPoint(category, false);
		float hy = -0.6f * inverseArmHeight;
		float[] in = new float[2], out = new float[2];
		boolean ok = InspectSparkles.project(pose, side * (HAND_X + inner.x), HAND_Y + hy + inner.y, HAND_Z + inner.z, in)
				&& InspectSparkles.project(pose, side * (HAND_X + outer.x), HAND_Y + hy + outer.y, HAND_Z + outer.z, out);
		if (!ok) {
			hasLast = false;
			return;
		}

		float dt = hasLast ? (now - lastTime) / 1.0E9f : 0;
		if (!hasLast || dt > 0.1f) {
			hasLast = true;
			lastX = out[0];
			lastY = out[1];
			lastTime = now;
			speed = 0;
			return;
		}
		if (dt < 1.0f / 480f) return;

		float vx = (out[0] - lastX) / dt, vy = (out[1] - lastY) / dt;
		float raw = (float) Math.sqrt(vx * vx + vy * vy);
		speed += (raw - speed) * (1 - (float) Math.exp(-dt / 0.03f));

		float weight = InspectController.weight();
		float gate = InspectController.isInspecting() ? smooth(0.35f, 0.85f, weight) : 0;
		float strength = gate * smooth(SPEED_START * vSpeed, SPEED_FULL * vSpeed, speed);

		samples.addLast(new Sample(in[0], in[1], out[0], out[1], now, strength));
		while (samples.size() > MAX_SAMPLES) samples.removeFirst();

		// Slash: the move peaked fast and is now snapping to a stop.
		if (gate > 0.5f) {
			if (speed > peak) peak = speed;
			boolean ready = (now - lastSlash) / 1.0E9f > SLASH_COOLDOWN;
			if (ready && peak > SLASH_SPEED * vSpeed && speed < peak * (1 - SLASH_DROP)) {
				spawnSlash(out[0], out[1], vx, vy, now, cfg);
				lastSlash = now;
				peak = 0;
			}
			if (speed < SPEED_START * vSpeed) peak = 0;
		} else {
			peak = 0;
		}

		// Flecks thrown off the tip.
		if (strength > 0.45f && raw > 0.001f) {
			float rate = 34f * strength * vFleck;
			float every = 1.0f / rate;
			if ((now - lastFleckTime) / 1.0E9f > every && flecks.size() < MAX_FLECKS) {
				lastFleckTime = now;
				float nx = vx / raw, ny = vy / raw;
				float carry = 0.25f + rng.nextFloat() * 0.2f;
				float kick = (rng.nextFloat() * 2 - 1) * 0.9f;
				float fvx = vx * carry - ny * kick, fvy = vy * carry + nx * kick;
				float life = (0.22f + rng.nextFloat() * 0.12f) * (cfg.effectsDuration / 0.30f) * vLife;
				flecks.add(new Fleck(out[0], out[1], fvx, fvy, now, life, rng.nextFloat() < 0.6f ? 2 : 1));
			}
		}

		lastX = out[0];
		lastY = out[1];
		lastTime = now;
	}

	private static void spawnSlash(float x, float y, float vx, float vy, long now, InspectConfig cfg) {
		float len = (float) Math.sqrt(vx * vx + vy * vy);
		if (len < 1.0E-4f) return;
		float angle = (rng.nextFloat() * 2 - 1) * 0.10f;
		float c = (float) Math.cos(angle), s = (float) Math.sin(angle);
		float dx = (vx / len) * c - (vy / len) * s, dy = (vx / len) * s + (vy / len) * c;
		float length = 0.34f * vSlashLen * (0.9f + rng.nextFloat() * 0.2f);
		float offset = 0.034f * (0.85f + rng.nextFloat() * 0.3f);
		float life = Math.max(0.08f, 0.25f * (cfg.effectsDuration / 0.30f) * vLife);
		// Slashes sit a little ahead of the tip, along the motion.
		slashes.add(new Slash(x + dx * 0.04f, y + dy * 0.04f, dx, dy, length, offset, vSlashLines, now, life));
	}

	public static void draw(GuiGraphicsExtractor g) {
		if (samples.isEmpty() && slashes.isEmpty() && flecks.isEmpty()) return;
		InspectConfig cfg = InspectConfig.get();
		long now = System.nanoTime();
		float life = Math.max(0.05f, cfg.effectsDuration * vLife);
		float scale = cfg.effectsScale;
		int color = tint(cfg.effectsColor);

		while (!samples.isEmpty() && (now - samples.peekFirst().time) / 1.0E9f > life) samples.removeFirst();

		int w = g.guiWidth(), h = g.guiHeight();
		float aspect = (float) w / h;

		if (!cfg.effects) {
			clear();
			return;
		}

		rectCount = 0;
		minX = minY = Integer.MAX_VALUE;
		maxX = maxY = Integer.MIN_VALUE;
		drawRibbon(g, now, life, scale, color, w, h, aspect);
		drawSlashes(g, now, scale, color, w, h, aspect);
		drawFlecks(g, now, scale, color, w, h, aspect);
		if (rectCount == 0) return;

		ScreenRectangle bounds = new ScreenRectangle(minX, minY, maxX - minX, maxY - minY).intersection(new ScreenRectangle(0, 0, w, h));
		if (bounds == null) return;
		Matrix3x2f pose = new Matrix3x2f(g.pose());
		((GuiGraphicsExtractorAccessor) g).inspect$getGuiRenderState().addGuiElement(
				new Batch(Arrays.copyOf(rects, rectCount * 5), rectCount, pose, bounds.transformMaxBounds(pose)));
	}

	private static void rect(int x0, int y0, int x1, int y1, int c) {
		if (x1 <= x0 || y1 <= y0 || (c >>> 24) == 0) return;
		if (rectCount * 5 + 5 > rects.length) {
			if (rects.length >= 5 * 65536) return;
			rects = Arrays.copyOf(rects, rects.length * 2);
		}
		int i = rectCount++ * 5;
		rects[i] = x0;
		rects[i + 1] = y0;
		rects[i + 2] = x1;
		rects[i + 3] = y1;
		rects[i + 4] = c;
		minX = Math.min(minX, x0);
		minY = Math.min(minY, y0);
		maxX = Math.max(maxX, x1);
		maxY = Math.max(maxY, y1);
	}

	/** One GUI element holding every effect rectangle of a frame, written into a single vertex buffer. */
	private record Batch(int[] rects, int count, Matrix3x2fc pose, ScreenRectangle bounds) implements GuiElementRenderState {
		@Override
		public void buildVertices(VertexConsumer v) {
			for (int k = 0; k < count; k++) {
				int i = k * 5;
				float x0 = rects[i], y0 = rects[i + 1], x1 = rects[i + 2], y1 = rects[i + 3];
				int c = rects[i + 4];
				v.addVertexWith2DPose(pose, x0, y0).setColor(c);
				v.addVertexWith2DPose(pose, x0, y1).setColor(c);
				v.addVertexWith2DPose(pose, x1, y1).setColor(c);
				v.addVertexWith2DPose(pose, x1, y0).setColor(c);
			}
		}

		@Override
		public RenderPipeline pipeline() {
			return RenderPipelines.GUI;
		}

		@Override
		public TextureSetup textureSetup() {
			return TextureSetup.noTexture();
		}

		@Override
		public ScreenRectangle scissorArea() {
			return null;
		}
	}

	private static void drawRibbon(GuiGraphicsExtractor g, long now, float life, float scale, int color, int w, int h, float aspect) {
		int n = samples.size();
		if (n < 2) return;
		float widthScale = RIBBON_WIDTH * scale * vWidth;

		// Per-sample edge points and fade, in projected space.
		float[] ox = new float[n], oy = new float[n], ix = new float[n], iy = new float[n], al = new float[n];
		int k = 0;
		boolean any = false;
		for (Sample s : samples) {
			float age = (now - s.time) / 1.0E9f;
			float t = Math.min(1, age / life);
			float fade = (float) Math.pow(1 - t, 2.0);
			float head = smooth(0, HEAD_GAP, age);
			float alpha = MAX_ALPHA * s.strength * fade * head;
			// Thin at both ends, widest just behind the item: a crescent rather than a flag.
			float width = Math.min(1.2f, widthScale * (float) Math.pow(1 - t, 0.9) * smooth(0, HEAD_GAP * 2.5f, age) * (0.35f + 0.65f * s.strength));
			// Outer edge follows the tip, inner edge reaches from the tip toward mid-blade as the ribbon widens.
			ox[k] = s.ox;
			oy[k] = s.oy;
			ix[k] = s.ox + (s.ix - s.ox) * width;
			iy[k] = s.oy + (s.iy - s.oy) * width;
			al[k] = alpha;
			any |= alpha > 0.02f;
			k++;
		}
		if (!any) return;

		// Draw each segment as a Catmull-Rom curve so fast spins stay round even at low frame rates.
		float[] pa = null;
		float alphaA = 0;
		for (int i = 0; i < n - 1; i++) {
			int i0 = Math.max(0, i - 1), i2 = i + 1, i3 = Math.min(n - 1, i + 2);
			float segPx = Math.abs(sx(ox[i2], aspect, w) - sx(ox[i], aspect, w)) + Math.abs(sy(oy[i2], h) - sy(oy[i], h));
			int steps = Math.max(1, Math.min(8, (int) Math.ceil(segPx / 10f)));
			for (int st = (i == 0 ? 0 : 1); st <= steps; st++) {
				float u = st / (float) steps;
				float cox = cr(ox[i0], ox[i], ox[i2], ox[i3], u), coy = cr(oy[i0], oy[i], oy[i2], oy[i3], u);
				float cix = cr(ix[i0], ix[i], ix[i2], ix[i3], u), ciy = cr(iy[i0], iy[i], iy[i2], iy[i3], u);
				float alpha = al[i] + (al[i2] - al[i]) * u;
				float cmx = cox + (cix - cox) * CORE_SPLIT, cmy = coy + (ciy - coy) * CORE_SPLIT;
				float[] pb = {
						sx(cox, aspect, w), sy(coy, h),
						sx(cmx, aspect, w), sy(cmy, h),
						sx(cix, aspect, w), sy(ciy, h)
				};
				if (pa != null) {
					float am = Math.min(alphaA, alpha);
					if (am > 0.02f) {
						quad(g, pa[0], pa[1], pb[0], pb[1], pb[2], pb[3], pa[2], pa[3], withAlpha(color, am));
						quad(g, pa[2], pa[3], pb[2], pb[3], pb[4], pb[5], pa[4], pa[5], withAlpha(color, am * SOFT_ALPHA));
					}
				}
				pa = pb;
				alphaA = alpha;
			}
		}
	}

	private static float cr(float p0, float p1, float p2, float p3, float t) {
		float t2 = t * t, t3 = t2 * t;
		return 0.5f * ((2 * p1) + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t2 + (-p0 + 3 * p1 - 3 * p2 + p3) * t3);
	}

	private static void drawSlashes(GuiGraphicsExtractor g, long now, float scale, int color, int w, int h, float aspect) {
		Iterator<Slash> it = slashes.iterator();
		while (it.hasNext()) {
			Slash s = it.next();
			float t = (now - s.time) / 1.0E9f / s.life;
			if (t >= 1) {
				it.remove();
				continue;
			}

			// The streak shoots out from its start, then its tail catches up.
			float headT = easeOut(Math.min(1, t * 1.8f));
			float tailT = easeIn(Math.max(0, (t - 0.25f) / 0.75f));
			float alpha = MAX_ALPHA * (1 - t * t);
			float px = -s.dy, py = s.dx;

			for (int i = 0; i < s.lines; i++) {
				float lane = (i - (s.lines - 1) * 0.5f) * s.offset * scale;
				float len = s.length * scale * (i == (s.lines - 1) / 2 ? 1.0f : 0.72f);
				float back = (i % 2 == 0 ? 0 : 0.18f) * len;
				float x0 = s.x + px * lane - s.dx * back, y0 = s.y + py * lane - s.dy * back;
				float hx = x0 + s.dx * len * headT, hy = y0 + s.dy * len * headT;
				float tx = x0 + s.dx * len * tailT, ty = y0 + s.dy * len * tailT;
				float thick = (i == (s.lines - 1) / 2 ? 2.0f : 1.2f) * Math.max(1, scale);
				line(g, sx(tx, aspect, w), sy(ty, h), sx(hx, aspect, w), sy(hy, h), thick, withAlpha(color, alpha * (i == (s.lines - 1) / 2 ? 1 : 0.7f)));
			}
		}
	}

	private static void drawFlecks(GuiGraphicsExtractor g, long now, float scale, int color, int w, int h, float aspect) {
		Iterator<Fleck> it = flecks.iterator();
		while (it.hasNext()) {
			Fleck f = it.next();
			float age = (now - f.time) / 1.0E9f;
			float t = age / f.life;
			if (t >= 1) {
				it.remove();
				continue;
			}
			float x = f.x + f.vx * age * (1 - 0.5f * t), y = f.y + f.vy * age * (1 - 0.5f * t);
			float alpha = MAX_ALPHA * (1 - t);
			int size = Math.max(1, Math.round(f.size * scale * (1 - 0.5f * t)));
			int px = Math.round(sx(x, aspect, w)), py = Math.round(sy(y, h));
			rect(px, py, px + size, py + size, withAlpha(color, alpha));
		}
	}

	// ---------------------------------------------------------------- item points

	private static final float HAND_X = 0.56f, HAND_Y = -0.52f, HAND_Z = -0.72f;
	private static final float D2R = (float) (Math.PI / 180.0);

	/**
	 * Mid-blade (inner) and tip (outer) points of the held item in the hand's space, before vanilla's arm offset.
	 * Uses the vanilla first-person right-hand display transforms; the left hand is mirrored by the caller.
	 */
	private static Vector3f itemPoint(ItemCategory category, boolean inner) {
		return switch (category) {
			case BLOCK -> display(0, 45, 0, 0, 0, 0, 0.40f, 0.5f, inner ? 0.5f : 1.0f, inner ? 0.5f : 0.0f);
			case CROSSBOW -> display(-90, 0, -60, 2, 0.1f, -3, 0.9f, inner ? 0.55f : 0.90f, inner ? 0.55f : 0.90f, 0.5f);
			case SHIELD -> display(0, -90, 25, 1.13f, 3.2f, 1.13f, 0.68f, 0.5f, inner ? 0.5f : 0.95f, 0.5f);
			default -> display(0, -90, 25, 1.13f, 3.2f, 1.13f, 0.68f, inner ? 0.55f : 0.906f, inner ? 0.55f : 0.906f, 0.5f);
		};
	}

	private static Vector3f display(float rx, float ry, float rz, float tx, float ty, float tz, float s, float px, float py, float pz) {
		Vector3f p = new Vector3f(px - 0.5f, py - 0.5f, pz - 0.5f).mul(s);
		new Quaternionf().rotationXYZ(rx * D2R, ry * D2R, rz * D2R).transform(p);
		return p.add(tx / 16f, ty / 16f, tz / 16f);
	}

	// ---------------------------------------------------------------- drawing helpers

	private static float sx(float x, float aspect, int w) {
		return (x / aspect + 1) * 0.5f * w;
	}

	private static float sy(float y, int h) {
		return (1 - y) * 0.5f * h;
	}

	/** Fills a quad (corners in order) one pixel row at a time, so it keeps the pixel look of the GUI. */
	private static void quad(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3, int c) {
		float[] xs = {x0, x1, x2, x3}, ys = {y0, y1, y2, y3};
		float minY = Math.min(Math.min(y0, y1), Math.min(y2, y3));
		float maxY = Math.max(Math.max(y0, y1), Math.max(y2, y3));
		int rowStart = (int) Math.ceil(minY - 0.5f), rowEnd = (int) Math.ceil(maxY - 0.5f);
		if (rowEnd - rowStart > 400) return;

		for (int row = rowStart; row < rowEnd; row++) {
			float yc = row + 0.5f;
			float left = Float.MAX_VALUE, right = -Float.MAX_VALUE;
			for (int i = 0; i < 4; i++) {
				float ax = xs[i], ay = ys[i], bx = xs[(i + 1) & 3], by = ys[(i + 1) & 3];
				if ((ay <= yc && by > yc) || (by <= yc && ay > yc)) {
					float x = ax + (yc - ay) / (by - ay) * (bx - ax);
					left = Math.min(left, x);
					right = Math.max(right, x);
				}
			}
			if (left > right) continue;
			int xl = (int) Math.ceil(left - 0.5f), xr = (int) Math.ceil(right - 0.5f);
			if (xr > xl) rect(xl, row, xr, row + 1, c);
		}
	}

	private static void line(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, float thick, int c) {
		float dx = x1 - x0, dy = y1 - y0;
		float len = (float) Math.sqrt(dx * dx + dy * dy);
		if (len < 0.5f) return;
		float nx = -dy / len * thick * 0.5f, ny = dx / len * thick * 0.5f;
		quad(g, x0 + nx, y0 + ny, x1 + nx, y1 + ny, x1 - nx, y1 - ny, x0 - nx, y0 - ny, c);
	}

	private static int tint(int rgb) {
		float r = ((rgb >> 16) & 0xFF) / 255f, gr = ((rgb >> 8) & 0xFF) / 255f, b = (rgb & 0xFF) / 255f;
		float max = Math.max(r, Math.max(gr, b)), min = Math.min(r, Math.min(gr, b));
		float hue = 0, sat = max == 0 ? 0 : (max - min) / max, val = max;
		if (max != min) {
			float d = max - min;
			if (max == r) hue = 60 * (((gr - b) / d) % 6);
			else if (max == gr) hue = 60 * ((b - r) / d + 2);
			else hue = 60 * ((r - gr) / d + 4);
		}
		hue = ((hue + vHue) % 360 + 360) % 360;
		val = Math.min(1, val * vBright);

		float c = val * sat, x = c * (1 - Math.abs((hue / 60) % 2 - 1)), m = val - c;
		float rr, gg, bb;
		if (hue < 60) { rr = c; gg = x; bb = 0; }
		else if (hue < 120) { rr = x; gg = c; bb = 0; }
		else if (hue < 180) { rr = 0; gg = c; bb = x; }
		else if (hue < 240) { rr = 0; gg = x; bb = c; }
		else if (hue < 300) { rr = x; gg = 0; bb = c; }
		else { rr = c; gg = 0; bb = x; }
		return (Math.round((rr + m) * 255) << 16) | (Math.round((gg + m) * 255) << 8) | Math.round((bb + m) * 255);
	}

	private static int withAlpha(int rgb, float alpha) {
		int a = Math.max(0, Math.min(255, Math.round(alpha * 255)));
		return (a << 24) | (rgb & 0xFFFFFF);
	}

	private static float smooth(float edge0, float edge1, float x) {
		float t = Math.max(0, Math.min(1, (x - edge0) / (edge1 - edge0)));
		return t * t * (3 - 2 * t);
	}

	private static float easeOut(float t) {
		return 1 - (1 - t) * (1 - t);
	}

	private static float easeIn(float t) {
		return t * t;
	}
}
