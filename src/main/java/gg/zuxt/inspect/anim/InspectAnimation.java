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
		int n = times.length;
		float in = times[1];
		float mid = times[n - 2] - times[1];
		float out = 1.0f - times[n - 2];
		return baseSeconds * (in + mid * durationMul + out);
	}

	public float normalized(float seconds, float durationMul) {
		int n = times.length;
		float a = times[1];
		float b = times[n - 2];
		float inS = a * baseSeconds;
		float midS = (b - a) * baseSeconds * durationMul;
		float outS = (1.0f - b) * baseSeconds;
		if (seconds <= 0) return 0;
		if (seconds < inS) return seconds / inS * a;
		if (seconds < inS + midS) return a + (seconds - inS) / midS * (b - a);
		float k = outS <= 0 ? 1 : Math.min(1.0f, (seconds - inS - midS) / outS);
		return b + k * (1.0f - b);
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

	private record Key(float t, Pose pose) {}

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
