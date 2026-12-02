package io.github.shiroha23.psio.event;

import io.github.shiroha23.psio.Psio;
import io.github.shiroha23.psio.PsioConfig;
import io.github.shiroha23.psio.util.CellInventory;
import io.github.shiroha23.psio.util.PsiPlayerHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.RegenPsiEvent;
import vazkii.psi.api.event.PsiEvents;
import vazkii.psi.common.core.handler.PlayerData;
import vazkii.psi.common.core.handler.PlayerDataHandler;

import java.lang.ref.WeakReference;

/**
 * The heart of Psio: Psi no longer regenerates for free. Each tick of regeneration has to be paid for with
 * charge drawn from Psi cells in the player's inventory.
 */
@EventBusSubscriber(modid = Psio.MOD_ID)
public final class PsiCostHandler {

    /** Cooldown applied when the player has no charge left, so we do not scan the inventory every tick. */
    private static final int EMPTY_COOLDOWN = 20;

    /** Psi 1.21.1-110 posts its events on its own bus ({@link PsiEvents}), not NeoForge's. */
    public static void registerPsiEvents() {
        PsiEvents.register(RegenPsiEvent.class, PsiCostHandler::onPsiRegen);
    }

    public static void onPsiRegen(RegenPsiEvent event) {
        Player player = event.getPlayer();
        if (player.isCreative() && PsioConfig.get(PsioConfig.CREATIVE_FREE_REGEN)) {
            return;
        }
        if (event.getRegenCooldown() > 0) {
            return;
        }
        boolean cadCosts = PsioConfig.get(PsioConfig.CAD_REGEN_COSTS_CELLS);
        int playerWanted = event.getPlayerRegen();
        int cadWanted = cadCosts ? event.getCadRegen() : 0;
        int wanted = playerWanted + cadWanted;
        if (wanted <= 0) {
            return;
        }
        // Psi runs regeneration on both sides. Only the server can know what the cells really hold (the client's
        // copy lags a tick behind), and it sends the new Psi value to the client every tick it changes. So the
        // client does not predict at all; predicting from stale cells made the Psi bar overshoot and snap back.
        if (player.level().isClientSide()) {
            event.removeRegen(event.getRegenRate());
            return;
        }
        int drawn = CellInventory.drain(player, wanted, false);
        if (drawn >= wanted) {
            return; // fully paid for
        }
        if (drawn <= 0) {
            if (cadCosts || event.getCadRegen() <= 0) {
                // nothing at all regenerates; this also stops Psi from clearing the overflow state for free
                event.removeRegen(event.getRegenRate());
                event.setRegenCooldown(EMPTY_COOLDOWN);
            } else {
                event.setMaxPlayerRegen(0); // only the CAD regenerates, for free (config)
            }
            return;
        }
        // partially paid: split what was drawn between the CAD and the player in Psi's own order
        int cadPaid = !cadCosts ? event.getCadRegen()
                : event.willRegenCadFirst() ? Math.min(cadWanted, drawn) : Math.max(0, drawn - playerWanted);
        int playerPaid = drawn - (cadCosts ? cadPaid : 0);
        if (cadCosts) {
            event.setMaxCadRegen(cadPaid);
        }
        event.setMaxPlayerRegen(playerPaid);
    }

    /**
     * Marks the XP that follows as coming from an orb. Like the original mod, only XP orbs are converted,
     * not XP from commands or other sources. The conversion itself happens in {@link #onXpChange} so that it
     * runs after Mending has taken its share and works per orb unit even for merged orbs.
     */
    private static WeakReference<Player> pendingOrbPlayer = new WeakReference<>(null);
    private static int pendingOrbTick;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onXpPickup(PlayerXpEvent.PickupXp event) {
        if (!event.isCanceled()) {
            pendingOrbPlayer = new WeakReference<>(event.getEntity());
            pendingOrbTick = event.getEntity().tickCount;
        }
    }

    /** Part of the XP a player gains from orbs is converted into Psi, as long as their Psi bar is not full. */
    @SubscribeEvent
    public static void onXpChange(PlayerXpEvent.XpChange event) {
        Player player = event.getEntity();
        boolean fromOrb = pendingOrbPlayer.get() == player && pendingOrbTick == player.tickCount;
        pendingOrbPlayer = new WeakReference<>(null);
        int xp = event.getAmount();
        if (!fromOrb || xp <= 0 || player.level().isClientSide()) {
            return;
        }
        double fraction = PsioConfig.XP_PSI_FRACTION.get();
        double multiplier = PsioConfig.XP_PSI_MULTIPLIER.get();
        if (fraction <= 0D) {
            return;
        }
        int missing = PsiPlayerHelper.missingPsi(player);
        if (missing <= 0) {
            return;
        }
        double portion = Math.min(missing, xp * fraction * multiplier);
        int xpSpent = (int) Math.floor(portion / multiplier);
        event.setAmount(xp - xpSpent);
        PsiPlayerHelper.addPsi(player, (int) Math.ceil(portion));
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !PsioConfig.UNLOCK_ALL_ON_JOIN.get()) {
            return;
        }
        PlayerData data = PlayerDataHandler.get(player);
        // piece groups are a datapack registry in Psi 1.21.1-110
        player.registryAccess().registry(PsiAPI.SPELL_PIECE_GROUP_REGISTRY_KEY).ifPresent(groups -> {
            for (ResourceLocation group : groups.keySet()) {
                data.unlockPieceGroup(group);
            }
        });
    }

    private PsiCostHandler() {
    }
}
