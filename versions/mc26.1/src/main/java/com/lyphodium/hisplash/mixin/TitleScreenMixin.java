package com.lyphodium.hisplash.mixin;


import com.mojang.blaze3d.platform.InputConstants;
import com.lyphodium.hisplash.HiSplash;
import com.lyphodium.hisplash.HiSplashPlatform;
import com.lyphodium.hisplash.HiSplashStore;
import com.lyphodium.hisplash.SplashHitTest;
import com.lyphodium.hisplash.SplashManagerAccess;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.SplashManager;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {
	@Shadow
	private SplashRenderer splash;

	@Unique
	private int hisplash$revision = -1;

	protected TitleScreenMixin(Component title) {
		super(title);
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void hisplash$syncOnInit(CallbackInfo ci) {
		this.hisplash$revision = HiSplash.revision();
	}

	@Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At("HEAD"))
	private void hisplash$refreshIfChanged(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		int currentRev = HiSplash.revision();
		if (this.hisplash$revision == currentRev) {
			return;
		}
		this.hisplash$revision = currentRev;
		if (this.minecraft == null) {
			return;
		}
		SplashManager manager = HiSplashPlatform.getSplashManager(this.minecraft);
		if (manager instanceof SplashManagerAccess access && HiSplash.isPendingStyleOnly()) {
			SplashRenderer rebuilt = access.hisplash$rebuildCurrent();
			if (rebuilt != null) {
				this.splash = rebuilt;
			}
		} else {
			this.splash = manager.getSplash();
		}
	}

	@Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At("TAIL"))
	private void hisplash$hoverCursor(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if (this.splash == null || !HiSplash.config().clickToCycle) {
			return;
		}
		if (this.minecraft != null && this.minecraft.options.hideSplashTexts().get()) {
			return;
		}
		if (SplashHitTest.isHovered(mouseX, mouseY) && !hisplash$isOverChild(mouseX, mouseY)) {
			graphics.requestCursor(CursorTypes.POINTING_HAND);
		}
	}

	@Inject(method = "mouseClicked", at = @At("RETURN"), cancellable = true)
	private void hisplash$clickCycle(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValue() || this.splash == null || !HiSplash.config().clickToCycle) {
			return;
		}
		if (event.buttonInfo().button() != InputConstants.MOUSE_BUTTON_LEFT || this.minecraft == null) {
			return;
		}
		if (this.minecraft.options.hideSplashTexts().get()) {
			return;
		}
		if (!SplashHitTest.isHovered(event.x(), event.y())) {
			return;
		}
		SplashManager manager = HiSplashPlatform.getSplashManager(this.minecraft);
		if (manager instanceof SplashManagerAccess access) {
			SplashRenderer next = access.hisplash$rollNext(HiSplashStore.lastRawSplash());
			if (next != null) {
				this.splash = next;
				HiSplashPlatform.playCycleSound(this.minecraft);
				cir.setReturnValue(true);
			}
		}
	}

	@Unique
	private boolean hisplash$isOverChild(double mouseX, double mouseY) {
		for (GuiEventListener child : this.children()) {
			if (child.isMouseOver(mouseX, mouseY)) {
				return true;
			}
		}
		return false;
	}
}
