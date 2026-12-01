package fr.cobblepulse.tools.test;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.abilities.PotentialAbility;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.pokemon.ShinyChanceCalculationEvent;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.spawner.PlayerSpawnerFactory;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.FormData;
import fr.cobblepulse.tools.CobblePulseTools;
import fr.cobblepulse.tools.api.ToolsApi;
import fr.cobblepulse.tools.lure.LureContent;
import fr.cobblepulse.tools.lure.LureDefs;
import fr.cobblepulse.tools.lure.LureInfluence;
import fr.cobblepulse.tools.lure.LureItem;
import fr.cobblepulse.tools.lure.LureSlots;
import fr.cobblepulse.tools.lure.LureTicker;
import fr.cobblepulse.tools.lure.LuresConfig;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.Enchantments;

import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;

/** Auto-tests serveur des leurres (lances par SelfTest). */
final class LureSelfTest {
    private LureSelfTest() {}

    private static void check(String n, boolean ok, String d) {
        SelfTest.check(n, ok, d);
    }

    private static LureTicker.Active active(String key) {
        LureDefs.Def d = LureDefs.BY_KEY.get(key);
        return new LureTicker.Active(d, LuresConfig.get().entry(d), 1000);
    }

    static void content(MinecraftServer server) {
        check("leurres_enregistres", LureContent.ITEMS.size() == 82 && LureContent.EFFECTS.size() == 41
                && BuiltInRegistries.ITEM.containsKey(CobblePulseTools.id("empty_silver_pendant"))
                && BuiltInRegistries.ITEM.containsKey(CobblePulseTools.id("lure_egg_group_water_3_strong")), LureContent.ITEMS.size() + " / " + LureContent.EFFECTS.size());
        int found = 0;
        StringBuilder missing = new StringBuilder();
        for (LureDefs.Def d : LureDefs.ALL) {
            if (server.getRecipeManager().byKey(CobblePulseTools.id("lures/" + d.key())).isPresent()) found++;
            else missing.append(d.key()).append(' ');
        }
        for (String p : new String[]{"empty_silver_pendant", "empty_gold_pendant"}) {
            if (server.getRecipeManager().byKey(CobblePulseTools.id("lures/" + p)).isPresent()) found++;
            else missing.append(p).append(' ');
        }
        check("leurres_recettes_toutes_chargees", found == 84, found + " " + missing);
        var fire = server.getRecipeManager().byKey(CobblePulseTools.id("lures/type_fire_strong"));
        Item shard = BuiltInRegistries.ITEM.get(ResourceLocation.parse("mega_showdown:fire_tera_shard"));
        boolean shardOk = false, ingot = false, pendant = false;
        if (fire.isPresent()) {
            for (Ingredient i : fire.get().value().getIngredients()) {
                shardOk |= shard != Items.AIR && i.test(new ItemStack(shard));
                ingot |= i.test(new ItemStack(Items.GOLD_INGOT));
                pendant |= i.test(new ItemStack(LureContent.EMPTY_GOLD_PENDANT));
            }
        }
        check("recette_type_tera_shard_or", shardOk && ingot && pendant, String.valueOf(fire.isPresent()));
        var pend = server.getRecipeManager().byKey(CobblePulseTools.id("lures/empty_silver_pendant"));
        long strings = pend.map(r -> r.value().getIngredients().stream().filter(i -> i.test(new ItemStack(Items.STRING))).count()).orElse(0L);
        long iron = pend.map(r -> r.value().getIngredients().stream().filter(i -> i.test(new ItemStack(Items.IRON_INGOT))).count()).orElse(0L);
        check("recette_pendentif_2_ficelles_4_lingots", strings == 2 && iron == 4, strings + " ficelles, " + iron + " lingots");
        TagKey<Item> slotTag = TagKey.create(Registries.ITEM, ResourceLocation.parse("accessories:cobblepulse_lure"));
        boolean allTagged = LureContent.ITEMS.values().stream().allMatch(i -> new ItemStack(i).is(slotTag));
        check("leurres_dans_le_tag_d_emplacement", allTagged && !new ItemStack(LureContent.EMPTY_GOLD_PENDANT).is(slotTag), "");
        LuresConfig c = LuresConfig.get();
        check("lures_json_defaut", java.nio.file.Files.exists(LuresConfig.path()) && c.lures.size() >= 82
                        && c.entry(LureDefs.BY_KEY.get("type_fire_weak")).multiplier == 1.25 && c.entry(LureDefs.BY_KEY.get("type_fire_strong")).multiplier == 2.5
                        && c.entry(LureDefs.BY_KEY.get("egg_group_monster_weak")).multiplier == 1.25 && c.entry(LureDefs.BY_KEY.get("ev_hp_strong")).multiplier == 2.5
                        && c.entry(LureDefs.BY_KEY.get("shiny_weak")).multiplier == 1.3 && c.entry(LureDefs.BY_KEY.get("shiny_strong")).multiplier == 1.8
                        && c.entry(LureDefs.BY_KEY.get("boss_weak")).multiplier == 1.25 && c.entry(LureDefs.BY_KEY.get("boss_strong")).multiplier == 1.75
                        && c.entry(LureDefs.BY_KEY.get("hidden_ability_weak")).bonus_chance == 0.013
                        && c.entry(LureDefs.BY_KEY.get("hidden_ability_strong")).bonus_chance == 0.018
                        && c.entry(LureDefs.BY_KEY.get("type_fire_weak")).allow_repair && !c.entry(LureDefs.BY_KEY.get("type_fire_strong")).allow_repair
                        && c.durationSeconds(LureDefs.BY_KEY.get("shiny_weak")) == 300 && c.durationSeconds(LureDefs.BY_KEY.get("boss_strong")) == 600,
                c.lures.size() + " entrées");
        check("leurres_non_enchantables", !new ItemStack(LureContent.ITEMS.get("type_fire_strong")).isEnchantable()
                && !new ItemStack(LureContent.EMPTY_GOLD_PENDANT).isEnchantable(), "");
    }

    /** Porteur simule (vrai ServerPlayer de Fabric) : emplacement Accessories, decompte, epuisement, effets. */
    static void wearing(MinecraftServer server) {
        ServerLevel lvl = server.overworld();
        ServerPlayer fake = FakePlayer.get(lvl);
        boolean slot = LureSlots.container(fake) != null;
        check("emplacement_leurre_accessories", slot && LureSlots.container(fake).getAccessories().getContainerSize() == 1,
                slot ? "taille " + LureSlots.container(fake).getAccessories().getContainerSize() : "absent");
        if (!slot) return;
        LureItem fire = LureContent.ITEMS.get("type_fire_strong");
        ItemStack st = new ItemStack(fire);
        st.enchant(lvl.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.UNBREAKING), 1);
        LureSlots.equip(fake, st);
        LureTicker.tickPlayer(fake, 20);
        ItemStack worn = LureSlots.container(fake).getAccessories().getItem(0);
        Holder<MobEffect> eff = LureContent.EFFECTS.get("lure_type_fire");
        MobEffectInstance inst = fake.getEffect(eff);
        check("leurre_porte_decompte", worn.is(fire) && LureItem.used(worn) == 20 && LureTicker.active(fake.getUUID()).size() == 1,
                "used=" + LureItem.used(worn) + " actifs=" + LureTicker.active(fake.getUUID()).size());
        check("leurre_effet_de_statut", inst != null && inst.getAmplifier() == 1 && Math.abs(inst.getDuration() - (12000 - 20)) <= 2 && !inst.isVisible(),
                inst == null ? "absent" : inst.getAmplifier() + " " + inst.getDuration());
        check("leurre_porte_desenchante", !worn.isEnchanted(), "");
        // epuisement : plus que 10 ticks sur un leurre faible
        LureItem water = LureContent.ITEMS.get("type_water_weak");
        ItemStack w = new ItemStack(water);
        w.set(LureContent.LURE_USED, water.totalTicks() - 10);
        LureSlots.equip(fake, w);
        int before = fake.getInventory().countItem(LureContent.EMPTY_SILVER_PENDANT);
        LureTicker.tickPlayer(fake, 20);
        ItemStack after = LureSlots.container(fake).getAccessories().getItem(0);
        int pendants = fake.getInventory().countItem(LureContent.EMPTY_SILVER_PENDANT);
        check("leurre_epuise_pendentif_vide", after.isEmpty() && pendants == before + 1 && LureTicker.active(fake.getUUID()).isEmpty()
                && fake.getEffect(eff) == null && fake.getEffect(LureContent.EFFECTS.get("lure_type_water")) == null,
                "emplacement=" + after + " pendentifs " + before + " -> " + pendants);
        // leurre desactive : ni effet ni usure
        LuresConfig.Entry e = LuresConfig.get().entry(LureDefs.BY_KEY.get("shiny_strong"));
        e.enabled = false;
        LureSlots.equip(fake, new ItemStack(LureContent.ITEMS.get("shiny_strong")));
        LureTicker.tickPlayer(fake, 20);
        check("leurre_desactive_sans_effet", LureTicker.active(fake.getUUID()).isEmpty()
                && LureItem.used(LureSlots.container(fake).getAccessories().getItem(0)) == 0, "");
        e.enabled = true;
        LureSlots.equip(fake, ItemStack.EMPTY);
        LureTicker.tickPlayer(fake, 20);
    }

    /** Effets sur les apparitions, le shiny, le talent cache, le Boss et /repair. */
    static void effects(MinecraftServer server) {
        ServerLevel lvl = server.overworld();
        ServerPlayer fake = FakePlayer.get(lvl);
        UUID id = fake.getUUID();
        // poids des apparitions sur les vraies entrees du spawn pool (Cobblemon + datapack de test)
        List<SpawnDetail> details = PlayerSpawnerFactory.INSTANCE.getSpawnPool().getDetails();
        SpawnDetail fireD = null, waterOnly = null, dragonEgg = null, spaYield = null, datapack = null;
        for (SpawnDetail d : details) {
            FormData f = LureInfluence.formOf(d);
            if (f == null) continue;
            if (f.getSpecies().getName().equalsIgnoreCase("Leurrix")) datapack = d;
            if (fireD == null && LureInfluence.matches(LureDefs.BY_KEY.get("type_fire_strong"), f)) fireD = d;
            if (waterOnly == null && LureInfluence.matches(LureDefs.BY_KEY.get("type_water_strong"), f)
                    && !LureInfluence.matches(LureDefs.BY_KEY.get("type_fire_strong"), f)) waterOnly = d;
            if (dragonEgg == null && LureInfluence.matches(LureDefs.BY_KEY.get("egg_group_dragon_strong"), f)) dragonEgg = d;
            if (spaYield == null && LureInfluence.matches(LureDefs.BY_KEY.get("ev_spa_strong"), f)) spaYield = d;
        }
        LureTicker.setActive(id, List.of(active("type_fire_strong")));
        LureInfluence inf = new LureInfluence(id);
        check("leurre_type_poids_apparition", fireD != null && waterOnly != null && Math.abs(inf.affectWeight(fireD, null, 10f) - 25f) < 1e-3
                && inf.affectWeight(waterOnly, null, 10f) == 10f, fireD == null ? "aucune entrée Feu" : fireD.getId());
        LureTicker.setActive(id, List.of(active("egg_group_dragon_strong")));
        check("leurre_groupe_oeuf_poids", dragonEgg != null && Math.abs(inf.affectWeight(dragonEgg, null, 10f) - 25f) < 1e-3, dragonEgg == null ? "aucune" : dragonEgg.getId());
        LureTicker.setActive(id, List.of(active("ev_spa_weak")));
        check("leurre_ev_poids", spaYield != null && Math.abs(inf.affectWeight(spaYield, null, 10f) - 12.5f) < 1e-3, spaYield == null ? "aucune" : spaYield.getId());
        // Pokemon de datapack (espece Leurrix : Feu / Spectre, groupe Draconique, EV Atq. Spe.)
        FormData df = datapack == null ? null : LureInfluence.formOf(datapack);
        LureTicker.setActive(id, List.of(active("type_ghost_weak"), active("egg_group_dragon_weak"), active("ev_spa_weak")));
        check("leurre_pokemon_de_datapack", datapack != null && Math.abs(inf.affectWeight(datapack, null, 10f) - 10f * 1.25f * 1.25f * 1.25f) < 1e-2,
                datapack == null ? "Leurrix absent du spawn pool" : df.getSpecies().getResourceIdentifier() + " " + inf.affectWeight(datapack, null, 10f));
        // shiny : le taux (1 sur N) est divise
        LureTicker.setActive(id, List.of(active("shiny_strong")));
        var pk = PokemonProperties.Companion.parse("magikarp").create();
        ShinyChanceCalculationEvent ev = new ShinyChanceCalculationEvent(4096f, pk);
        CobblemonEvents.SHINY_CHANCE_CALCULATION.post(ev);
        check("leurre_shiny_taux", Math.abs(ev.calculate(fake) - 4096f / 1.8f) < 0.5f && Math.abs(ev.calculate(null) - 4096f) < 0.5f,
                ev.calculate(fake) + " / " + ev.calculate(null));
        // talent cache a l'apparition
        LureTicker.setActive(id, List.of(active("hidden_ability_strong")));
        PokemonEntity eevee = PokemonProperties.Companion.parse("eevee level=5").createEntity(lvl);
        String hidden = null;
        for (PotentialAbility a : eevee.getPokemon().getForm().getAbilities()) if (a.getPriority() == Priority.LOW) hidden = a.getTemplate().getName();
        boolean miss = !LureInfluence.giveHiddenAbility(id, eevee, 0.02);
        boolean hit = LureInfluence.giveHiddenAbility(id, eevee, 0.01);
        check("leurre_talent_cache", miss && hit && hidden != null && hidden.equals(eevee.getPokemon().getAbility().getName()),
                hidden + " -> " + eevee.getPokemon().getAbility().getName());
        eevee.discard();
        // Boss (API + Utils si present)
        LureTicker.setActive(id, List.of(active("boss_strong")));
        double m = ToolsApi.bossMultiplier(fake);
        String utils = "Utils absent";
        boolean utilsOk = true;
        try {
            Class<?> b = Class.forName("fr.cobblepulse.utils.boss.Bosses");
            Method pc = b.getMethod("promotionChance", ServerPlayer.class);
            double base = ((Number) pc.invoke(null, (Object) null)).doubleValue();
            double with = ((Number) pc.invoke(null, fake)).doubleValue();
            utilsOk = base > 0 && Math.abs(with - Math.min(100, base * 1.75)) < 1e-6;
            utils = "Utils : " + base + " % -> " + with + " %";
        } catch (ClassNotFoundException ignored) {
        } catch (Throwable t) {
            utilsOk = false;
            utils = t.toString();
        }
        check("leurre_boss", m == 1.75 && ToolsApi.bossMultiplier(null) == 1 && utilsOk, m + " " + utils);
        LureTicker.setActive(id, List.of());
        // /repair
        ItemStack weak = new ItemStack(LureContent.ITEMS.get("type_fire_weak"));
        weak.set(LureContent.LURE_USED, 1200);
        ItemStack strong = new ItemStack(LureContent.ITEMS.get("type_fire_strong"));
        strong.set(LureContent.LURE_USED, 1200);
        int rw = ToolsApi.repair(weak), rs = ToolsApi.repair(strong), rn = ToolsApi.repair(new ItemStack(Items.DIAMOND_SWORD));
        String viaUtils = "";
        boolean utilsRepair = true;
        try {
            Class<?> tb = Class.forName("fr.cobblepulse.utils.integration.ToolsBridge");
            ItemStack w2 = new ItemStack(LureContent.ITEMS.get("ev_hp_weak"));
            w2.set(LureContent.LURE_USED, 40);
            int r = ((Number) tb.getMethod("repair", ItemStack.class).invoke(null, w2)).intValue();
            utilsRepair = r == 1 && LureItem.used(w2) == 0;
            viaUtils = " Utils=" + r;
        } catch (ClassNotFoundException ignored) {
        } catch (Throwable t) {
            utilsRepair = false;
            viaUtils = t.toString();
        }
        check("leurre_repair", rw == 1 && LureItem.used(weak) == 0 && rs == 0 && LureItem.used(strong) == 1200 && rn == -1 && utilsRepair,
                rw + " " + rs + " " + rn + viaUtils);
    }
}
