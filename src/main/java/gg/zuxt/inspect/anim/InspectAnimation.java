package gg.zuxt.inspect.anim;

import java.util.ArrayList;
import java.util.List;

public final class InspectAnimation {
	private static final float DRIFT_FRACTION = 0.30f;
	private static final float DRIFT_MAX_POS = 0.035f;
	private static final float DRIFT_MAX_ANGLE = 22.0f;
	private static final float SNAP = 0.15f;
	private static final float MOVE_STRETCH = 0.7f;
	private static final float HOLD_SCALE = 0.8f;
	private static final float SETTLE_FRACTION = 0.11f;
	private static final float SETTLE_MAX_POS = 0.022f;
	private static final float SETTLE_MAX_ANGLE = 7.0f;
	private static final float SETTLE_WEIGHT = 0.012f;
	private static final float SETTLE_REBOUND = 0.45f;
	private static final float SETTLE_OUT = 0.16f;
	private static final float SETTLE_BACK = 0.18f;
	private static final float SETTLE_SECOND = 0.15f;
	private static final float SETTLE_REST_TIME = 0.20f;
	private static final float WINDUP_FRACTION = 0.10f;
	private static final float WINDUP_MAX_POS = 0.020f;
	private static final float WINDUP_MAX_ANGLE = 6.5f;
	private static final float WINDUP_DIP = 0.010f;
	private static final float WINDUP_TIME = 0.18f;
	private static final float DISTANCE_TOWARD_SCALE = 0.3f;
	private static final float DISTANCE_X_SCALE = 0.8f;
	private static final float DISTANCE_Y_SCALE = 0.85f;

	private enum Kind {HOLD, VIA, END}

	private record Beat(Kind kind, float move, float hold, Pose pose, float spin, float[] lift, float spinTime) {}

	private final String id;
	private final List<Beat> beats;
	public final float pivotX, pivotY, pivotZ;
	public final float swayScale;
	public final int spinAxis;
	private final float windRx, windRy, windRz, windTime, launchScale;

	private float cachedDuration = Float.NaN;
	private float cachedDistance = Float.NaN;
	private float[][] spinEvents = new float[0][];
	private float[][] liftEvents = new float[0][];
	private float distance;
	private static volatile float globalDistance = 0.08f;

	public static void setDistance(float value) {
		globalDistance = value;
	}

	private float[] keyTime;
	private Pose[] keyPose;
	private float[][] keyVel;
	private boolean[] segmentIsMove;
	private float total;

	private InspectAnimation(Builder b) {
		this.id = b.id;
		this.beats = List.copyOf(b.beats);
		this.pivotX = b.px;
		this.pivotY = b.py;
		this.pivotZ = b.pz;
		this.swayScale = b.sway;
		this.spinAxis = b.spinAxis;
		this.windRx = b.windRx;
		this.windRy = b.windRy;
		this.windRz = b.windRz;
		this.windTime = b.windTime;
		this.launchScale = b.launchScale;
	}

	public String id() {
		return id;
	}

	public float length(float durationMul) {
		build(durationMul);
		return total;
	}

	public float normalized(float seconds, float durationMul) {
		build(durationMul);
		if (seconds <= 0) return 0;
		return Math.min(1.0f, seconds / total);
	}

	public float[] sampleLift(float u) {
		if (keyTime == null) build(1.0f);

		float sec = Math.max(0, Math.min(1, u)) * total;
		float[] out = new float[3];
		for (float[] ev : liftEvents) {
			if (sec >= ev[1]) {
				out[0] = ev[5];
				out[1] = ev[6];
				out[2] = ev[7];
			} else if (sec > ev[0]) {
				float k = (sec - ev[0]) / (ev[1] - ev[0]);
				k = k * k * (3 - 2 * k);
				for (int c = 0; c < 3; c++) out[c] = ev[2 + c] + (ev[5 + c] - ev[2 + c]) * k;
				break;
			} else {
				break;
			}
		}
		return out;
	}

	public float sampleSpin(float u) {
		if (keyTime == null) build(1.0f);

		float sec = Math.max(0, Math.min(1, u)) * total;
		float deg = 0;
		for (float[] ev : spinEvents) {
			if (sec >= ev[1]) {
				deg += ev[2];
			} else if (sec > ev[0]) {
				float k = (sec - ev[0]) / (ev[1] - ev[0]);
				k = k < 0.5f ? 4 * k * k * k : 1 - (float) Math.pow(-2 * k + 2, 3) / 2;
				deg += ev[2] * k;
			}
		}
		return deg;
	}

	public Pose sample(float u) {
		if (keyTime == null) build(1.0f);

		float sec = Math.max(0, Math.min(1, u)) * total;
		int n = keyTime.length;
		if (sec <= 0) return keyPose[0];
		if (sec >= keyTime[n - 1]) return keyPose[n - 1];

		int i = 0;
		while (i < n - 2 && sec > keyTime[i + 1]) i++;

		float h = keyTime[i + 1] - keyTime[i];
		if (h <= 0) return keyPose[i + 1];

		float s = (sec - keyTime[i]) / h;
		if (segmentIsMove[i]) s = s * (1 + SNAP * (1 - s));

		float s2 = s * s, s3 = s2 * s;
		float h00 = 2 * s3 - 3 * s2 + 1;
		float h10 = s3 - 2 * s2 + s;
		float h01 = -2 * s3 + 3 * s2;
		float h11 = s3 - s2;
		float[] out = new float[6];

		for (int c = 0; c < 6; c++) {
			out[c] = h00 * keyPose[i].get(c) + h10 * h * keyVel[i][c] + h01 * keyPose[i + 1].get(c) + h11 * h * keyVel[i + 1][c];
		}

		return Pose.fromArray(out);
	}

	private void build(float durationMul) {
		float distanceNow = globalDistance;
		if (durationMul == cachedDuration && distanceNow == cachedDistance) return;
		cachedDuration = durationMul;
		cachedDistance = distanceNow;
		distance = distanceNow;

		List<Float> times = new ArrayList<>();
		List<Pose> poses = new ArrayList<>();
		List<float[]> vels = new ArrayList<>();
		List<Boolean> isVia = new ArrayList<>();
		List<Boolean> moves = new ArrayList<>();
		List<float[]> spins = new ArrayList<>();
		List<float[]> lifts = new ArrayList<>();
		float[] liftAt = new float[3];

		float t = 0;
		times.add(0f);
		poses.add(Pose.IDENTITY);
		vels.add(new float[6]);
		isVia.add(false);

		if (!beats.isEmpty()) {
			Pose first = poseOf(0);
			float[] wind = new float[6];
			for (int c = 0; c < 6; c++) {
				float lim = c < 3 ? WINDUP_MAX_POS : WINDUP_MAX_ANGLE;
				wind[c] = Math.max(-lim, Math.min(lim, -first.get(c) * WINDUP_FRACTION));
			}

			wind[1] -= WINDUP_DIP;
			wind[3] += windRx;
			wind[4] += windRy;
			wind[5] += windRz;
			t += windTime;

			times.add(t);
			poses.add(Pose.fromArray(wind));
			vels.add(new float[6]);
			isVia.add(false);
			moves.add(false);
		}

		for (int i = 0; i < beats.size(); i++) {
			Beat b = beats.get(i);
			if (b.kind == Kind.END) {
				Pose from = poses.getLast();
				float[] over = new float[6];
				for (int c = 0; c < 6; c++) {
					float lim = c < 3 ? SETTLE_MAX_POS : SETTLE_MAX_ANGLE;
					over[c] = Math.max(-lim, Math.min(lim, (b.pose.get(c) - from.get(c)) * SETTLE_FRACTION));
				}

				over[1] -= SETTLE_WEIGHT;
				float[] back = new float[6];
				for (int c = 0; c < 6; c++) back[c] = -over[c] * SETTLE_REBOUND;

				t += stretch(b.move, false);
				times.add(t);
				poses.add(b.pose.add(Pose.fromArray(over)));
				vels.add(new float[6]);
				isVia.add(false);
				moves.add(true);

				t += SETTLE_OUT;
				times.add(t);
				poses.add(b.pose.add(Pose.fromArray(back)));
				vels.add(new float[6]);
				isVia.add(false);
				moves.add(false);

				t += SETTLE_BACK;
				times.add(t);
				poses.add(b.pose.add(Pose.fromArray(over).scale(SETTLE_SECOND)));
				vels.add(new float[6]);
				isVia.add(false);
				moves.add(false);

				t += SETTLE_REST_TIME;
				times.add(t);
				poses.add(b.pose);
				vels.add(new float[6]);
				isVia.add(false);
				moves.add(false);

				continue;
			}

			Pose bp = poseOf(i);
			float moveStart = t;
			t += stretch(b.move, b.kind == Kind.VIA) * (i == 0 ? launchScale : 1.0f);

			if (b.lift != null) {
				lifts.add(new float[]{moveStart, t, liftAt[0], liftAt[1], liftAt[2], b.lift[0], b.lift[1], b.lift[2]});
				liftAt = b.lift.clone();
			}

			if (b.spin != 0) {
				float spinEnd = b.spinTime > 0 ? moveStart + b.spinTime
						: t + (b.kind == Kind.HOLD && b.hold > 0 ? b.hold * HOLD_SCALE * durationMul : 0);
				spins.add(new float[]{moveStart, spinEnd, b.spin});
			}

			times.add(t);
			poses.add(bp);
			moves.add(true);

			if (b.kind == Kind.VIA) {
				vels.add(new float[6]);
				isVia.add(true);
				continue;
			}

			isVia.add(false);
			if (b.kind == Kind.END || b.hold <= 0) {
				vels.add(new float[6]);
				continue;
			}

			Pose next = i + 1 < beats.size() ? poseOf(i + 1) : Pose.IDENTITY;
			float hold = b.hold * HOLD_SCALE * durationMul;
			float[] drift = new float[6];

			for (int c = 0; c < 6; c++) {
				float lim = c < 3 ? DRIFT_MAX_POS : DRIFT_MAX_ANGLE;
				drift[c] = Math.max(-lim, Math.min(lim, (next.get(c) - bp.get(c)) * DRIFT_FRACTION));
			}

			float[] v = new float[6];
			for (int c = 0; c < 6; c++) v[c] = drift[c] / hold;
			vels.add(v);
			t += hold;
			times.add(t);
			poses.add(bp.add(Pose.fromArray(drift)));
			vels.add(v.clone());
			isVia.add(false);
			moves.add(false);
		}

		int n = times.size();
		keyTime = new float[n];
		keyPose = poses.toArray(new Pose[0]);
		keyVel = vels.toArray(new float[0][]);
		segmentIsMove = new boolean[n - 1];

		for (int i = 0; i < n; i++) keyTime[i] = times.get(i);
		for (int i = 0; i < n - 1; i++) segmentIsMove[i] = moves.get(i);
		for (int i = 1; i < n - 1; i++) {
			if (!isVia.get(i)) continue;
			float dt = keyTime[i + 1] - keyTime[i - 1];
			for (int c = 0; c < 6; c++) {
				keyVel[i][c] = (keyPose[i + 1].get(c) - keyPose[i - 1].get(c)) / dt;
			}
		}

		total = keyTime[n - 1];
		spinEvents = spins.toArray(new float[0][]);
		liftEvents = lifts.toArray(new float[0][]);
	}

	private Pose poseOf(int i) {
		Beat b = beats.get(i);
		if (b.kind == Kind.END) return b.pose;

		Pose p = b.pose;
		float z = p.z() > 0 ? p.z() * DISTANCE_TOWARD_SCALE : p.z();
		return new Pose(p.x() * DISTANCE_X_SCALE, p.y() * DISTANCE_Y_SCALE, z - distance, p.rx(), p.ry(), p.rz());
	}

	private static float stretch(float move, boolean via) {
		float k = MOVE_STRETCH * Math.min(1.0f, move / 0.2f);
		return move * (1.0f + (via ? k * 0.25f : k));
	}

	public static Builder builder(String id) {
		return new Builder(id);
	}

	public static final class Builder {
		private final String id;
		private final List<Beat> beats = new ArrayList<>();
		private float px, py, pz;
		private float sway = 1.0f;
		private int spinAxis = 0;
		private float windRx, windRy, windRz;
		private float windTime = WINDUP_TIME;
		private float launchScale = 1.0f;

		private Builder(String id) {
			this.id = id;
		}

		public Builder pivot(float x, float y, float z) {
			this.px = x;
			this.py = y;
			this.pz = z;
			return this;
		}

		public Builder windup(float rx, float ry, float rz, float seconds, float launch) {
			this.windRx = rx;
			this.windRy = ry;
			this.windRz = rz;
			this.windTime = seconds;
			this.launchScale = launch;
			return this;
		}

		public Builder spinAxis(int axis) {
			this.spinAxis = axis;
			return this;
		}

		public Builder sway(float k) {
			this.sway = k;
			return this;
		}

		public Builder hold(float move, float hold, float x, float y, float z, float rx, float ry, float rz) {
			beats.add(new Beat(Kind.HOLD, move, hold, new Pose(x, y, z, rx, ry, rz), 0, null, 0));
			return this;
		}

		public Builder twirl(float move, float hold, float x, float y, float z, float rx, float ry, float rz, float degrees) {
			beats.add(new Beat(Kind.HOLD, move, hold, new Pose(x, y, z, rx, ry, rz), degrees, null, 0));
			return this;
		}

		public Builder lift(float x, float y, float z) {
			Beat last = beats.getLast();
			beats.set(beats.size() - 1, new Beat(last.kind, last.move, last.hold, last.pose, last.spin, new float[]{x, y, z}, last.spinTime));
			return this;
		}

		public Builder spinLength(float seconds) {
			Beat last = beats.getLast();
			beats.set(beats.size() - 1, new Beat(last.kind, last.move, last.hold, last.pose, last.spin, last.lift, seconds));
			return this;
		}

		public Builder via(float move, float x, float y, float z, float rx, float ry, float rz) {
			beats.add(new Beat(Kind.VIA, move, 0, new Pose(x, y, z, rx, ry, rz), 0, null, 0));
			return this;
		}

		public InspectAnimation end(float move) {
			beats.add(new Beat(Kind.END, move, 0, Pose.IDENTITY, 0, null, 0));
			if (beats.size() < 2) throw new IllegalStateException("Animation " + id + " needs at least one beat");
			return new InspectAnimation(this);
		}
	}
}
