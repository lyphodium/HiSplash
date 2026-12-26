package com.lyphodium.hisplash.mixin;


import com.mojang.blaze3d.platform.InputConstants;
import com.lyphodium.hisplash.integration.ModMenuHeadRenderer;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
	@Inject(method = "onPress", at = @At("HEAD"), cancellable = true)
	private void hisplash$onMousePress(long window, int button, int action, int mods, CallbackInfo ci) {
		if (action == InputConstants.PRESS && button == InputConstants.MOUSE_BUTTON_LEFT && ModMenuHeadRenderer.handleAuthorClick()) {
			ci.cancel();
		}
	}
}
