package fr.cobblepulse.tools.lure;

import com.mojang.serialization.Codec;
import fr.cobblepulse.tools.CobblePulseTools;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

import java.util.LinkedHashMap;
import java.util.Map;

/** Enregistrement : composant de duree consommee, 82 leurres, 2 pendentifs vides, effets de statut, onglet creatif. */
public final class LureContent {
    /** Ticks deja consommes (absent = leurre neuf). Pas de durabilite vanilla : ni enclume, ni meule, ni Raccommodage. */
    public static DataComponentType<Integer> LURE_USED;
    public static Item EMPTY_SILVER_PENDANT;
    public static Item EMPTY_GOLD_PENDANT;
    public static final Map<String, LureItem> ITEMS = new LinkedHashMap<>();
    public static final Map<String, Holder<MobEffect>> EFFECTS = new LinkedHashMap<>();

    private LureContent() {}

    public static void register() {
        LURE_USED = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, CobblePulseTools.id("lure_used"),
                DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());
        EMPTY_SILVER_PENDANT = Registry.register(BuiltInRegistries.ITEM, CobblePulseTools.id("empty_silver_pendant"),
                new PendantItem(new Item.Properties().stacksTo(16)));
        EMPTY_GOLD_PENDANT = Registry.register(BuiltInRegistries.ITEM, CobblePulseTools.id("empty_gold_pendant"),
                new PendantItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
        for (LureDefs.Def d : LureDefs.ALL) {
            Rarity r = switch (d.category()) {
                case SHINY, BOSS -> d.strong() ? Rarity.EPIC : Rarity.RARE;
                default -> d.strong() ? Rarity.RARE : Rarity.UNCOMMON;
            };
            LureItem it = Registry.register(BuiltInRegistries.ITEM, CobblePulseTools.id(d.itemPath()),
                    new LureItem(d, new Item.Properties().stacksTo(1).rarity(r)));
            ITEMS.put(d.key(), it);
        }
        for (LureDefs.Def d : LureDefs.effectRepresentatives()) {
            EFFECTS.put(d.effectPath(), Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, CobblePulseTools.id(d.effectPath()),
                    new LureEffect(LureArt.effectColor(d))));
        }
        CreativeModeTab tab = FabricItemGroup.builder()
                .icon(() -> new ItemStack(ITEMS.get("type_fire_strong")))
                .title(Component.translatable("itemGroup.cobblepulse_tools.lures"))
                .displayItems((params, out) -> {
                    out.accept(EMPTY_SILVER_PENDANT);
                    out.accept(EMPTY_GOLD_PENDANT);
                    // faible puis fort, cote a cote
                    for (LureDefs.Def d : LureDefs.ALL) {
                        if (d.strong()) continue;
                        out.accept(ITEMS.get(d.key()));
                        out.accept(ITEMS.get(d.key().replaceAll("_weak$", "_strong")));
                    }
                })
                .build();
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, CobblePulseTools.id("lures"), tab);
    }

    public static Item emptyPendant(LureDefs.Def d) {
        String id = LuresConfig.get().settings.empty_pendants.get(d.tier().id);
        try {
            var rl = net.minecraft.resources.ResourceLocation.tryParse(id == null ? "" : id);
            if (rl != null && BuiltInRegistries.ITEM.containsKey(rl)) return BuiltInRegistries.ITEM.get(rl);
        } catch (Exception ignored) {
        }
        return d.strong() ? EMPTY_GOLD_PENDANT : EMPTY_SILVER_PENDANT;
    }
}
