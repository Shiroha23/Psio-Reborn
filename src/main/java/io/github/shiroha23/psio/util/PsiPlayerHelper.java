package io.github.shiroha23.psio.util;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import vazkii.psi.common.network.PsiNetwork;
import vazkii.psi.common.core.handler.PlayerData;
import vazkii.psi.common.core.handler.PlayerDataHandler;
import vazkii.psi.common.network.message.MessageDataSync;

/**
 * Small helpers around Psi's player data.
 */
public final class PsiPlayerHelper {

    public static PlayerData data(Player player) {
        return PlayerDataHandler.get(player);
    }

    public static int missingPsi(Player player) {
        PlayerData data = data(player);
        return Math.max(0, data.getTotalPsi() - data.getAvailablePsi());
    }

    /**
     * Adds Psi directly to the player's bar (server side) and syncs it to the client.
     *
     * @return the amount actually added
     */
    public static int addPsi(Player player, int amount) {
        PlayerData data = data(player);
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
            PsiNetwork.sendToPlayer(sp, new MessageDataSync(data(sp)));
        }
    }

    private PsiPlayerHelper() {
    }
}
