package com.psioreborn.psio.util;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import vazkii.psi.common.core.handler.PlayerDataHandler;
import vazkii.psi.common.network.message.MessageDataSync;

/**
 * Small helpers around Psi's player data.
 */
public final class PsiPlayerHelper {

    public static PlayerDataHandler.PlayerData data(Player player) {
        return PlayerDataHandler.get(player);
    }

    public static int missingPsi(Player player) {
        PlayerDataHandler.PlayerData data = data(player);
        return Math.max(0, data.getTotalPsi() - data.getAvailablePsi());
    }

    /**
     * Adds PSI directly to the player's bar (server side) and syncs it to the client.
     *
     * @return the amount actually added
     */
    public static int addPsi(Player player, int amount) {
        PlayerDataHandler.PlayerData data = data(player);
        int moved = Math.min(Math.max(amount, 0), Math.max(0, data.getTotalPsi() - data.availablePsi));
        if (moved > 0) {
            data.availablePsi += moved;
            data.save();
            sync(player);
        }
        return moved;
    }

    public static void sync(Player player) {
        // detached/fake players may have no connection
        if (player instanceof ServerPlayer sp && sp.connection != null) {
            PacketDistributor.sendToPlayer(sp, new MessageDataSync(data(sp)));
        }
    }

    private PsiPlayerHelper() {
    }
}
