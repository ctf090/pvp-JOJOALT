package com.ctf.pvpctf.client.mixin;

import com.ctf.pvpctf.client.SwingState;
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

	// Só visual, no cliente. Vale só para espadas.
	// Normal: desce menos. Carregado: corte na horizontal.
	@Inject(at = @At("HEAD"), method = "applyItemArmAttackTransform", cancellable = true)
	private void pvpctf$swing(PoseStack poseStack, HumanoidArm arm, float attackValue, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && System.currentTimeMillis() - pvpctf$lastLog > 1000L) {
			pvpctf$lastLog = System.currentTimeMillis();
			PVPCTF_LOG.info("[pvp-ctf] item={} espada={} carregado={}", mc.player.getMainHandItem(), mc.player.getMainHandItem().is(ItemTags.SWORDS), SwingState.charged);
		}
		if (mc.player == null || !mc.player.getMainHandItem().is(ItemTags.SWORDS)) {
			return;
		}
		int invert = arm == HumanoidArm.RIGHT ? 1 : -1;
		float ySwing = Mth.sin(attackValue * attackValue * (float) Math.PI);
		float xzSwing = Mth.sin(Mth.sqrt(attackValue) * (float) Math.PI);

		if (SwingState.charged) {
			poseStack.rotateDegrees(Axis.YP, invert * (45.0F + ySwing * -10.0F));
			poseStack.rotateDegrees(Axis.ZP, invert * xzSwing * -60.0F);
			poseStack.rotateDegrees(Axis.XP, xzSwing * -15.0F);
			poseStack.rotateDegrees(Axis.YP, invert * (-45.0F + xzSwing * -30.0F));
		} else {
			poseStack.rotateDegrees(Axis.YP, invert * (45.0F + ySwing * -15.0F));
			poseStack.rotateDegrees(Axis.ZP, invert * xzSwing * -15.0F);
			poseStack.rotateDegrees(Axis.XP, xzSwing * -40.0F);
			poseStack.rotateDegrees(Axis.YP, invert * -45.0F);
		}
		ci.cancel();
	}
}
