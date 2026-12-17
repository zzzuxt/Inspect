package gg.zuxt.inspect.render;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class InspectSparkles {
	private static final int COUNT = 9;
	private static final float SPREAD_X = 75.0f;
	private static final float SPREAD_Y = 75.0f;
	private static final float SPAWN_WINDOW = 0.75f;
	private static final int[] COLORS = {0xFFFFFFFF, 0xFFFFF6C8, 0xFFFFE27A, 0xFFFFFFFF, 0xFFFFD34D};

	private record Sparkle(float dx, float dy, float delay, float life, int size, int color, float drift) {}

	private static final List<Sparkle> sparkles = new ArrayList<>();
	private static long burstStart;

	private static final Matrix4f view = new Matrix4f();
	private static float tanHalfFov = (float) Math.tan(Math.toRadians(35));
	private static float anchorX, anchorY;
	private static boolean anchorValid;
	private static long anchorTime;

	private InspectSparkles() {}

	public static void burst() {
		sparkles.clear();
		ThreadLocalRandom r = ThreadLocalRandom.current();
		for (int i = 0; i < COUNT; i++) {
			float angle = (float) (i * (Math.PI * 2 / COUNT) + r.nextFloat() * 0.6f);
			float dist = 0.35f + r.nextFloat() * 0.65f;
			sparkles.add(new Sparkle(
					(float) Math.cos(angle) * SPREAD_X * dist,
					(float) Math.sin(angle) * SPREAD_Y * dist,
					i == 0 ? 0 : r.nextFloat() * SPAWN_WINDOW,
					0.40f + r.nextFloat() * 0.25f,
					2 + r.nextInt(3),
					COLORS[r.nextInt(COLORS.length)],
					3.0f + r.nextFloat() * 4.0f));
		}
		burstStart = System.nanoTime();
	}

	public static void clear() {
		sparkles.clear();
	}

	public static void setView(Matrix4fc handView, float hudFov) {
		view.set(handView);
		tanHalfFov = (float) Math.tan(Math.toRadians(hudFov * 0.5f));
	}

	/**
	 * Projects a point in hand space to the shared HUD space used by the sparkles and effects
	 * (y: 1 = top of the screen, -1 = bottom; x is the same scale, so divide by the aspect ratio for the screen).
	 *
	 * @return false if the point is behind or too close to the camera
	 */
	public static boolean project(Matrix4f pose, float x, float y, float z, float[] out) {
		Vector3f p = pose.transformPosition(x, y, z, new Vector3f());
		view.transformPosition(p);
		if (p.z >= -0.05f) return false;
		out[0] = (p.x / -p.z) / tanHalfFov;
		out[1] = (p.y / -p.z) / tanHalfFov;
		return true;
	}

	public static void setAnchor(Matrix4f pose, float x, float y, float z) {
		Vector3f p = pose.transformPosition(x, y, z, new Vector3f());
		view.transformPosition(p);

		if (p.z >= -0.05f) {
			anchorValid = false;
			return;
		}

		anchorX = (p.x / -p.z) / tanHalfFov;
		anchorY = (p.y / -p.z) / tanHalfFov;
		anchorValid = true;
		anchorTime = System.nanoTime();
	}

	public static void draw(GuiGraphicsExtractor g) {
		if (sparkles.isEmpty()) return;
		float age = (System.nanoTime() - burstStart) / 1.0E9f;

		if (age > SPAWN_WINDOW + 0.8f) {
			sparkles.clear();
			return;
		}

		if (!anchorValid || (System.nanoTime() - anchorTime) > 150_000_000L) return;

		int w = g.guiWidth(), h = g.guiHeight();
		float aspect = (float) w / h;
		float cx = (anchorX / aspect + 1) * 0.5f * w;
		float cy = (1 - anchorY) * 0.5f * h;

		for (Sparkle s : sparkles) {
			float t = (age - s.delay) / s.life;
			if (t <= 0 || t >= 1) continue;
			float bell = (float) Math.sin(Math.PI * t);
			int arm = Math.round(s.size * bell);
			int alpha = Math.round(255 * (float) Math.sqrt(bell));
			if (alpha <= 4) continue;

			int c = (alpha << 24) | (s.color & 0xFFFFFF);
			int x = Math.round(cx + s.dx);
			int y = Math.round(cy + s.dy - s.drift * t);
			star(g, x, y, arm, c);
		}
	}

	private static void star(GuiGraphicsExtractor graphics, int x, int y, int arm, int c) {
		graphics.fill(x, y, x + 1, y + 1, c);
		if (arm <= 0) return;

		graphics.fill(x - arm, y, x, y + 1, c);
		graphics.fill(x + 1, y, x + 1 + arm, y + 1, c);
		graphics.fill(x, y - arm, x + 1, y, c);
		graphics.fill(x, y + 1, x + 1, y + 1 + arm, c);

		if (arm >= 3) {
			int d = (c & 0xFFFFFF) | (((c >>> 24) / 2) << 24);
			graphics.fill(x - 1, y - 1, x, y, d);
			graphics.fill(x + 1, y - 1, x + 2, y, d);
			graphics.fill(x - 1, y + 1, x, y + 2, d);
			graphics.fill(x + 1, y + 1, x + 2, y + 2, d);
		}
	}
}
