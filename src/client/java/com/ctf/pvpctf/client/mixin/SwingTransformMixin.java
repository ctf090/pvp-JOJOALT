package com.ctf.pvpctf.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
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

	// Só visual, no cliente. Só espadas.
	// A espada fica parada no lugar (sem translate) e a ponta faz um
	// círculo anti-horário: baixo-direita -> cima-direita -> cima-esquerda -> baixo-esquerda.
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
		float amplitude = 10.0F;
		float envelope = Mth.sin(animation * (float) Math.PI);
		float angle = (float) Math.toRadians(-45.0F + 360.0F * animation);
		float x = Mth.cos(angle);
		float y = Mth.sin(angle);
		poseStack.rotateDegrees(Axis.XP, y * amplitude * envelope);
		poseStack.rotateDegrees(Axis.YP, invert * -x * amplitude * envelope);
		ci.cancel();
	}
}
