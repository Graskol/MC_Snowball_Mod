package com.snowballarena.client;

import net.minecraft.client.Minecraft;

/**
 * Isolated client-only screen opener invoked through DistExecutor from common items.
 */
public final class ClientScreenHooks {
    private ClientScreenHooks() {
    }

    public static void openHandbookScreen() {
        Minecraft.getInstance().setScreen(new ArenaHandbookScreen());
    }
}
