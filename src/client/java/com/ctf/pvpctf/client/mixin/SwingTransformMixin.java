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
	// Quanto a lâmina gira em volta do cabo (graus). Aumente para girar mais.
	private static final float PVPCTF_SWEEP_DEGREES = 70.0F;

	// Só visual, no cliente. Só espadas.
	// O cabo fica parado e a lâmina gira em volta dele.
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
		// O cabo fica parado na mão; só a lâmina gira (anti-horário), sem andar pela tela.
		// Vai até o máximo em 75% do golpe e volta para a posição normal.
		float t = animation;
		float sweep;
		if (t < 0.75F) {
			float u = t / 0.75F;
			sweep = u * u * (3.0F - 2.0F * u);
		} else {
			float u = (t - 0.75F) / 0.25F;
			sweep = 1.0F - u * u * (3.0F - 2.0F * u);
		}
		poseStack.rotateDegrees(Axis.ZP, invert * sweep * PVPCTF_SWEEP_DEGREES);
		ci.cancel();
	}
}
