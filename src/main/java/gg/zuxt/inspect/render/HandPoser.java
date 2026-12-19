package gg.zuxt.inspect.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import gg.zuxt.inspect.InspectController;
import gg.zuxt.inspect.anim.ArmPosition;
import gg.zuxt.inspect.anim.ItemCategory;
import gg.zuxt.inspect.anim.Pose;
import gg.zuxt.inspect.config.InspectConfig;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

/**
 * Poses the held item (and draws the arm holding it) while inspecting.
 * <p>
 * Called by each version's first-person hand renderer mixin, right after it pushes the pose for one
 * hand. The renderer itself changed a lot between versions, so the mixin passes in what this needs
 * ({@link Player}) and the vanilla methods it has to call ({@link Renderer}).
 */
public final class HandPoser {
	private static final float HAND_X = 0.56f, HAND_Y = -0.52f, HAND_Z = -0.72f;
	private static final float ARM_SCALE = 0.92f;
	private static final float ARM_AXIS_X = 0.369f, ARM_AXIS_Y = 0.541f, ARM_AXIS_Z = -0.756f;
	private static final float SPARKLE_X = 0.63f, SPARKLE_Y = -0.32f, SPARKLE_Z = -0.65f;
	private static final float SHOULDER_X = 0.479f, SHOULDER_Y = -0.844f, SHOULDER_Z = -0.528f;
	private static final float SHOULDER_ANCHOR = 0.7f;

	private HandPoser() {}

	/** What the pose depends on from the player being rendered. */
	public record Player(HumanoidArm mainArm, boolean invisible, boolean scoping, boolean usingItem, InteractionHand usedItemHand) {}

	/**
	 * The renderer's own methods, which have different names and parameters on each version.
	 * Each version's mixin implements this on the renderer itself (hence the {@code inspect$} names,
	 * so they never clash with vanilla's).
	 */
	public interface Renderer {
		void inspect$applyItemArmTransform(PoseStack poseStack, HumanoidArm arm, float inverseArmHeight);

		/** Applies the vanilla attack swing (whack, stab...) for this hand, if any. */
		void inspect$applySwing(PoseStack poseStack, InteractionHand hand, HumanoidArm arm, float attack);

		/** Draws the player's bare arm at the current pose. */
		void inspect$renderArm(PoseStack poseStack, InteractionHand hand, HumanoidArm arm);
	}

	/** PoseStack's quaternion rotation is mulPose up to 26.2 and rotate from 26.3; rotateAround exists in both. */
	private static void rotate(PoseStack poseStack, Quaternionfc rotation) {
		poseStack.rotateAround(rotation, 0.0f, 0.0f, 0.0f);
	}

	public static void apply(Renderer renderer, Player player, InteractionHand hand, float attack, ItemStack itemStack, float inverseArmHeight, PoseStack poseStack) {
		InspectConfig cfg = InspectConfig.get();
		if (!cfg.enabled) return;

		HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.mainArm() : player.mainArm().getOpposite();
		float side = arm == HumanoidArm.RIGHT ? 1.0f : -1.0f;
		float w = InspectController.weight();

		if (hand != InteractionHand.MAIN_HAND) {
			if (cfg.lowerOffhand && w > 0.001f) {
				float k = w * w * (3 - 2 * w);
				poseStack.translate(side * 0.06f * k, -0.45f * k, 0.05f * k);
				rotate(poseStack, Axis.XP.rotationDegrees(-12.0f * k));
			}
			return;
		}

		Matrix4f base = new Matrix4f(poseStack.last().pose());
		Pose p = InspectController.pose();
		if (!p.isIdentity()) {
			float px = side * (HAND_X + InspectController.pivotX());
			float py = HAND_Y + InspectController.pivotY();
			float pz = HAND_Z + InspectController.pivotZ();
			poseStack.translate(px + side * p.x(), py + p.y(), pz + p.z());
			rotate(poseStack, Axis.YP.rotationDegrees(side * p.ry()));
			rotate(poseStack, Axis.XP.rotationDegrees(p.rx()));
			rotate(poseStack, Axis.ZP.rotationDegrees(side * p.rz()));
			poseStack.translate(-px, -py, -pz);
		}

		Matrix4f inspected = new Matrix4f(poseStack.last().pose());

		ArmPosition grip = itemStack.isEmpty() ? ArmPosition.NONE : ArmPosition.of(itemStack);
		Pose wiggle = InspectController.wiggle();
		float spin = InspectController.itemSpin();
		boolean spinning = Math.abs(Pose.wrap(spin)) > 0.01f;

		float[] lift = InspectController.itemLift();
		boolean lifted = Math.abs(lift[0]) + Math.abs(lift[1]) + Math.abs(lift[2]) > 1.0E-4f;
		if (!itemStack.isEmpty() && lifted) {
			Matrix4f handToCamera = new Matrix4f(base).invert().mul(inspected);
			Vector3f d = new Matrix4f(handToCamera).invert().transformDirection(side * lift[0], lift[1], lift[2], new Vector3f());
			poseStack.translate(d.x, d.y, d.z);
		}

		if (!itemStack.isEmpty() && (spinning || !wiggle.isIdentity())) {
			float gx = grip == ArmPosition.NONE ? side * HAND_X : side * grip.gx;
			float gy = (grip == ArmPosition.NONE ? HAND_Y : grip.gy) - 0.6f * inverseArmHeight;
			float gz = grip == ArmPosition.NONE ? HAND_Z : grip.gz;
			poseStack.translate(gx, gy, gz);
			if (spinning) {
				switch (InspectController.itemSpinAxis()) {
					case 1 -> rotate(poseStack, Axis.YP.rotationDegrees(side * spin));
					case 2 -> rotate(poseStack, Axis.ZP.rotationDegrees(side * spin));
					default -> rotate(poseStack, Axis.XP.rotationDegrees(spin));
				}
			}
			rotate(poseStack, Axis.YP.rotationDegrees(side * wiggle.ry()));
			rotate(poseStack, Axis.XP.rotationDegrees(wiggle.rx()));
			rotate(poseStack, Axis.ZP.rotationDegrees(side * wiggle.rz()));
			poseStack.translate(-gx, -gy, -gz);
		}

		if (w > 0.001f && attack < 0.001f && itemStack.is(Items.CROSSBOW) && CrossbowItem.isCharged(itemStack)) {
			// Vanilla pulls a loaded crossbow toward the middle of the screen. Undo that while inspecting,
			// so it is inspected from the same spot as an unloaded one, easing in and out with the inspect.
			float k = w * w * (3 - 2 * w);
			float ax = side * HAND_X, ay = HAND_Y - 0.6f * inverseArmHeight, az = HAND_Z;
			poseStack.translate(ax, ay, az);
			rotate(poseStack, Axis.YP.rotationDegrees(-side * 10.0f * k));
			poseStack.translate(side * 0.641864f * k, 0, 0);
			poseStack.translate(-ax, -ay, -az);
		}

		InspectSparkles.setAnchor(poseStack.last().pose(), side * SPARKLE_X, SPARKLE_Y - 0.6f * inverseArmHeight, SPARKLE_Z);
		InspectEffects.track(poseStack.last().pose(), side, inverseArmHeight, ItemCategory.classify(itemStack));

		if (cfg.armMode == InspectConfig.ArmMode.OFF || itemStack.isEmpty()) return;
		if (player.invisible() || player.scoping()) return;
		if (player.usingItem() && player.usedItemHand() == hand) return;
		if (grip == ArmPosition.NONE) return;

		float lowered = 0;
		if (cfg.armMode != InspectConfig.ArmMode.ALWAYS) {
			float shown = InspectController.armShown();
			if (shown <= 0.0f) return;
			lowered = 1.0f - shown * shown * (3 - 2 * shown);
		}

		Matrix4f current = new Matrix4f(poseStack.last().pose());
		poseStack.pushPose();
		if (lowered > 0) {
			poseStack.translate(side * 0.05f * lowered, -1.05f * lowered, 0.06f * lowered);
		}

		renderer.inspect$applyItemArmTransform(poseStack, arm, inverseArmHeight);
		renderer.inspect$applySwing(poseStack, hand, arm, attack);

		poseStack.translate(-side * HAND_X, -HAND_Y, -HAND_Z);
		poseStack.translate(side * grip.gx, grip.gy, grip.gz);
		rotate(poseStack, new Quaternionf(grip.qx, side * grip.qy, side * grip.qz, grip.qw));
		poseStack.translate(side * grip.ox, grip.oy, grip.oz);
		rotate(poseStack, Axis.YP.rotationDegrees(side * grip.ory));
		rotate(poseStack, Axis.XP.rotationDegrees(grip.orx));
		rotate(poseStack, Axis.ZP.rotationDegrees(side * grip.orz));

		if (grip.armRoll() != 0) {
			rotate(poseStack, new Quaternionf().rotationAxis((float) Math.toRadians(side * grip.armRoll()), side * ARM_AXIS_X, ARM_AXIS_Y, ARM_AXIS_Z));
		}

		poseStack.scale(ARM_SCALE, ARM_SCALE, ARM_SCALE);
		poseStack.translate(-side * ArmPosition.FIST_X, -ArmPosition.FIST_Y, -ArmPosition.FIST_Z);
		Matrix4f full = new Matrix4f(poseStack.last().pose());
		poseStack.popPose();

		Matrix4f invCurrent = new Matrix4f(current).invert();
		Matrix4f armLocal = new Matrix4f(invCurrent).mul(full);
		Matrix4f invBase = new Matrix4f(base).invert();
		Matrix4f inspect = new Matrix4f(invBase).mul(inspected);
		Matrix4f arm2cam = new Matrix4f(inspect).mul(armLocal);

		Vector3f fist = arm2cam.transformPosition(side * ArmPosition.FIST_X, ArmPosition.FIST_Y, ArmPosition.FIST_Z, new Vector3f());
		Vector3f shoulder = arm2cam.transformPosition(side * SHOULDER_X, SHOULDER_Y, SHOULDER_Z, new Vector3f());
		Vector3f anchor = armLocal.transformPosition(side * SHOULDER_X, SHOULDER_Y, SHOULDER_Z, new Vector3f());

		Vector3f dir = new Vector3f(fist).sub(shoulder);
		Vector3f want = new Vector3f(fist).sub(anchor);
		Matrix4f corrected = new Matrix4f();
		if (dir.lengthSquared() > 1.0E-6f && want.lengthSquared() > 1.0E-6f) {
			dir.normalize();
			want.normalize();
			Vector3f target = new Vector3f(dir).lerp(want, SHOULDER_ANCHOR).normalize();
			Quaternionf fix = new Quaternionf().rotationTo(dir, target);
			corrected.translate(fist).rotate(fix).translate(-fist.x, -fist.y, -fist.z);
		}

		corrected.mul(arm2cam);

		poseStack.pushPose();
		poseStack.mulPose(new Matrix4f(invCurrent).mul(base).mul(corrected));
		renderer.inspect$renderArm(poseStack, hand, arm);
		poseStack.popPose();
	}
}
