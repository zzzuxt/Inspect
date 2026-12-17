package gg.zuxt.inspect.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import gg.zuxt.inspect.InspectController;
import gg.zuxt.inspect.anim.ItemCategory;
import gg.zuxt.inspect.render.InspectEffects;
import gg.zuxt.inspect.render.InspectSparkles;
import gg.zuxt.inspect.anim.ArmPosition;
import gg.zuxt.inspect.anim.Pose;
import gg.zuxt.inspect.config.InspectConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.model.effects.SpearAnimations;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwingAnimationType;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
	@Unique private static final float HAND_X = 0.56f, HAND_Y = -0.52f, HAND_Z = -0.72f;
	@Unique private static final float ARM_SCALE = 0.92f;
	@Unique private static final float ARM_AXIS_X = 0.369f, ARM_AXIS_Y = 0.541f, ARM_AXIS_Z = -0.756f;
	@Unique private static final float SPARKLE_X = 0.63f, SPARKLE_Y = -0.32f, SPARKLE_Z = -0.65f;
	@Unique private static final float SHOULDER_X = 0.479f, SHOULDER_Y = -0.844f, SHOULDER_Z = -0.528f;
	@Unique private static final float SHOULDER_ANCHOR = 0.7f;
	@Shadow @Final private Minecraft minecraft;
	@Shadow private void applyItemArmTransform(PoseStack poseStack, HumanoidArm arm, float inverseArmHeight) {}
	@Shadow private void swingArm(float attack, PoseStack poseStack, int invert, HumanoidArm arm) {}
	@Shadow private void renderPlayerArm(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, float inverseArmHeight, float attackValue, HumanoidArm arm) {}

	@Inject(method = "submitHandsWithItems", at = @At("HEAD"))
	private void inspect$frame(float frameInterp, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, LocalPlayer player, int lightCoords, CallbackInfo ci) {
		InspectController.frame(this.minecraft);
	}

	@Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
	private void inspect$apply(AbstractClientPlayer player, float frameInterp, float xRot, InteractionHand hand, float attack, ItemStack itemStack, float inverseArmHeight, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, CallbackInfo ci) {
		InspectConfig cfg = InspectConfig.get();
		if (!cfg.enabled) return;

		HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
		float side = arm == HumanoidArm.RIGHT ? 1.0f : -1.0f;
		float w = InspectController.weight();

		if (hand != InteractionHand.MAIN_HAND) {
			if (cfg.lowerOffhand && w > 0.001f) {
				float k = w * w * (3 - 2 * w);
				poseStack.translate(side * 0.06f * k, -0.45f * k, 0.05f * k);
				poseStack.mulPose(Axis.XP.rotationDegrees(-12.0f * k));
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
			poseStack.mulPose(Axis.YP.rotationDegrees(side * p.ry()));
			poseStack.mulPose(Axis.XP.rotationDegrees(p.rx()));
			poseStack.mulPose(Axis.ZP.rotationDegrees(side * p.rz()));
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
					case 1 -> poseStack.mulPose(Axis.YP.rotationDegrees(side * spin));
					case 2 -> poseStack.mulPose(Axis.ZP.rotationDegrees(side * spin));
					default -> poseStack.mulPose(Axis.XP.rotationDegrees(spin));
				}
			}
			poseStack.mulPose(Axis.YP.rotationDegrees(side * wiggle.ry()));
			poseStack.mulPose(Axis.XP.rotationDegrees(wiggle.rx()));
			poseStack.mulPose(Axis.ZP.rotationDegrees(side * wiggle.rz()));
			poseStack.translate(-gx, -gy, -gz);
		}

		if (w > 0.001f && attack < 0.001f && itemStack.is(Items.CROSSBOW) && CrossbowItem.isCharged(itemStack)) {
			// Vanilla pulls a loaded crossbow toward the middle of the screen. Undo that while inspecting,
			// so it is inspected from the same spot as an unloaded one, easing in and out with the inspect.
			float k = w * w * (3 - 2 * w);
			float ax = side * HAND_X, ay = HAND_Y - 0.6f * inverseArmHeight, az = HAND_Z;
			poseStack.translate(ax, ay, az);
			poseStack.mulPose(Axis.YP.rotationDegrees(-side * 10.0f * k));
			poseStack.translate(side * 0.641864f * k, 0, 0);
			poseStack.translate(-ax, -ay, -az);
		}

		InspectSparkles.setAnchor(poseStack.last().pose(), side * SPARKLE_X, SPARKLE_Y - 0.6f * inverseArmHeight, SPARKLE_Z);
		InspectEffects.track(poseStack.last().pose(), side, inverseArmHeight, ItemCategory.classify(itemStack));

		if (cfg.armMode == InspectConfig.ArmMode.OFF || itemStack.isEmpty()) return;
		if (player.isInvisible() || player.isScoping()) return;
		if (player.isUsingItem() && player.getUsedItemHand() == hand) return;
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

		this.applyItemArmTransform(poseStack, arm, inverseArmHeight);
		int sideInt = arm == HumanoidArm.RIGHT ? 1 : -1;

		SwingAnimationType swingType = itemStack.getSwingAnimation().type();
		if (swingType == SwingAnimationType.WHACK) {
			this.swingArm(attack, poseStack, sideInt, arm);
		} else if (swingType == SwingAnimationType.STAB) {
			SpearAnimations.firstPersonAttack(attack, poseStack, sideInt, arm);
		}

		poseStack.translate(-side * HAND_X, -HAND_Y, -HAND_Z);
		poseStack.translate(side * grip.gx, grip.gy, grip.gz);
		poseStack.mulPose(new Quaternionf(grip.qx, side * grip.qy, side * grip.qz, grip.qw));
		poseStack.translate(side * grip.ox, grip.oy, grip.oz);
		poseStack.mulPose(Axis.YP.rotationDegrees(side * grip.ory));
		poseStack.mulPose(Axis.XP.rotationDegrees(grip.orx));
		poseStack.mulPose(Axis.ZP.rotationDegrees(side * grip.orz));

		if (grip.armRoll() != 0) {
			poseStack.mulPose(new Quaternionf().rotationAxis((float) Math.toRadians(side * grip.armRoll()), side * ARM_AXIS_X, ARM_AXIS_Y, ARM_AXIS_Z));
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
		this.renderPlayerArm(poseStack, submitNodeCollector, lightCoords, 0.0f, 0.0f, arm);
		poseStack.popPose();
	}
}
