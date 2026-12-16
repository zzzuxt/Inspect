package gg.zuxt.inspect;

import gg.zuxt.inspect.anim.InspectAnimation;
import gg.zuxt.inspect.anim.ItemCategory;
import gg.zuxt.inspect.anim.Pose;
import gg.zuxt.inspect.config.InspectConfig;
import gg.zuxt.inspect.render.InspectSparkles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;

public final class InspectController {
	private InspectController() {}

	private static final class Layer {
		final InspectAnimation anim;
		float time;

		Layer(InspectAnimation anim) {
			this.anim = anim;
		}

		boolean finished(InspectConfig cfg) {
			return time >= anim.length(cfg.duration);
		}

		Pose pose(InspectConfig cfg) {
			float u = anim.normalized(time, cfg.duration);
			Pose p = anim.sample(u);
			if (cfg.idleSway && anim.swayScale > 0) {
				float env = smoothstep(0.0f, 0.18f, u) * smoothstep(1.0f, 0.82f, u) * anim.swayScale;
				if (env > 0) {
					float t = time;
					p = p.add(new Pose(
							(float) Math.sin(t * 1.7f) * 0.004f * env,
							(float) Math.sin(t * 2.3f + 1.1f) * 0.003f * env,
							0,
							(float) Math.sin(t * 1.3f + 0.4f) * 0.9f * env,
							(float) Math.sin(t * 1.1f + 2.0f) * 0.7f * env,
							(float) Math.sin(t * 1.9f) * 0.6f * env));
				}
			}
			return p;
		}
	}

	private enum Ease {IN_OUT, OUT}

	private static Layer active;
	private static Layer outgoing;
	private static Pose outgoingStatic;
	private static float blendTime;
	private static float blendDuration;
	private static Ease blendEase = Ease.IN_OUT;
	private static boolean blending;

	private static Pose current = Pose.IDENTITY;
	private static float spin;
	private static float spinFrom;
	private static int spinAxis;
	private static float[] lift = new float[3];
	private static float[] liftFrom = new float[3];
	private static final float[] pivot = new float[3];
	private static final float[] pivotFrom = new float[3];
	private static float weight;
	private static float armShown;
	private static final float[] lag = new float[6];
	private static final float[] lagVel = new float[6];
	private static Pose wiggle = Pose.IDENTITY;
	private static final float WIGGLE_STIFFNESS = 170.0f;
	private static final float WIGGLE_DAMPING = 13.0f;
	private static final float WIGGLE_ROTATION = 0.28f;
	private static final float WIGGLE_FROM_MOVE = 65.0f;
	private static final float WIGGLE_MAX = 6.0f;
	private static final float ARM_RAISE_TIME = 0.30f;
	private static final float ARM_LOWER_TIME = 0.45f;
	private static long lastFrameNanos;

	private static boolean lastSwinging;
	private static int lastSwingTime;
	private static int lastSlot = -1;
	private static ItemStack lastStack = ItemStack.EMPTY;
	private static boolean pendingPreview;

	public static Pose pose() {
		return current;
	}

	public static float itemSpin() {
		return spin;
	}

	public static int itemSpinAxis() {
		return spinAxis;
	}

	public static float[] itemLift() {
		return lift;
	}

	public static Pose wiggle() {
		return wiggle;
	}

	public static float armShown() {
		return armShown;
	}

	public static float weight() {
		return weight;
	}

	public static float pivotX() {
		return pivot[0];
	}

	public static float pivotY() {
		return pivot[1];
	}

	public static float pivotZ() {
		return pivot[2];
	}

	public static boolean isInspecting() {
		return active != null;
	}

	public static boolean isVisible() {
		return active != null || blending;
	}

	public static void onInspectPressed(Minecraft mc) {
		InspectConfig cfg = InspectConfig.get();
		LocalPlayer player = mc.player;
		if (!cfg.enabled || player == null) return;
		if (!canStart(mc, player, cfg)) return;
		if (active != null && !cfg.restartOnPress) return;
		start(player.getMainHandItem(), cfg);
	}

	public static void preview() {
		pendingPreview = true;
	}

	private static boolean canStart(Minecraft mc, LocalPlayer player, InspectConfig cfg) {
		if (player.isSpectator() || player.isScoping()) return false;
		if (player.isUsingItem()) return false;
		if (!cfg.allowWhileDigging && mc.gameMode != null && mc.gameMode.isDestroying()) return false;
		return true;
	}

	public static void clientTick(Minecraft mc) {
		InspectConfig cfg = InspectConfig.get();
		LocalPlayer player = mc.player;
		if (player == null) {
			resetAll();
			return;
		}
		if (!cfg.enabled) {
			if (isVisible()) interrupt(cfg.interruptFade);
			pendingPreview = false;
			return;
		}

		if (pendingPreview) {
			pendingPreview = false;
			start(player.getMainHandItem(), cfg);
		}

		int slot = player.getInventory().getSelectedSlot();
		ItemStack stack = player.getMainHandItem();
		boolean changed = slot != lastSlot || !ItemStack.isSameItem(stack, lastStack);
		lastSlot = slot;
		lastStack = stack.copy();
		if (changed && isVisible()) interrupt(cfg.interruptFade * 0.75f);

		boolean digging = mc.gameMode != null && mc.gameMode.isDestroying();

		boolean swingStarted = player.swinging && (!lastSwinging || player.swingTime < lastSwingTime);
		lastSwinging = player.swinging;
		lastSwingTime = player.swingTime;

		if (active != null) {
			if (player.isUsingItem()) {
				interrupt(cfg.interruptFade);
			} else if (digging && !cfg.allowWhileDigging) {
				interrupt(cfg.interruptFade);
			} else if (swingStarted && cfg.swingInterrupts && !(digging && cfg.allowWhileDigging)) {
				interrupt(cfg.interruptFade);
			} else if (player.isScoping() || player.isSpectator()) {
				interrupt(cfg.interruptFade);
			}
		}
	}

	private static void start(ItemStack stack, InspectConfig cfg) {
		ItemCategory cat = ItemCategory.classify(stack);
		if (!cfg.usesUnique(cat)) cat = ItemCategory.GLOBAL;
		boolean rare = cfg.rareEnabled && cfg.rareChance > 0 && ThreadLocalRandom.current().nextFloat() < cfg.rareChance;
		Layer next = new Layer(rare ? cat.rare : cat.normal);
		if (rare && cfg.rareSparkle) InspectSparkles.burst();

		beginBlendFromCurrent(cfg.easeIn, Ease.IN_OUT);
		active = next;
	}

	private static void interrupt(float fade) {
		if (!isVisible()) return;

		InspectSparkles.clear();
		beginBlendFromCurrent(fade, Ease.OUT);
		active = null;
	}

	private static void beginBlendFromCurrent(float duration, Ease ease) {
		if (blending) {
			outgoing = null;
			outgoingStatic = current;
			spinFrom = spin;
			liftFrom = lift.clone();
		} else if (active != null) {
			outgoing = active;
			outgoingStatic = null;
		} else {
			outgoing = null;
			outgoingStatic = Pose.IDENTITY;
			spinFrom = 0;
			liftFrom = new float[3];
		}

		System.arraycopy(pivot, 0, pivotFrom, 0, 3);
		blending = true;
		blendTime = 0;
		blendDuration = Math.max(0.01f, duration);
		blendEase = ease;
	}

	private static void resetAll() {
		active = null;
		outgoing = null;
		outgoingStatic = null;
		blending = false;

		current = Pose.IDENTITY;
		spin = 0;
		spinFrom = 0;
		lift = new float[3];
		liftFrom = new float[3];
		pivot[0] = pivot[1] = pivot[2] = 0;
		weight = 0;
		armShown = 0;
		Arrays.fill(lag, 0);
		Arrays.fill(lagVel, 0);
		wiggle = Pose.IDENTITY;
		lastSlot = -1;
		lastStack = ItemStack.EMPTY;
		lastSwinging = false;
		pendingPreview = false;
	}

	public static void frame(Minecraft mc) {
		long now = System.nanoTime();
		float dt = lastFrameNanos == 0 ? 0 : (now - lastFrameNanos) / 1.0E9f;
		lastFrameNanos = now;
		if (dt > 0.1f) dt = 0.1f;
		if (mc.isPaused()) dt = 0;

		InspectConfig cfg = InspectConfig.get();
		InspectAnimation.setDistance(cfg.distance);
		float animDt = dt * cfg.speed;

		if (active != null) {
			active.time += animDt;
			if (active.finished(cfg)) {
				if (cfg.repeat && cfg.enabled && mc.player != null && canStart(mc, mc.player, cfg)) {
					ItemCategory cat = ItemCategory.classify(mc.player.getMainHandItem());
					if (!cfg.usesUnique(cat)) cat = ItemCategory.GLOBAL;
					boolean rare = cfg.rareEnabled && ThreadLocalRandom.current().nextFloat() < cfg.rareChance;
					active = new Layer(rare ? cat.rare : cat.normal);
					if (rare && cfg.rareSparkle) InspectSparkles.burst();
				} else {
					active = null;
				}
			}
		}

		if (blending) {
			blendTime += dt;
			if (outgoing != null) {
				outgoing.time += animDt;
				if (outgoing.finished(cfg)) {
					outgoingStatic = outgoing.pose(cfg);
					spinFrom = outgoing.anim.sampleSpin(1.0f);
					liftFrom = outgoing.anim.sampleLift(1.0f);
					outgoing = null;
				}
			}
			if (blendTime >= blendDuration) {
				blending = false;
				outgoing = null;
				outgoingStatic = null;
			}
		}

		Pose target = active != null ? active.pose(cfg) : Pose.IDENTITY;
		if (active != null) spinAxis = active.anim.spinAxis;
		else if (outgoing != null) spinAxis = outgoing.anim.spinAxis;
		float tpx = active != null ? active.anim.pivotX : (blending ? pivotFrom[0] : pivot[0]);
		float tpy = active != null ? active.anim.pivotY : (blending ? pivotFrom[1] : pivot[1]);
		float tpz = active != null ? active.anim.pivotZ : (blending ? pivotFrom[2] : pivot[2]);

		if (blending) {
			Pose from = outgoing != null ? outgoing.pose(cfg) : outgoingStatic;
			float sFrom = outgoing != null ? outgoing.anim.sampleSpin(outgoing.anim.normalized(outgoing.time, cfg.duration)) : spinFrom;
			float sTo = active != null ? active.anim.sampleSpin(active.anim.normalized(active.time, cfg.duration)) : 0;
			float k = blendTime / blendDuration;
			k = blendEase == Ease.OUT ? easeOutCubic(k) : easeInOutSine(k);
			current = Pose.blend(from, target, k);
			spin = sFrom + Pose.wrap(sTo - sFrom) * k;
			float[] lFrom = outgoing != null ? outgoing.anim.sampleLift(outgoing.anim.normalized(outgoing.time, cfg.duration)) : liftFrom;
			float[] lTo = active != null ? active.anim.sampleLift(active.anim.normalized(active.time, cfg.duration)) : new float[3];
			lift = new float[]{lFrom[0] + (lTo[0] - lFrom[0]) * k, lFrom[1] + (lTo[1] - lFrom[1]) * k, lFrom[2] + (lTo[2] - lFrom[2]) * k};
			pivot[0] = pivotFrom[0] + (tpx - pivotFrom[0]) * k;
			pivot[1] = pivotFrom[1] + (tpy - pivotFrom[1]) * k;
			pivot[2] = pivotFrom[2] + (tpz - pivotFrom[2]) * k;
		} else {
			current = target;
			spin = active != null ? active.anim.sampleSpin(active.anim.normalized(active.time, cfg.duration)) : 0;
			lift = active != null ? active.anim.sampleLift(active.anim.normalized(active.time, cfg.duration)) : new float[3];
			pivot[0] = tpx;
			pivot[1] = tpy;
			pivot[2] = tpz;
		}

		float wTarget = active != null ? 1.0f : 0.0f;
		float tau = active != null ? Math.max(0.05f, cfg.easeIn * 0.5f) : Math.max(0.04f, cfg.interruptFade * 0.45f);
		weight += (wTarget - weight) * (1.0f - (float) Math.exp(-dt / tau));
		if (Math.abs(weight - wTarget) < 0.001f) weight = wTarget;

		updateWiggle(dt);

		if (active != null) armShown = Math.min(1.0f, armShown + dt / ARM_RAISE_TIME);
		else armShown = Math.max(0.0f, armShown - dt / ARM_LOWER_TIME);
	}

	private static void updateWiggle(float dt) {
		float[] target = {current.rx(), current.ry(), current.rz(), current.x(), current.y(), current.z()};
		for (int c = 0; c < 3; c++) {
			float diff = target[c] - lag[c];
			if (Math.abs(diff) > 90.0f) lag[c] += Math.round(diff / 360.0f) * 360.0f;
		}

		int steps = Math.max(1, (int) Math.ceil(dt / (1.0f / 240.0f)));
		float h = dt / steps;

		for (int i = 0; i < steps; i++) {
			for (int c = 0; c < 6; c++) {
				float accel = WIGGLE_STIFFNESS * (target[c] - lag[c]) - WIGGLE_DAMPING * lagVel[c];
				lagVel[c] += accel * h;
				lag[c] += lagVel[c] * h;
			}
		}

		float wx = (lag[0] - target[0]) * WIGGLE_ROTATION - (target[4] - lag[4]) * WIGGLE_FROM_MOVE;
		float wy = (lag[1] - target[1]) * WIGGLE_ROTATION;
		float wz = (lag[2] - target[2]) * WIGGLE_ROTATION + (target[3] - lag[3]) * WIGGLE_FROM_MOVE;
		wiggle = new Pose(0, 0, 0, clampAbs(wx, WIGGLE_MAX), clampAbs(wy, WIGGLE_MAX), clampAbs(wz, WIGGLE_MAX));
	}

	private static float clampAbs(float v, float max) {
		return max * (float) Math.tanh(v / max);
	}

	static float smoothstep(float e0, float e1, float x) {
		float t = (x - e0) / (e1 - e0);
		t = Math.max(0, Math.min(1, t));
		return t * t * (3 - 2 * t);
	}

	static float easeInOutSine(float t) {
		t = Math.max(0, Math.min(1, t));
		return (float) (-(Math.cos(Math.PI * t) - 1) / 2);
	}

	static float easeOutCubic(float t) {
		t = Math.max(0, Math.min(1, t));
		float u = 1 - t;
		return 1 - u * u * u;
	}
}
