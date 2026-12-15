package gg.zuxt.inspect.anim;

public record Pose(float x, float y, float z, float rx, float ry, float rz) {
	public static final Pose IDENTITY = new Pose(0, 0, 0, 0, 0, 0);

	public static Pose of(float x, float y, float z, float rx, float ry, float rz) {
		return new Pose(x, y, z, rx, ry, rz);
	}

	public boolean isIdentity() {
		return Math.abs(x) < 1.0E-5f && Math.abs(y) < 1.0E-5f && Math.abs(z) < 1.0E-5f && Math.abs(wrap(rx)) < 1.0E-3f && Math.abs(wrap(ry)) < 1.0E-3f && Math.abs(wrap(rz)) < 1.0E-3f;
	}

	public Pose add(Pose o) {
		return new Pose(x + o.x, y + o.y, z + o.z, rx + o.rx, ry + o.ry, rz + o.rz);
	}

	public Pose scale(float k) {
		return new Pose(x * k, y * k, z * k, rx * k, ry * k, rz * k);
	}

	public Pose wrapped() {
		return new Pose(x, y, z, wrap(rx), wrap(ry), wrap(rz));
	}

	public static Pose blend(Pose a, Pose b, float t) {
		return new Pose(
				lerp(a.x, b.x, t), lerp(a.y, b.y, t), lerp(a.z, b.z, t),
				angleLerp(a.rx, b.rx, t), angleLerp(a.ry, b.ry, t), angleLerp(a.rz, b.rz, t));
	}

	static float lerp(float a, float b, float t) {
		return a + (b - a) * t;
	}

	static float angleLerp(float a, float b, float t) {
		return a + wrap(b - a) * t;
	}

	public static float wrap(float deg) {
		float d = deg % 360.0f;
		if (d >= 180.0f) d -= 360.0f;
		if (d < -180.0f) d += 360.0f;
		return d;
	}

	float get(int i) {
		return switch (i) {
			case 0 -> x;
			case 1 -> y;
			case 2 -> z;
			case 3 -> rx;
			case 4 -> ry;
			default -> rz;
		};
	}

	static Pose fromArray(float[] v) {
		return new Pose(v[0], v[1], v[2], v[3], v[4], v[5]);
	}
}
