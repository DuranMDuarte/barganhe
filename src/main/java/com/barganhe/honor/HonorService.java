package com.barganhe.honor;

import com.barganhe.Config;
import com.barganhe.network.HonorNotificationPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

/** Altera a honra e avisa o jogador (HUD no cliente, com fallback no chat). */
public final class HonorService {

    /** Devolve a nova honra. */
    public static int change(ServerPlayer player, int delta, String reason) {
        if (!Config.HONOR_ENABLED.get() || delta == 0) return HonorStore.get(player);
        int old = HonorStore.get(player);
        int now = Honor.clamp(old + delta);
        if (now == old) return old;
        HonorStore.set(player, now);
        notifyPlayer(player, now - old, now, reason, old);
        return now;
    }

    /** Ganho com teto diário (dia do jogo) por categoria, para a honra não ser fácil de acumular. */
    public static void changeCapped(ServerPlayer player, String category, int amount, int dailyCap, String reason) {
        if (!Config.HONOR_ENABLED.get() || amount <= 0 || HonorStore.get(player) >= Honor.MAX) return;
        long today = player.server.overworld().getDayTime() / 24000L;
        change(player, HonorStore.takeAllowance(player, category, amount, dailyCap, today), reason);
    }

    public static void notifyPlayer(ServerPlayer player, int delta, int newHonor, String reason, int oldHonor) {
        String tier = Honor.tier(newHonor).label;
        boolean tierChanged = Honor.tier(oldHonor) != Honor.tier(newHonor);
        if (player.connection != null
                && NetworkRegistry.hasChannel(player.connection, HonorNotificationPayload.TYPE.id())) {
            PacketDistributor.sendToPlayer(player,
                    new HonorNotificationPayload(delta, newHonor, reason, tier, tierChanged));
            return;
        }
        if (Config.CLEAN_CHAT.get()) return;
        ChatFormatting color = delta >= 0 ? ChatFormatting.GOLD : ChatFormatting.RED;
        player.sendSystemMessage(Component.literal("[Barganhe] Honra " + (delta > 0 ? "+" : "") + delta + ": "
                + reason + " (Honra: " + newHonor + " - " + tier + ")").withStyle(color));
    }

    private HonorService() {}
}
