package com.ctf.pvpctf.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;

/**
 * Guarda se o último golpe foi dado com a espada carregada.
 * Quando o golpe acontece, o jogo zera a carga. Por isso olhamos
 * a carga do tick anterior para saber se estava cheia.
 */
public final class SwingState {
	private static float lastScale = 1.0F;
	public static boolean charged = false;

	// Relógio próprio da animação da espada (independe do golpe do jogo).
	public static final float BASE_SECONDS = 0.45F;   // clique único
	public static final float MIN_SECONDS = 0.18F;    // limite mínimo nos cliques rápidos
	public static final float COMBO_FACTOR = 0.8F;    // cada clique rápido encurta a duração
	// Modo ícone: a espada é desenhada de frente, como o ícone do inventário.
	public static final boolean ICON_MODE = true;
	public static final float ICON_SCALE = 0.25F;         // tamanho do ícone
	public static final float ICON_BASE_X = 0.0F;         // posição base (+ direita)
	public static final float ICON_BASE_Y = 0.20F;        // posição base (+ cima)
	public static final float ICON_TILT_DEGREES = 30.0F;  // inclinação base (+ = ponta mais para cima)
	public static final float ICON_PIVOT_X = -0.3F;       // ponto fixo do giro (cabo), em unidades do ícone
	public static final float ICON_PIVOT_Y = -0.3F;
	private static float startPhase = 1.0F;
	private static long startNanos = 0L;
	private static float seconds = BASE_SECONDS;

	private SwingState() {}

	public static void init() {
		ClientTickEvents.END_CLIENT_TICK.register(SwingState::tick);
	}

	/** Chamado a cada clique de golpe. Se já está animando, continua do ponto atual, mais rápido. */
	public static void onSwingStart() {
		float current = progress();
		if (current < 1.0F) {
			seconds = Math.max(MIN_SECONDS, seconds * COMBO_FACTOR);
			startPhase = current;
		} else {
			seconds = BASE_SECONDS;
			startPhase = 0.0F;
		}
		startNanos = System.nanoTime();
	}

	/** 0..1 enquanto a animação roda; 1 quando está parada. */
	public static float progress() {
		float p = startPhase + (System.nanoTime() - startNanos) / 1.0E9F / seconds;
		return Math.min(p, 1.0F);
	}

	private static void tick(Minecraft client) {
		if (client.player == null) {
			return;
		}
		float scale = client.player.getAttackStrengthScale(0.0F);
		if (scale < lastScale - 0.5F) {
			charged = lastScale >= 0.9F;
		}
		lastScale = scale;
	}
}
