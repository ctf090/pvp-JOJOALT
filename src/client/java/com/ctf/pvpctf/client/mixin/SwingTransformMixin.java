package com.ctf.pvpctf.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.HumanoidArm;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class SwingTransformMixin {
	private static final Logger PVPCTF_LOG = LoggerFactory.getLogger("pvp-ctf");
	private static long pvpctf$lastLog = 0L;
	// Tamanho do círculo (largura e altura). Aumente para ela andar mais.
	private static final float PVPCTF_RADIUS_X = 0.30F;
	private static final float PVPCTF_RADIUS_Y = 0.35F;

	// Só visual, no cliente. Só espadas.
	// A espada fica reta e faz um círculo anti-horário pela tela.
	@Inject(at = @At("HEAD"), method = "swingArm", cancellable = true)
	private void pvpctf$swing(float animation, PoseStack poseStack, int invert, HumanoidArm arm, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && System.currentTimeMillis() - pvpctf$lastLog > 1000L) {
			pvpctf$lastLog = System.currentTimeMillis();
			PVPCTF_LOG.info("[pvp-ctf] item={} espada={}", mc.player.getMainHandItem(), mc.player.getMainHandItem().is(ItemTags.SWORDS));
		}
		if (mc.player == null || !mc.player.getMainHandItem().is(ItemTags.SWORDS)) {
			return;
		}
		// Espada reta fazendo um círculo anti-horário, sem sair da posição normal
		// para a direita nem para baixo: sobe, vai para a esquerda, e volta pela base.
		float t = animation;
		float eased = t * t * (3.0F - 2.0F * t);
		double angle = Math.toRadians(360.0) * eased;
		float s = (float) Math.sin(angle);
		float dx = PVPCTF_RADIUS_X * (float) (Math.cos(angle) - 1.0);
		float dy = PVPCTF_RADIUS_Y * (s > 0.0F ? s : 0.25F * s);
		poseStack.translate(invert * dx, dy, 0.0F);
		ci.cancel();
	}
}
