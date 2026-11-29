package com.ctf.pvpctf.client;

import net.fabricmc.api.ClientModInitializer;

public class PvpCtfClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		SwingState.init();
	}
}
