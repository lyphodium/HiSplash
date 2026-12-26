package com.lyphodium.hisplash.mixin;

import com.lyphodium.hisplash.HiSplash;
import com.lyphodium.hisplash.HiSplashConfig;
import com.lyphodium.hisplash.HiSplashFormat;
import com.lyphodium.hisplash.HiSplashStore;
import com.lyphodium.hisplash.SplashManagerAccess;
import net.minecraft.client.User;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.client.resources.SplashManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(SplashManager.class)
public abstract class SplashManagerMixin implements SplashManagerAccess {
	@Shadow
	private List<Component> splashes;

	@Shadow
	@Final
	private User user;

	@Inject(
			method = "apply(Ljava/util/List;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
			at = @At("TAIL")
	)
	private void hisplash$captureVanilla(List<Component> prepared, ResourceManager resourceManager, ProfilerFiller profiler, CallbackInfo ci) {
		List<String> lines = new ArrayList<>(this.splashes.size());
		for (Component component : this.splashes) {
			String text = component.getString();
			if (!text.isEmpty()) {
				lines.add(text);
			}
		}
		HiSplashStore.setVanillaLines(lines);
	}

	@Inject(method = "getSplash", at = @At("HEAD"), cancellable = true)
	private void hisplash$getSplash(CallbackInfoReturnable<SplashRenderer> cir) {
		HiSplashConfig cfg = HiSplash.config();
		String playerName = this.user != null ? this.user.getName() : "";
		String picked = HiSplashStore.pickSplash(cfg, playerName, true, null);
		if (picked != null) {
			cir.setReturnValue(new SplashRenderer(HiSplashFormat.format(picked, cfg.splashColor, playerName)));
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
		return new SplashRenderer(HiSplashFormat.format(picked, cfg.splashColor, playerName));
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
		return new SplashRenderer(HiSplashFormat.format(raw, cfg.splashColor, playerName));
	}
}
