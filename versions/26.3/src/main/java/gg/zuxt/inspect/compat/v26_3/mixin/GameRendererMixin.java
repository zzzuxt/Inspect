package gg.zuxt.inspect.compat.v26_3.mixin;

import gg.zuxt.inspect.render.InspectSparkles;
import net.minecraft.client.renderer.GameRenderer;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
	@Inject(method = "renderItemInHand", at = @At("HEAD"))
	private void inspect$captureHandView(CameraRenderState cameraState, PlayerRenderState playerState, GpuTextureView colorTarget, CallbackInfo ci) {
		InspectSparkles.setView(cameraState.viewRotationMatrix, cameraState.hudFov);
	}
}
