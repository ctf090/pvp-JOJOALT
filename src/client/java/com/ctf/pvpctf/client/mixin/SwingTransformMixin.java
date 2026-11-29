package com.ctf.pvpctf.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class SwingTransformMixin {
	// Teste: troca o golpe padrão por um golpe mais curto e seco.
	// Por enquanto vale para qualquer item. O filtro "só espada" vem depois.
	@Inject(at = @At("HEAD"), method = "applyItemArmAttackTransform", cancellable = true)
	private void pvpctf$swing(PoseStack poseStack, HumanoidArm arm, float attackValue, CallbackInfo ci) {
		int invert = arm == HumanoidArm.RIGHT ? 1 : -1;
		float ySwing = Mth.sin(attackValue * attackValue * (float) Math.PI);
		float xzSwing = Mth.sin(Mth.sqrt(attackValue) * (float) Math.PI);
		poseStack.rotateDegrees(Axis.YP, invert * (45.0F + ySwing * -10.0F));
		poseStack.rotateDegrees(Axis.ZP, invert * xzSwing * -45.0F);
		poseStack.rotateDegrees(Axis.XP, xzSwing * -130.0F);
		poseStack.rotateDegrees(Axis.YP, invert * -45.0F);
		ci.cancel();
	}
}
