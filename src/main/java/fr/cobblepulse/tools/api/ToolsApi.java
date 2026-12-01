package fr.cobblepulse.tools.api;

import fr.cobblepulse.tools.lure.LureContent;
import fr.cobblepulse.tools.lure.LureDefs;
import fr.cobblepulse.tools.lure.LureItem;
import fr.cobblepulse.tools.lure.LureTicker;
import fr.cobblepulse.tools.lure.LuresConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * API publique pour les autres mods CobblePulse (Utils l'appelle par reflexion, sans dependance de compilation).
 * Signatures stables : ne pas les changer sans mettre a jour CobblePulse Utils (integration/ToolsBridge).
 */
public final class ToolsApi {
    private ToolsApi() {}

    /** Multiplicateur de la chance de promotion en Boss d'une apparition causee par ce joueur (1 sans leurre Boss). */
    public static double bossMultiplier(ServerPlayer player) {
        return player == null ? 1 : LureTicker.multiplier(player.getUUID(), LureDefs.Category.BOSS);
    }

    /**
     * /repair : -1 si l'objet n'est pas un leurre (traitement normal), 0 si c'est un leurre non reparable ou intact,
     * 1 s'il vient d'etre repare (duree remise a neuf, selon allow_repair de lures.json).
     */
    public static int repair(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof LureItem li)) return -1;
        if (!Boolean.TRUE.equals(LuresConfig.get().entry(li.def).allow_repair)) return 0;
        if (LureItem.used(stack) <= 0) return 0;
        stack.remove(LureContent.LURE_USED);
        return 1;
    }
}
