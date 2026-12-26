package com.lyphodium.hisplash.mixin;

import com.lyphodium.hisplash.integration.ModMenuHeadRenderer;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
	@Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
	private void hisplash$onMouseButton(long window, MouseButtonInfo buttonInfo, int action, CallbackInfo ci) {
		if (action == InputConstants.PRESS && buttonInfo.button() == InputConstants.MOUSE_BUTTON_LEFT && ModMenuHeadRenderer.handleAuthorClick()) {
			ci.cancel();
		}
	}
}
