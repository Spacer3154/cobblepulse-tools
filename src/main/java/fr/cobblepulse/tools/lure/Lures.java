package fr.cobblepulse.tools.lure;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.spawning.influence.SpawningInfluence;
import com.cobblemon.mod.common.api.spawning.spawner.PlayerSpawnerFactory;
import fr.cobblepulse.tools.CobblePulseTools;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;
import net.minecraft.server.level.ServerPlayer;

/** Branchements des leurres : contenu, decompte, influence de spawn par joueur, taux de shiny. */
public final class Lures {
    private Lures() {}

    public static void init() {
        LuresConfig.load();
        LureContent.register();
        LureTicker.register();
        // une influence par joueur : poids des apparitions (type / groupe d'oeuf / EV) et talent cache
        Function1<ServerPlayer, SpawningInfluence> builder = p -> new LureInfluence(p.getUUID());
        PlayerSpawnerFactory.INSTANCE.getInfluenceBuilders().add(builder);
        // shiny : Cobblemon calcule un « taux » (1 chance sur N) ; le leurre le divise
        CobblemonEvents.SHINY_CHANCE_CALCULATION.subscribe(Priority.NORMAL, e -> {
            e.addModificationFunction((rate, player, pokemon) -> {
                if (player == null) return rate;
                double m = LureTicker.multiplier(player.getUUID(), LureDefs.Category.SHINY);
                return m <= 1 ? rate : (float) Math.max(1.0, rate / m);
            });
            return Unit.INSTANCE;
        });
        CobblePulseTools.LOG.info("[CobblePulse-Tools] {} leurres prêts (emplacement Accessories « {} »)", LureDefs.ALL.size(), LureSlots.SLOT);
    }
}
