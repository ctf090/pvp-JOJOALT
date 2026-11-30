package com.ctf.pvpctf.client.mixin;

import com.ctf.pvpctf.client.SwingState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class SwingTransformMixin {
	// Ajustes fáceis. Se um sentido sair invertido, troque o sinal do número.
	private static final float PVPCTF_SCALE = 0.48F;         // tamanho da espada
	private static final float PVPCTF_ROLL_DEGREES = 20.0F;  // inclinação para os lados (máx. 25)
	private static final float PVPCTF_PITCH_DEGREES = 15.0F; // inclinação para cima/baixo (máx. 25)
	private static final float PVPCTF_MOVE_X = 0.01F;        // deslocamento mínimo lateral
	private static final float PVPCTF_MOVE_Y = 0.01F;        // deslocamento mínimo vertical
	// Posição base fixa. X negativo = para o centro da tela, Y positivo = para cima.
	private static final float PVPCTF_BASE_X = -0.28F;
	private static final float PVPCTF_BASE_Y = 0.12F;
	// Modo 2D (espada chata, só gira no plano da tela). Para voltar ao 3D: PVPCTF_FLAT_2D = false.
	private static final boolean PVPCTF_FLAT_2D = true;
	private static final float PVPCTF_FLAT_Z = 1.0F;         // 1.0 = sem achatar (achatar deixa a espada de lado, como um palito)
	// Ângulo da lâmina no plano da tela em cada ponto (graus, + = anti-horário, máx. 25):
	private static final float PVPCTF_ANGLE_1 = -20.0F;      // 1 sup. direito
	private static final float PVPCTF_ANGLE_2 = -10.0F;      // 2 inf. direito
	private static final float PVPCTF_ANGLE_3 = 10.0F;       // 3 inf. esquerdo
	private static final float PVPCTF_ANGLE_4 = 20.0F;       // 4 sup. esquerdo
	// Caminho (x: -1 esquerda, +1 direita; y: -1 baixo, +1 cima):
	// início, 1 sup. direito, 2 inf. direito, 3 inf. esquerdo, 4 sup. esquerdo, volta ao início.
	private static final float[] PVPCTF_PATH_X = { 0.0F, 1.0F, 1.0F, -1.0F, -1.0F, 0.0F };
	private static final float[] PVPCTF_PATH_Y = { 0.0F, 1.0F, -1.0F, -1.0F, 1.0F, 0.0F };
	// Ângulos no mesmo caminho: base, 1, 2, 3, 4, base.
	private static final float[] PVPCTF_PATH_ANGLE = { 0.0F, PVPCTF_ANGLE_1, PVPCTF_ANGLE_2, PVPCTF_ANGLE_3, PVPCTF_ANGLE_4, 0.0F };

	// Só visual, no cliente. Espada menor, sempre, na mão principal.
	@Inject(at = @At("TAIL"), method = "applyItemArmTransform")
	private void pvpctf$scale(PoseStack poseStack, HumanoidArm arm, float inverseArmHeight, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && arm == mc.player.getMainArm() && mc.player.getMainHandItem().is(ItemTags.SWORDS)) {
			int invert = arm == HumanoidArm.RIGHT ? 1 : -1;
			if (SwingState.ICON_MODE) {
				poseStack.translate(invert * SwingState.ICON_BASE_X, SwingState.ICON_BASE_Y, 0.0F);
				poseStack.scale(SwingState.ICON_SCALE, SwingState.ICON_SCALE, SwingState.ICON_SCALE);
				pvpctf$rotateAround(poseStack, invert * SwingState.ICON_TILT_DEGREES);
				// Finalização (mata o inimigo): gira em volta do centro do ícone, sem sair do lugar.
				if (SwingState.isFinishing()) {
					poseStack.rotateDegrees(Axis.ZP, invert * SwingState.finishAngle());
                } else if (SwingState.isHitting()) {
                    // Acerto (sem matar): tremida curta em Z, com deslocamento mínimo.
                    float w = SwingState.hitWave();
                    poseStack.translate(invert * w * SwingState.HIT_MOVE, 0.0F, 0.0F);
                    pvpctf$rotateAround(poseStack, invert * w * SwingState.HIT_ANGLE_DEGREES);
                }
			} else {
				poseStack.translate(invert * PVPCTF_BASE_X, PVPCTF_BASE_Y, 0.0F);
				float flat = PVPCTF_FLAT_2D ? PVPCTF_FLAT_Z : 1.0F;
				poseStack.scale(PVPCTF_SCALE, PVPCTF_SCALE, PVPCTF_SCALE * flat);
			}
		}
	}

	// Impede o jogo de abaixar a mão depois de cada golpe (posição base fixa).
	@ModifyVariable(at = @At("HEAD"), method = "applyItemArmTransform", argsOnly = true)
	private float pvpctf$fixedHeight(float inverseArmHeight) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && mc.player.getMainHandItem().is(ItemTags.SWORDS)) {
			return 0.0F;
		}
		return inverseArmHeight;
	}

	// Troca o golpe padrão da espada: rotação curta em volta da mão, passando pelos 4 pontos.
	@Inject(at = @At("HEAD"), method = "swingArm", cancellable = true)
	private void pvpctf$swing(float animation, PoseStack poseStack, int invert, HumanoidArm arm, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || !mc.player.getMainHandItem().is(ItemTags.SWORDS)) {
			return;
		}
		float p = SwingState.progress();
		if (p < 1.0F && !SwingState.isFinishing()) {
			float e = p * p * p * (p * (p * 6.0F - 15.0F) + 10.0F); // easing suave
			float x = pvpctf$spline(PVPCTF_PATH_X, e);
			float y = pvpctf$spline(PVPCTF_PATH_Y, e);
			poseStack.translate(invert * x * PVPCTF_MOVE_X, y * PVPCTF_MOVE_Y, 0.0F);
			if (PVPCTF_FLAT_2D) {
				pvpctf$rotateAround(poseStack, invert * pvpctf$spline(PVPCTF_PATH_ANGLE, e));
			} else {
				pvpctf$rotate3d(poseStack, invert, x, y);
			}
		}
		ci.cancel();
	}

	// Gira no plano da tela (eixo Z) em volta do cabo da espada (ponto fixo).
	private static void pvpctf$rotateAround(PoseStack poseStack, float degrees) {
		float px = SwingState.ICON_MODE ? SwingState.ICON_PIVOT_X : 0.0F;
		float py = SwingState.ICON_MODE ? SwingState.ICON_PIVOT_Y : 0.0F;
		poseStack.translate(px, py, 0.0F);
		poseStack.rotateDegrees(Axis.ZP, degrees);
		poseStack.translate(-px, -py, 0.0F);
	}

	// Rotação 3D (desligada no modo 2D). Será usada com a espada 3D.
	private static void pvpctf$rotate3d(PoseStack poseStack, int invert, float x, float y) {
		poseStack.rotateDegrees(Axis.ZP, invert * -x * PVPCTF_ROLL_DEGREES);
		poseStack.rotateDegrees(Axis.XP, -y * PVPCTF_PITCH_DEGREES);
	}

	// Curva suave (Catmull-Rom) que passa pelos pontos, sem pulos.
	private static float pvpctf$spline(float[] v, float e) {
		int last = v.length - 1;
		float u = e * last;
		int i = Math.min((int) u, last - 1);
		float f = u - i;
		float p0 = v[Math.max(i - 1, 0)];
		float p1 = v[i];
		float p2 = v[i + 1];
		float p3 = v[Math.min(i + 2, last)];
		return 0.5F * ((2.0F * p1) + (-p0 + p2) * f + (2.0F * p0 - 5.0F * p1 + 4.0F * p2 - p3) * f * f + (-p0 + 3.0F * p1 - 3.0F * p2 + p3) * f * f * f);
	}
}
