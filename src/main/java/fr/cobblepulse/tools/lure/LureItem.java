package fr.cobblepulse.tools.lure;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.Locale;

/**
 * Leurre : se porte dans l'emplacement « Leurre » d'Accessories. Sa duree s'use au temps passe equipe (composant
 * lure_used) ; la barre sous l'icone montre le temps restant. Epuise, il redevient un pendentif vide.
 */
public class LureItem extends Item {
    public final LureDefs.Def def;

    public LureItem(LureDefs.Def def, Properties props) {
        super(props);
        this.def = def;
    }

    public static int used(ItemStack st) {
        Integer v = st.get(LureContent.LURE_USED);
        return v == null ? 0 : Math.max(0, v);
    }

    public int totalTicks() {
        return LuresConfig.get().durationTicks(def);
    }

    public int remainingTicks(ItemStack st) {
        return Math.max(0, totalTicks() - used(st));
    }

    /** Pas d'enchantement : refuse par la table, et retire s'il arrive autrement (enclume en creatif, commande). */
    @Override
    public boolean isEnchantable(ItemStack st) {
        return false;
    }

    @Override
    public void inventoryTick(ItemStack st, net.minecraft.world.level.Level level, net.minecraft.world.entity.Entity e, int slot, boolean selected) {
        if (!level.isClientSide) stripEnchantments(st);
    }

    /** Retire enchantements et livres stockes. Vrai si quelque chose a ete retire. */
    public static boolean stripEnchantments(ItemStack st) {
        boolean had = st.isEnchanted() || st.has(net.minecraft.core.component.DataComponents.STORED_ENCHANTMENTS);
        if (had) {
            st.remove(net.minecraft.core.component.DataComponents.ENCHANTMENTS);
            st.remove(net.minecraft.core.component.DataComponents.STORED_ENCHANTMENTS);
        }
        return had;
    }

    @Override
    public boolean isBarVisible(ItemStack st) {
        return used(st) > 0;
    }

    @Override
    public int getBarWidth(ItemStack st) {
        int total = Math.max(1, totalTicks());
        return Math.round(13.0f * remainingTicks(st) / total);
    }

    @Override
    public int getBarColor(ItemStack st) {
        float f = Math.max(0.0f, (float) remainingTicks(st) / Math.max(1, totalTicks()));
        return Mth.hsvToRgb(f / 3.0f, 1.0f, 1.0f);
    }

    public static String clock(int ticks) {
        int s = Math.max(0, ticks / 20);
        return s / 60 + ":" + String.format(Locale.ROOT, "%02d", s % 60);
    }

    /** « ×1,5 » / « +15 % » selon la categorie. */
    public static String power(LureDefs.Def d, LuresConfig.Entry e) {
        if (d.category() == LureDefs.Category.HIDDEN_ABILITY) {
            double b = e.bonus_chance == null ? 0 : e.bonus_chance;
            return "+" + trim(b * 100) + " %";
        }
        return "×" + trim(e.multiplier == null ? 1 : e.multiplier);
    }

    private static String trim(double v) {
        String s = String.format(Locale.FRANCE, "%.2f", v);
        s = s.replaceAll("0+$", "");
        return s.endsWith(",") ? s.substring(0, s.length() - 1) : s;
    }

    @Override
    public void appendHoverText(ItemStack st, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        LuresConfig.Entry e = LuresConfig.get().entry(def);
        String target = "lure.cobblepulse_tools." + def.category().id + "." + def.target();
        lines.add(Component.translatable("lure.cobblepulse_tools.effect." + def.category().id, power(def, e), Component.translatable(target))
                .withStyle(ChatFormatting.AQUA));
        int total = totalTicks();
        int used = used(st);
        if (used > 0) {
            lines.add(Component.translatable("lure.cobblepulse_tools.time_left", clock(total - Math.min(used, total)), clock(total))
                    .withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(Component.translatable("lure.cobblepulse_tools.duration", clock(total)).withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable(LuresConfig.get().settings.require_accessory_slot ? "lure.cobblepulse_tools.wear_slot"
                : "lure.cobblepulse_tools.wear_any").withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.translatable(Boolean.TRUE.equals(e.allow_repair) ? "lure.cobblepulse_tools.repair_yes" : "lure.cobblepulse_tools.repair_no")
                .withStyle(ChatFormatting.DARK_GRAY));
        if (!Boolean.TRUE.equals(e.enabled)) lines.add(Component.translatable("lure.cobblepulse_tools.disabled").withStyle(ChatFormatting.RED));
    }
}
