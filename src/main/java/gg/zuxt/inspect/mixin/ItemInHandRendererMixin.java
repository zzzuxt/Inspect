package gg.zuxt.inspect.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import gg.zuxt.inspect.InspectController;
import gg.zuxt.inspect.anim.ArmGrip;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwingAnimationType;
import org.joml.Quaternionf;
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
	@Shadow @Final private Minecraft minecraft;
	@Shadow private void applyItemArmTransform(PoseStack poseStack, HumanoidArm arm, float equipProgress) {}
	@Shadow private void swingArm(float swingProgress, PoseStack poseStack, int side, HumanoidArm arm) {}
	@Shadow private void renderPlayerArm(PoseStack poseStack, SubmitNodeCollector collector, int light, float equipProgress, float swingProgress, HumanoidArm arm) {}

	@Inject(method = "submitHandsWithItems", at = @At("HEAD"))
	private void inspect$frame(float partialTick, PoseStack poseStack, SubmitNodeCollector collector, LocalPlayer player, int light, CallbackInfo ci) {
		InspectController.frame(this.minecraft);
	}

	@Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
	private void inspect$apply(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand, float swingProgress, ItemStack stack, float equipProgress, PoseStack poseStack, SubmitNodeCollector collector, int light, CallbackInfo ci) {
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

		if (cfg.armMode == InspectConfig.ArmMode.OFF || stack.isEmpty()) return;
		if (player.isInvisible() || player.isScoping()) return;
		if (player.isUsingItem() && player.getUsedItemHand() == hand) return;
		ArmGrip grip = ArmGrip.of(stack);
		if (grip == ArmGrip.NONE) return;

		float lowered = 0;
		if (cfg.armMode != InspectConfig.ArmMode.ALWAYS) {
			float shown = InspectController.armShown();
			if (shown <= 0.0f) return;
			lowered = 1.0f - shown * shown * (3 - 2 * shown);
		}

		poseStack.pushPose();
		if (lowered > 0) {
			poseStack.translate(side * 0.05f * lowered, -1.05f * lowered, 0.06f * lowered);
		}
		this.applyItemArmTransform(poseStack, arm, equipProgress);
		int sideInt = arm == HumanoidArm.RIGHT ? 1 : -1;
		SwingAnimationType swingType = stack.getSwingAnimation().type();
		if (swingType == SwingAnimationType.WHACK) {
			this.swingArm(swingProgress, poseStack, sideInt, arm);
		} else if (swingType == SwingAnimationType.STAB) {
			SpearAnimations.firstPersonAttack(swingProgress, poseStack, sideInt, arm);
		}
		poseStack.translate(-side * HAND_X, -HAND_Y, -HAND_Z);
		poseStack.translate(side * grip.gx, grip.gy, grip.gz);
		poseStack.mulPose(new Quaternionf(grip.qx, side * grip.qy, side * grip.qz, grip.qw));
		poseStack.translate(side * grip.ox, grip.oy, grip.oz);
		poseStack.mulPose(Axis.YP.rotationDegrees(side * grip.ory));
		poseStack.mulPose(Axis.XP.rotationDegrees(grip.orx));
		poseStack.mulPose(Axis.ZP.rotationDegrees(side * grip.orz));
		poseStack.scale(ARM_SCALE, ARM_SCALE, ARM_SCALE);
		poseStack.translate(-side * ArmGrip.FIST_X, -ArmGrip.FIST_Y, -ArmGrip.FIST_Z);
		this.renderPlayerArm(poseStack, collector, light, 0.0f, 0.0f, arm);
		poseStack.popPose();
	}
}
