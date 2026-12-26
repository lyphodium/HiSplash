package com.lyphodium.hisplash.mixin;

import com.lyphodium.hisplash.HiSplash;
import com.lyphodium.hisplash.SplashHitTest;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SplashRenderer.class)
public abstract class SplashRendererMixin {
	@Shadow
	@Final
	private Component splash;

	@Inject(method = "extractRenderState", at = @At("HEAD"))
	private void hisplash$recordBounds(GuiGraphicsExtractor graphics, int width, Font font, float alpha, CallbackInfo ci) {
		SplashHitTest.record(width, font.width(this.splash));
	}

	@Redirect(
			method = "extractRenderState",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;abs(F)F")
	)
	private float hisplash$pulseScale(float value) {
		return HiSplash.config().pulseAnimation ? Mth.abs(value) : 0.05F;
	}
}
