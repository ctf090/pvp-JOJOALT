package com.ctf.pvpctf.client.mixin;

import com.ctf.pvpctf.client.SwingState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(FirstPersonHandsAndItems.class)
public class FirstPersonIconMixin {
	// Só visual, no cliente. Desenha a espada da mão principal como o ícone do item (de frente).
	@ModifyVariable(at = @At("STORE"), method = "extractRenderState", ordinal = 0)
	private ItemDisplayContext pvpctf$iconContext(ItemDisplayContext context) {
		Minecraft mc = Minecraft.getInstance();
		if (SwingState.ICON_MODE && mc.player != null && mc.player.getMainHandItem().is(ItemTags.SWORDS)) {
			return ItemDisplayContext.GUI;
		}
		return context;
	}
}
