package gg.zuxt.inspect.anim;

public final class Animations {
	private Animations() {}

	public static final InspectAnimation GLOBAL = InspectAnimation.builder("global", 3.48f)
			.key(0.18f, -0.17f, 0.06f, 0.07f, -9, 24, 11)
			.key(0.44f, -0.22f, 0.08f, 0.10f, -8, 54, 17)
			.key(0.56f, -0.22f, 0.085f, 0.10f, -9, 50, 16)
			.key(0.74f, -0.20f, 0.06f, 0.08f, 4, -22, 8)
			.key(0.90f, -0.06f, 0.01f, 0.02f, 1, -5, 2)
			.end();

	public static final InspectAnimation GLOBAL_RARE = InspectAnimation.builder("global_rare", 4.35f)
			.key(0.12f, -0.06f, -0.06f, 0.00f, 10, 0, -4)
			.key(0.30f, -0.12f, 0.30f, 0.03f, -190, 8, 8).pace(0.75f)
			.key(0.44f, -0.14f, 0.09f, 0.05f, -366, 12, 6).pace(0.75f)
			.key(0.51f, -0.15f, 0.04f, 0.05f, -356, 14, 6).pace(0.9f)
			.key(0.70f, -0.19f, 0.07f, 0.08f, -368, 42, 12)
			.key(0.88f, -0.05f, 0.01f, 0.02f, -361, 6, 2)
			.end(-360, 0, 0);

	public static final InspectAnimation MELEE = InspectAnimation.builder("melee", 4.64f)
			.key(0.14f, -0.16f, 0.06f, 0.06f, -6, 18, 28)
			.key(0.32f, -0.24f, 0.10f, 0.10f, -14, 34, 46)
			.key(0.45f, -0.25f, 0.11f, 0.10f, -16, 40, 48)
			.key(0.61f, -0.22f, 0.09f, 0.09f, -10, 160, 40)
			.key(0.73f, -0.21f, 0.08f, 0.08f, -8, 172, 36)
			.key(0.87f, -0.08f, 0.02f, 0.03f, -2, 58, 10)
			.end();

	public static final InspectAnimation MELEE_RARE = InspectAnimation.builder("melee_rare", 4.93f)
			.key(0.10f, -0.05f, -0.06f, 0.00f, 8, 0, -12)
			.key(0.22f, -0.14f, 0.06f, 0.04f, -10, 10, 200).pace(0.7f)
			.key(0.33f, -0.18f, 0.10f, 0.06f, -14, 20, 382).pace(0.7f)
			.key(0.41f, -0.20f, 0.10f, 0.08f, -14, 30, 402).pace(0.9f)
			.key(0.62f, -0.22f, 0.12f, 0.13f, -22, 62, 410)
			.key(0.77f, -0.18f, 0.08f, 0.08f, -10, 22, 394)
			.key(0.90f, -0.05f, 0.01f, 0.02f, -2, 4, 364)
			.end(0, 0, 360);

	public static final InspectAnimation SPEAR = InspectAnimation.builder("spear", 5.51f)
			.pivot(0.0f, -0.06f, 0.06f).sway(1.35f)
			.key(0.16f, -0.09f, 0.04f, -0.02f, -4, -8, 20)
			.key(0.36f, -0.15f, 0.06f, -0.04f, -12, -18, 58)
			.key(0.42f, -0.155f, 0.065f, -0.045f, -12, -19, 62)
			.key(0.51f, -0.16f, 0.07f, -0.05f, -14, -20, 60)
			.key(0.67f, -0.12f, 0.10f, -0.06f, -26, 10, 28)
			.key(0.79f, -0.10f, 0.09f, -0.05f, -28, 14, 24)
			.key(0.91f, -0.03f, 0.02f, -0.01f, -6, 4, 5)
			.end();

	public static final InspectAnimation SPEAR_RARE = InspectAnimation.builder("spear_rare", 5.8f)
			.pivot(0.0f, -0.04f, 0.04f).sway(1.2f)
			.key(0.12f, -0.06f, -0.04f, 0.00f, 6, 0, -12)
			.key(0.40f, -0.14f, 0.04f, -0.04f, -8, -10, 190).pace(0.9f)
			.key(0.58f, -0.16f, 0.06f, -0.05f, -10, -14, 372).pace(0.9f)
			.key(0.67f, -0.12f, 0.03f, -0.02f, -6, -6, 360)
			.key(0.75f, -0.05f, 0.01f, -0.18f, -2, 0, 360).pace(0.6f)
			.key(0.83f, -0.06f, 0.01f, -0.04f, -2, 0, 360).pace(0.8f)
			.end(0, 0, 360);

	public static final InspectAnimation RANGED = InspectAnimation.builder("ranged", 4.35f)
			.key(0.15f, -0.18f, 0.06f, 0.04f, -6, -25, 8)
			.key(0.35f, -0.22f, 0.08f, 0.06f, -10, -60, 12)
			.key(0.46f, -0.22f, 0.08f, 0.07f, -10, -64, 12)
			.key(0.62f, -0.20f, 0.10f, 0.10f, -18, 30, 4)
			.key(0.74f, -0.19f, 0.10f, 0.11f, -20, 34, 4)
			.key(0.88f, -0.06f, 0.03f, 0.03f, -4, 8, 1)
			.end();

	public static final InspectAnimation RANGED_RARE = InspectAnimation.builder("ranged_rare", 4.64f)
			.key(0.12f, -0.08f, -0.04f, 0.00f, 6, 0, -6)
			.key(0.30f, -0.16f, 0.12f, 0.02f, -6, 200, 4).pace(0.7f)
			.key(0.42f, -0.18f, 0.10f, 0.04f, -8, 372, 6).pace(0.7f)
			.key(0.50f, -0.18f, 0.08f, 0.05f, -8, 360, 6).pace(0.9f)
			.key(0.70f, -0.20f, 0.10f, 0.09f, -16, 396, 8)
			.key(0.87f, -0.06f, 0.02f, 0.02f, -2, 366, 2)
			.end(0, 360, 0);

	public static final InspectAnimation TOOL = InspectAnimation.builder("tool", 4.06f)
			.key(0.16f, -0.16f, 0.06f, 0.05f, -8, 22, 18)
			.key(0.36f, -0.20f, 0.08f, 0.08f, -14, 50, 24)
			.key(0.47f, -0.20f, 0.05f, 0.08f, -3, 48, 22).pace(0.6f)
			.key(0.53f, -0.20f, 0.09f, 0.08f, -16, 50, 24).pace(0.6f)
			.key(0.71f, -0.18f, 0.07f, 0.07f, -10, -30, 16)
			.key(0.88f, -0.05f, 0.02f, 0.02f, -2, -6, 3)
			.end();

	public static final InspectAnimation TOOL_RARE = InspectAnimation.builder("tool_rare", 4.35f)
			.key(0.12f, -0.06f, -0.06f, 0.00f, 10, 0, 0)
			.key(0.30f, -0.12f, 0.32f, 0.02f, -180, 10, 6).pace(0.75f)
			.key(0.44f, -0.14f, 0.10f, 0.04f, -365, 14, 8).pace(0.75f)
			.key(0.52f, -0.15f, 0.03f, 0.04f, -354, 16, 8).pace(0.9f)
			.key(0.70f, -0.18f, 0.08f, 0.07f, -370, 40, 14)
			.key(0.88f, -0.05f, 0.02f, 0.02f, -362, 6, 2)
			.end(-360, 0, 0);

	public static final InspectAnimation CONSUMABLE = InspectAnimation.builder("consumable", 3.77f)
			.key(0.18f, -0.20f, 0.12f, 0.08f, -6, 20, 6)
			.key(0.36f, -0.22f, 0.14f, 0.10f, -4, -25, 4)
			.key(0.46f, -0.22f, 0.14f, 0.10f, -4, -25, 10)
			.key(0.52f, -0.22f, 0.14f, 0.10f, -4, -22, -6).pace(0.8f)
			.key(0.58f, -0.22f, 0.14f, 0.10f, -4, -20, 7).pace(0.8f)
			.key(0.64f, -0.22f, 0.14f, 0.10f, -4, -18, -2).pace(0.8f)
			.key(0.73f, -0.20f, 0.12f, 0.09f, -4, 15, 2)
			.key(0.88f, -0.06f, 0.03f, 0.02f, -1, 4, 0)
			.end();

	public static final InspectAnimation CONSUMABLE_RARE = InspectAnimation.builder("consumable_rare", 4.64f)
			.key(0.10f, -0.06f, -0.05f, 0.00f, 6, 0, 0)
			.key(0.28f, -0.14f, 0.34f, 0.02f, -20, 180, 10).pace(0.75f)
			.key(0.42f, -0.16f, 0.12f, 0.04f, -8, 365, 4).pace(0.75f)
			.key(0.48f, -0.16f, 0.07f, 0.04f, -6, 358, 2).pace(0.9f)
			.key(0.66f, -0.28f, 0.10f, 0.22f, -10, 372, 6)
			.key(0.74f, -0.28f, 0.11f, 0.23f, -12, 370, 4)
			.key(0.90f, -0.06f, 0.02f, 0.03f, -2, 362, 1)
			.end(0, 360, 0);

	public static final InspectAnimation BLOCK = InspectAnimation.builder("block", 4.06f)
			.key(0.16f, -0.18f, 0.08f, 0.05f, -6, 20, 4)
			.key(0.36f, -0.20f, 0.10f, 0.06f, -8, 95, 4)
			.key(0.46f, -0.20f, 0.10f, 0.06f, -8, 98, 4)
			.key(0.64f, -0.20f, 0.12f, 0.07f, -75, 100, 4)
			.key(0.74f, -0.20f, 0.12f, 0.07f, -80, 102, 4)
			.key(0.90f, -0.05f, 0.02f, 0.02f, -12, 20, 1)
			.end();

	public static final InspectAnimation BLOCK_RARE = InspectAnimation.builder("block_rare", 4.35f)
			.key(0.10f, -0.06f, -0.05f, 0.00f, 6, 0, 0)
			.key(0.25f, -0.14f, 0.28f, 0.03f, -90, 90, 0).pace(0.8f)
			.key(0.38f, -0.15f, 0.03f, 0.04f, -180, 180, 0).pace(0.8f)
			.key(0.53f, -0.15f, 0.28f, 0.04f, -270, 270, 0).pace(0.8f)
			.key(0.66f, -0.16f, 0.04f, 0.05f, -360, 360, 0).pace(0.8f)
			.key(0.74f, -0.17f, 0.07f, 0.06f, -362, 368, 2)
			.key(0.90f, -0.05f, 0.02f, 0.02f, -360, 362, 0)
			.end(-360, 360, 0);

	public static final InspectAnimation SHIELD = InspectAnimation.builder("shield", 4.06f)
			.key(0.18f, -0.22f, 0.06f, 0.02f, -4, -35, 4)
			.key(0.36f, -0.26f, 0.08f, 0.04f, -6, -50, 2)
			.key(0.42f, -0.26f, 0.08f, 0.07f, -6, -50, 2).pace(0.6f)
			.key(0.46f, -0.26f, 0.08f, 0.04f, -6, -50, 2).pace(0.6f)
			.key(0.50f, -0.26f, 0.08f, 0.07f, -6, -50, 2).pace(0.6f)
			.key(0.55f, -0.26f, 0.08f, 0.04f, -6, -50, 2).pace(0.6f)
			.key(0.73f, -0.20f, 0.06f, 0.04f, -4, 20, 4)
			.key(0.90f, -0.05f, 0.02f, 0.01f, -1, 4, 1)
			.end();

	public static final InspectAnimation SHIELD_RARE = InspectAnimation.builder("shield_rare", 4.35f)
			.key(0.12f, -0.10f, 0.00f, 0.00f, 2, -20, -10)
			.key(0.30f, -0.20f, 0.08f, 0.04f, -4, -40, 160).pace(0.8f)
			.key(0.50f, -0.22f, 0.10f, 0.05f, -6, -45, 360).pace(0.8f)
			.key(0.62f, -0.22f, 0.10f, 0.05f, -6, -45, 372)
			.key(0.74f, -0.20f, 0.08f, 0.04f, -4, -30, 362)
			.key(0.90f, -0.05f, 0.02f, 0.01f, -1, -4, 360)
			.end(0, 0, 360);

	public static final InspectAnimation HAND = InspectAnimation.builder("hand", 3.48f)
			.pivot(0.08f, -0.08f, 0.0f)
			.key(0.18f, -0.14f, 0.10f, 0.06f, -10, 15, 20)
			.key(0.40f, -0.16f, 0.12f, 0.08f, -12, 25, 35)
			.key(0.50f, -0.16f, 0.12f, 0.08f, -12, 26, 36)
			.key(0.66f, -0.16f, 0.12f, 0.08f, -8, -40, 64)
			.key(0.82f, -0.06f, 0.04f, 0.03f, -2, -8, 15)
			.end();

	public static final InspectAnimation HAND_RARE = InspectAnimation.builder("hand_rare", 3.77f)
			.pivot(0.08f, -0.08f, 0.0f)
			.key(0.16f, -0.12f, 0.12f, 0.04f, -14, 10, 20)
			.key(0.28f, -0.12f, 0.14f, 0.04f, -14, 10, 38).pace(0.8f)
			.key(0.40f, -0.12f, 0.14f, 0.04f, -14, 10, 12).pace(0.8f)
			.key(0.52f, -0.12f, 0.14f, 0.04f, -14, 10, 38).pace(0.8f)
			.key(0.64f, -0.12f, 0.14f, 0.04f, -14, 10, 14).pace(0.8f)
			.key(0.84f, -0.04f, 0.03f, 0.01f, -3, 2, 6)
			.end();
}
