package gg.zuxt.inspect.compat.v26_3.mixin;

import gg.zuxt.inspect.render.InspectEffects;
import gg.zuxt.inspect.render.InspectSparkles;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class HudMixin {
	@Inject(method = "extractCameraOverlays", at = @At("TAIL"))
	private void inspect$drawSparkles(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
		InspectEffects.draw(graphics);
		InspectSparkles.draw(graphics);
	}
}
