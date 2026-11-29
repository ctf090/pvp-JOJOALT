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

	private SwingState() {}

	public static void init() {
		ClientTickEvents.END_CLIENT_TICK.register(SwingState::tick);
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
