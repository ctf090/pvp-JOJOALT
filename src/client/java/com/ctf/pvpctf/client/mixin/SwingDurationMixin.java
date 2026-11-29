package com.ctf.pvpctf.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class SwingDurationMixin {
	// Quanto o golpe de espada fica mais lento. 1.0 = normal, 2.0 = metade da velocidade.
	private static final float PVPCTF_SLOWDOWN = 3.0F;

	// Só visual, só no seu cliente, só em primeira pessoa e só com espada na mão.
	@Inject(at = @At("RETURN"), method = "getModifiedSwingDuration", cancellable = true)
	private void pvpctf$slowSwing(CallbackInfoReturnable<Integer> cir) {
		Minecraft mc = Minecraft.getInstance();
		if ((Object) this != mc.player || !mc.options.getCameraType().isFirstPerson() || !mc.player.getMainHandItem().is(ItemTags.SWORDS)) {
			return;
		}
		int novo = Math.round(cir.getReturnValue() * PVPCTF_SLOWDOWN);
		org.slf4j.LoggerFactory.getLogger("pvp-ctf").info("[pvp-ctf] duracao do golpe: {} -> {}", cir.getReturnValue(), novo);
		cir.setReturnValue(novo);
	}
}
