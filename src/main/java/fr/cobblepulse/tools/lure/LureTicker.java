package fr.cobblepulse.tools.lure;

import fr.cobblepulse.tools.CobblePulseTools;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Decompte des leurres portes : tous les {@code tick_interval} ticks, chaque leurre actif perd ce temps ; a zero il
 * redevient un pendentif vide. Tient a jour la liste des leurres actifs de chaque joueur (lue par les apparitions, le
 * shiny et le Boss) et l'effet de statut visuel correspondant.
 */
public final class LureTicker {
    /** Leurre actif d'un joueur : definition, reglage, temps restant (ticks). */
    public record Active(LureDefs.Def def, LuresConfig.Entry entry, int remaining) {}

    private static final Map<UUID, List<Active>> ACTIVE = new ConcurrentHashMap<>();

    private LureTicker() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(LureTicker::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> ACTIVE.remove(h.getPlayer().getUUID()));
    }

    public static List<Active> active(UUID player) {
        List<Active> l = player == null ? null : ACTIVE.get(player);
        return l == null ? List.of() : l;
    }

    /** Tests : force la liste des leurres actifs d'un joueur. */
    public static void setActive(UUID player, List<Active> l) {
        if (l == null || l.isEmpty()) ACTIVE.remove(player);
        else ACTIVE.put(player, Collections.unmodifiableList(new ArrayList<>(l)));
    }

    private static void tick(MinecraftServer server) {
        int interval = LuresConfig.get().settings.tick_interval;
        if (server.getTickCount() % interval != 0) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            try {
                tickPlayer(p, interval);
            } catch (Throwable t) {
                CobblePulseTools.LOG.warn("[CobblePulse-Tools] Leurres de {} : {}", p.getGameProfile().getName(), t.toString());
            }
        }
    }

    /** Un pas de decompte pour un joueur (public pour les tests). */
    public static void tickPlayer(ServerPlayer p, int elapsed) {
        LuresConfig cfg = LuresConfig.get();
        List<Active> now = new ArrayList<>();
        if (!p.isSpectator()) {
            List<LureSlots.Worn> worn = new ArrayList<>(LureSlots.worn(p));
            if (!cfg.settings.require_accessory_slot) {
                var inv = p.getInventory();
                for (int i = 0; i < inv.getContainerSize(); i++) {
                    if (inv.getItem(i).getItem() instanceof LureItem) worn.add(new LureSlots.Worn(inv, i, null));
                }
            }
            for (LureSlots.Worn w : worn) {
                ItemStack st = w.stack();
                if (!(st.getItem() instanceof LureItem li)) continue;
                LuresConfig.Entry e = cfg.entry(li.def);
                if (!Boolean.TRUE.equals(e.enabled)) continue;
                int total = li.totalTicks();
                int before = LureItem.used(st);
                int used = Math.min(total, before + elapsed);
                int remaining = total - used;
                if (remaining <= 0) {
                    // l'emplacement se vide ; le pendentif vide va dans l'inventaire (au sol s'il est plein)
                    w.set(ItemStack.EMPTY);
                    ItemStack empty = new ItemStack(LureContent.emptyPendant(li.def));
                    if (!p.getInventory().add(empty)) p.drop(empty, false);
                    p.inventoryMenu.broadcastChanges();
                    p.sendSystemMessage(Component.translatable("lure.cobblepulse_tools.expired", st.getHoverName(),
                            LureContent.emptyPendant(li.def).getDescription()).withStyle(ChatFormatting.GOLD));
                    p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.7f, 1.2f);
                    continue;
                }
                ItemStack copy = st.copy();
                LureItem.stripEnchantments(copy);
                copy.set(LureContent.LURE_USED, used);
                w.set(copy);
                int warn = cfg.settings.warn_seconds * 20;
                if (warn > 0 && total - before > warn && remaining <= warn) {
                    p.displayClientMessage(Component.translatable("lure.cobblepulse_tools.warn", st.getHoverName(), LureItem.clock(remaining))
                            .withStyle(ChatFormatting.YELLOW), true);
                }
                now.add(new Active(li.def, e, remaining));
            }
        }
        setActive(p.getUUID(), now);
        syncEffects(p, now);
    }

    /** Effets de statut : un par leurre actif (niveau II pour un fort), retires quand le leurre ne l'est plus. */
    static void syncEffects(ServerPlayer p, List<Active> now) {
        Map<Holder<MobEffect>, Active> want = new HashMap<>();
        for (Active a : now) {
            Holder<MobEffect> h = LureContent.EFFECTS.get(a.def().effectPath());
            if (h == null) continue;
            Active prev = want.get(h);
            if (prev == null || (a.def().strong() && !prev.def().strong())) want.put(h, a);
        }
        for (Holder<MobEffect> h : LureContent.EFFECTS.values()) {
            Active a = want.get(h);
            MobEffectInstance cur = p.getEffect(h);
            if (a == null) {
                if (cur != null) p.removeEffect(h);
                continue;
            }
            int amp = a.def().strong() ? 1 : 0;
            if (cur == null || cur.getAmplifier() != amp || Math.abs(cur.getDuration() - a.remaining()) > 40) {
                if (cur != null) p.removeEffect(h);
                p.addEffect(new MobEffectInstance(h, a.remaining(), amp, false, false, true));
            }
        }
    }

    /** Produit des multiplicateurs des leurres actifs d'une categorie (1 si aucun). */
    public static double multiplier(UUID player, LureDefs.Category cat) {
        double m = 1;
        for (Active a : active(player)) {
            if (a.def().category() == cat && a.entry().multiplier != null) m *= a.entry().multiplier;
        }
        return m;
    }

    /** Chance cumulee de talent cache. */
    public static double hiddenAbilityChance(UUID player) {
        double miss = 1;
        for (Active a : active(player)) {
            if (a.def().category() == LureDefs.Category.HIDDEN_ABILITY && a.entry().bonus_chance != null) miss *= 1 - a.entry().bonus_chance;
        }
        return 1 - miss;
    }
}
