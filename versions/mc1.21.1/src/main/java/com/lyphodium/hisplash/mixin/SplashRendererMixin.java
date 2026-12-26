package com.lyphodium.hisplash.mixin;

import com.lyphodium.hisplash.HiSplash;
import com.lyphodium.hisplash.SplashHitTest;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SplashRenderer.class)
public abstract class SplashRendererMixin {
	@Shadow
	@Final
	private String splash;

	@Inject(method = "render", at = @At("HEAD"))
	private void hisplash$recordBounds(GuiGraphics graphics, int width, Font font, int alpha, CallbackInfo ci) {
		SplashHitTest.record(width, font.width(this.splash));
	}

	@Redirect(
			method = "render",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;abs(F)F")
	)
	private float hisplash$pulseScale(float value) {
		return HiSplash.config().pulseAnimation ? Mth.abs(value) : 0.05F;
	}

	@ModifyArg(
			method = "render",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawCenteredString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)V"),
			index = 4
	)
	private int hisplash$tintColor(int color) {
		int alpha = color & 0xFF000000;
		return alpha | (HiSplash.config().splashColor & 0x00FFFFFF);
	}
}
