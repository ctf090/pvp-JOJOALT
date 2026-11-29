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
	// Quanto a espada gira (graus). Se girar para o lado errado, troque o sinal.
	private static final float PVPCTF_SWEEP_DEGREES = 125.0F;
	// Quanto a espada sobe no começo do golpe (passa por cima, como no desenho).
	private static final float PVPCTF_LIFT = 0.35F;

	// Só visual, no cliente. Só espadas.
	// A espada fica parada no lugar (sem translate) e gira em volta da mão:
	// inclinada à direita -> em pé -> inclinada à esquerda -> quase deitada à esquerda.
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
		// Giro da espada em volta da mão (roll), sem mover do lugar.
		// 0 -> SWEEP_DEGREES em 75% do golpe, depois volta à posição normal.
		float t = animation;
		float sweep;
		if (t < 0.75F) {
			float u = t / 0.75F;
			sweep = u * u * (3.0F - 2.0F * u);
		} else {
			float u = (t - 0.75F) / 0.25F;
			sweep = 1.0F - u * u * (3.0F - 2.0F * u);
		}
		float liftPhase = Math.min(t / 0.75F, 1.0F);
		float lift = PVPCTF_LIFT * (float) Math.sin(liftPhase * Math.PI);
		poseStack.translate(0.0F, lift, 0.0F);
		poseStack.rotateDegrees(Axis.ZP, invert * sweep * PVPCTF_SWEEP_DEGREES);
		ci.cancel();
	}
}
