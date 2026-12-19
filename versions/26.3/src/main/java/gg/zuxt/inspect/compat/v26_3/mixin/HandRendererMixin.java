package gg.zuxt.inspect.compat.v26_3.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import gg.zuxt.inspect.InspectController;
import gg.zuxt.inspect.compat.SharedHandPoser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.effects.SpearAnimations;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwingAnimationType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class HandRendererMixin implements SharedHandPoser.Renderer {
	@Shadow @Final private Minecraft minecraft;
	@Shadow private void applyItemArmTransform(PoseStack poseStack, HumanoidArm arm, float inverseArmHeight) {}
	@Shadow private void swingArm(float animation, PoseStack poseStack, int invert, HumanoidArm arm) {}
	@Shadow private void renderPlayerArm(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, float inverseArmHeight, float attackValue, HumanoidArm arm, PlayerRenderState playerState) {}

	@Unique private PlayerRenderState inspect$playerState;
	@Unique private SubmitNodeCollector inspect$submitNodeCollector;
	@Unique private int inspect$lightCoords;

	@Inject(method = "submitHandsWithItems", at = @At("HEAD"))
	private void inspect$frame(float partialTicks, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState state, CallbackInfo ci) {
		InspectController.frame(this.minecraft);
	}

	@Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
	private void inspect$apply(PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState state, float partialTicks, float xRot, InteractionHand hand, float attack, ItemStack itemStack, float inverseArmHeight, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, CallbackInfo ci) {
		AvatarRenderState player = playerState.avatarRenderState;
		SharedHandPoser.Player info = new SharedHandPoser.Player(player.mainArm, player.isInvisible, state.isScoping, player.isUsingItem, player.useItemHand);

		inspect$playerState = playerState;
		inspect$submitNodeCollector = submitNodeCollector;
		inspect$lightCoords = lightCoords;
		try {
			SharedHandPoser.apply(this, info, hand, attack, itemStack, inverseArmHeight, poseStack);
		} finally {
			inspect$playerState = null;
			inspect$submitNodeCollector = null;
		}
	}

	@Override
	public void inspect$applyItemArmTransform(PoseStack poseStack, HumanoidArm arm, float inverseArmHeight) {
		this.applyItemArmTransform(poseStack, arm, inverseArmHeight);
	}

	@Override
	public void inspect$applySwing(PoseStack poseStack, InteractionHand hand, HumanoidArm arm, float attack) {
		int side = arm == HumanoidArm.RIGHT ? 1 : -1;
		LivingEntity.SwingDescription swing = inspect$playerState.avatarRenderState.currentSwing;
		SwingAnimationType type = swing != null && swing.hand() == hand ? swing.animation().type() : SwingAnimationType.NONE;
		if (type == SwingAnimationType.WHACK) {
			this.swingArm(attack, poseStack, side, arm);
		} else if (type == SwingAnimationType.STAB) {
			SpearAnimations.firstPersonAttack(attack, poseStack, side, arm);
		}
	}

	@Override
	public void inspect$renderArm(PoseStack poseStack, InteractionHand hand, HumanoidArm arm) {
		this.renderPlayerArm(poseStack, inspect$submitNodeCollector, inspect$lightCoords, 0.0f, 0.0f, arm, inspect$playerState);
	}
}
