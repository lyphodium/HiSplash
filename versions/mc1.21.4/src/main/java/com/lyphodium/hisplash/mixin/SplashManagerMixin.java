package com.lyphodium.hisplash.mixin;

import com.lyphodium.hisplash.HiSplash;
import com.lyphodium.hisplash.HiSplashConfig;
import com.lyphodium.hisplash.HiSplashFormat;
import com.lyphodium.hisplash.HiSplashStore;
import com.lyphodium.hisplash.SplashManagerAccess;
import net.minecraft.client.User;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.client.resources.SplashManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(SplashManager.class)
public abstract class SplashManagerMixin implements SplashManagerAccess {
	@Shadow
	@Final
	private List<String> splashes;

	@Shadow
	@Final
	private User user;

	@Inject(
			method = "apply(Ljava/util/List;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
			at = @At("TAIL")
	)
	private void hisplash$captureVanilla(List<String> prepared, ResourceManager resourceManager, ProfilerFiller profiler, CallbackInfo ci) {
		HiSplashStore.setVanillaLines(this.splashes);
	}

	@Inject(method = "getSplash", at = @At("HEAD"), cancellable = true)
	private void hisplash$getSplash(CallbackInfoReturnable<SplashRenderer> cir) {
		HiSplashConfig cfg = HiSplash.config();
		String playerName = this.user != null ? this.user.getName() : "";
		String picked = HiSplashStore.pickSplash(cfg, playerName, true, null);
		if (picked != null) {
			cir.setReturnValue(new SplashRenderer(HiSplashFormat.formatString(picked, playerName)));
		}
	}

	@Override
	public SplashRenderer hisplash$rollNext(String excludeRaw) {
		HiSplashConfig cfg = HiSplash.config();
		String playerName = this.user != null ? this.user.getName() : "";
		String picked = HiSplashStore.pickSplash(cfg, playerName, false, excludeRaw);
		if (picked == null) {
			return null;
		}
		return new SplashRenderer(HiSplashFormat.formatString(picked, playerName));
	}

	@Override
	public SplashRenderer hisplash$rebuildCurrent() {
		HiSplashConfig cfg = HiSplash.config();
		String raw = HiSplashStore.lastRawSplash();
		String playerName = this.user != null ? this.user.getName() : "";
		if (raw == null || raw.isEmpty()) {
			raw = HiSplashStore.pickSplash(cfg, playerName, true, null);
		}
		if (raw == null || raw.isEmpty()) {
			return null;
		}
		return new SplashRenderer(HiSplashFormat.formatString(raw, playerName));
	}
}
