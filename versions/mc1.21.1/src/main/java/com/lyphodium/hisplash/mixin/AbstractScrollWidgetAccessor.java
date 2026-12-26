package com.lyphodium.hisplash.mixin;

import net.minecraft.client.gui.components.AbstractScrollWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractScrollWidget.class)
public interface AbstractScrollWidgetAccessor {
	@Invoker("scrollAmount")
	double hisplash$scrollAmount();

	@Invoker("setScrollAmount")
	void hisplash$setScrollAmount(double amount);
}
