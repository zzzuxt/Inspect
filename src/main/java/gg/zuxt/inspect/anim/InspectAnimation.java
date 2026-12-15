package gg.zuxt.inspect.anim;

import java.util.ArrayList;
import java.util.List;

public final class InspectAnimation {
	private final String id;
	private final float baseSeconds;
	private final float[] times;
	private final Pose[] poses;
	private final float[][] tangents;
	public final float pivotX, pivotY, pivotZ;
	public final float swayScale;
	private final float[] pace;

	private static final float RAISE_PACE = 0.62f;
	private static final float MIDDLE_PACE = 1.35f;
	private static final float RETURN_PACE = 0.85f;
	private static final int TABLE = 512;

	private float cachedDuration = Float.NaN;
	private final float[] timeTable = new float[TABLE + 1];

	private InspectAnimation(Builder b) {
		this.id = b.id;
		this.baseSeconds = b.seconds;
		int n = b.keys.size();
		this.times = new float[n];
		this.poses = new Pose[n];
		for (int i = 0; i < n; i++) {
			times[i] = b.keys.get(i).t;
			poses[i] = b.keys.get(i).pose;
		}
		this.pivotX = b.px;
		this.pivotY = b.py;
		this.pivotZ = b.pz;
		this.swayScale = b.sway;
		this.pace = new float[n - 1];
		for (int i = 0; i < n - 1; i++) {
			Float custom = b.keys.get(i + 1).pace;
			if (custom != null) pace[i] = custom;
			else if (i == 0) pace[i] = RAISE_PACE;
			else if (i == n - 2) pace[i] = RETURN_PACE;
			else pace[i] = MIDDLE_PACE;
		}
		this.tangents = new float[n][6];
		for (int i = 1; i < n - 1; i++) {
			float dt = times[i + 1] - times[i - 1];
			for (int c = 0; c < 6; c++) {
				tangents[i][c] = (poses[i + 1].get(c) - poses[i - 1].get(c)) / dt;
			}
		}
	}

	public String id() {
		return id;
	}

	public float length(float durationMul) {
		buildTable(durationMul);
		return timeTable[TABLE];
	}

	public float normalized(float seconds, float durationMul) {
		buildTable(durationMul);
		if (seconds <= 0) return 0;
		if (seconds >= timeTable[TABLE]) return 1;
		int lo = 0, hi = TABLE;
		while (hi - lo > 1) {
			int mid = (lo + hi) >>> 1;
			if (timeTable[mid] <= seconds) lo = mid;
			else hi = mid;
		}
		float span = timeTable[hi] - timeTable[lo];
		float f = span <= 0 ? 0 : (seconds - timeTable[lo]) / span;
		return (lo + f) / TABLE;
	}

	private float paceAt(float u, float durationMul) {
		int segs = pace.length;
		float sum = 0;
		for (int j = 0; j < segs; j++) {
			float lower = j == 0 ? 1 : edge(j, u);
			float upper = j == segs - 1 ? 0 : edge(j + 1, u);
			float w = lower - upper;
			if (w <= 0) continue;
			float p = pace[j];
			if (j != 0 && j != segs - 1) p *= durationMul;
			sum += p * w;
		}
		return sum;
	}

	private float edge(int k, float u) {
		float half = Math.min(0.05f, 0.5f * Math.min(times[k] - times[k - 1], times[k + 1] - times[k]));
		float t = (u - (times[k] - half)) / (2 * half);
		t = Math.max(0, Math.min(1, t));
		return t * t * (3 - 2 * t);
	}

	private void buildTable(float durationMul) {
		if (durationMul == cachedDuration) return;
		cachedDuration = durationMul;
		timeTable[0] = 0;
		float prev = paceAt(0, durationMul);
		for (int i = 1; i <= TABLE; i++) {
			float u = (float) i / TABLE;
			float cur = paceAt(u, durationMul);
			timeTable[i] = timeTable[i - 1] + (prev + cur) * 0.5f / TABLE * baseSeconds;
			prev = cur;
		}
	}

	public Pose sample(float u) {
		int n = times.length;
		if (u <= times[0]) return poses[0];
		if (u >= times[n - 1]) return poses[n - 1];
		int i = 0;
		while (i < n - 2 && u > times[i + 1]) i++;
		float t0 = times[i], t1 = times[i + 1];
		float h = t1 - t0;
		float s = (u - t0) / h;
		float s2 = s * s, s3 = s2 * s;
		float h00 = 2 * s3 - 3 * s2 + 1;
		float h10 = s3 - 2 * s2 + s;
		float h01 = -2 * s3 + 3 * s2;
		float h11 = s3 - s2;
		float[] out = new float[6];
		for (int c = 0; c < 6; c++) {
			out[c] = h00 * poses[i].get(c) + h10 * h * tangents[i][c]
					+ h01 * poses[i + 1].get(c) + h11 * h * tangents[i + 1][c];
		}
		return Pose.fromArray(out);
	}

	public static Builder builder(String id, float seconds) {
		return new Builder(id, seconds);
	}

	private static final class Key {
		final float t;
		final Pose pose;
		Float pace;

		Key(float t, Pose pose) {
			this.t = t;
			this.pose = pose;
		}
	}

	public static final class Builder {
		private final String id;
		private final float seconds;
		private final List<Key> keys = new ArrayList<>();
		private float px, py, pz;
		private float sway = 1.0f;

		private Builder(String id, float seconds) {
			this.id = id;
			this.seconds = seconds;
			keys.add(new Key(0, Pose.IDENTITY));
		}

		public Builder pivot(float x, float y, float z) {
			this.px = x;
			this.py = y;
			this.pz = z;
			return this;
		}

		public Builder sway(float k) {
			this.sway = k;
			return this;
		}

		public Builder key(float t, float x, float y, float z, float rx, float ry, float rz) {
			keys.add(new Key(t, new Pose(x, y, z, rx, ry, rz)));
			return this;
		}

		public Builder pace(float p) {
			keys.get(keys.size() - 1).pace = p;
			return this;
		}

		public InspectAnimation end(float rx, float ry, float rz) {
			keys.add(new Key(1.0f, new Pose(0, 0, 0, rx, ry, rz)));
			if (keys.size() < 3) throw new IllegalStateException("Animation " + id + " needs at least one keyframe");
			return new InspectAnimation(this);
		}

		public InspectAnimation end() {
			return end(0, 0, 0);
		}
	}
}
