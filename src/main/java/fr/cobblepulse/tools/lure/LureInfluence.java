package fr.cobblepulse.tools.lure;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.abilities.PotentialAbility;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.pokemon.egg.EggGroup;
import com.cobblemon.mod.common.api.spawning.detail.PokemonSpawnDetail;
import com.cobblemon.mod.common.api.spawning.detail.SpawnAction;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.influence.SpawningInfluence;
import com.cobblemon.mod.common.api.spawning.position.SpawnablePosition;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.FormData;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.pokemon.Species;
import fr.cobblepulse.tools.wand.PokemonData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Influence de spawn propre a chaque joueur (ajoutee a PlayerSpawnerFactory) : multiplie le poids des apparitions
 * dont l'espece (forme comprise) correspond a un leurre porte : type, groupe d'oeuf, EV donnes. Les especes de
 * datapacks et d'autres mods sont lues comme celles de Cobblemon (types, groupes, EV de leur fichier d'espece).
 * Talent cache : au moment de l'apparition, chance supplementaire de recevoir le talent cache de sa forme.
 */
public final class LureInfluence implements SpawningInfluence {
    private static final Map<SpawnDetail, Optional<FormData>> FORMS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Random RND = new Random();
    private final UUID player;

    public LureInfluence(UUID player) {
        this.player = player;
    }

    /** Forme visee par une entree d'apparition (null : pas un Pokemon, espece aleatoire ou inconnue). */
    public static FormData formOf(SpawnDetail detail) {
        if (!(detail instanceof PokemonSpawnDetail pd)) return null;
        return FORMS.computeIfAbsent(detail, k -> Optional.ofNullable(resolve(pd.getPokemon()))).orElse(null);
    }

    static FormData resolve(PokemonProperties props) {
        if (props == null || props.getSpecies() == null) return null;
        String raw = props.getSpecies().trim().toLowerCase(Locale.ROOT);
        if (raw.isEmpty() || raw.equals("random")) return null;
        Species s = null;
        ResourceLocation id = ResourceLocation.tryParse(raw.contains(":") ? raw : "cobblemon:" + raw);
        if (id != null) s = PokemonSpecies.getByIdentifier(id);
        if (s == null) s = PokemonData.findSpecies(raw);
        if (s == null) return null;
        String form = props.getForm();
        if (form != null && !form.isBlank()) {
            String f = form.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
            for (FormData d : s.getForms()) {
                if (d.formOnlyShowdownId().equals(f) || d.getName().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "").equals(f)) return d;
            }
        }
        try {
            return props.getAspects() == null || props.getAspects().isEmpty() ? s.getStandardForm() : s.getForm(props.getAspects());
        } catch (Throwable t) {
            return s.getStandardForm();
        }
    }

    /** Le leurre {@code d} attire-t-il cette forme ? */
    public static boolean matches(LureDefs.Def d, FormData f) {
        if (f == null) return false;
        switch (d.category()) {
            case TYPE -> {
                for (ElementalType t : f.getTypes()) {
                    if (d.target().equalsIgnoreCase(t.getName()) || d.target().equalsIgnoreCase(t.getShowdownId())) return true;
                }
                return false;
            }
            case EGG_GROUP -> {
                for (EggGroup g : f.getEggGroups()) if (g.name().equalsIgnoreCase(d.target())) return true;
                return false;
            }
            case EV -> {
                Integer v = f.getEvYield().get(PokemonData.stat(d.target()));
                return v != null && v > 0;
            }
            default -> {
                return false;
            }
        }
    }

    /** Multiplicateur d'apparition de cette entree pour les leurres actifs du joueur. */
    public static double weightMultiplier(UUID player, SpawnDetail detail) {
        var active = LureTicker.active(player);
        if (active.isEmpty()) return 1;
        FormData f = null;
        double m = 1;
        for (LureTicker.Active a : active) {
            LureDefs.Category c = a.def().category();
            if (c != LureDefs.Category.TYPE && c != LureDefs.Category.EGG_GROUP && c != LureDefs.Category.EV) continue;
            if (f == null) f = formOf(detail);
            if (f == null) return 1;
            if (matches(a.def(), f) && a.entry().multiplier != null) m *= a.entry().multiplier;
        }
        return m;
    }

    @Override
    public float affectWeight(SpawnDetail detail, SpawnablePosition position, float weight) {
        double m = weightMultiplier(player, detail);
        return m == 1 ? weight : (float) (weight * m);
    }

    @Override
    public void affectSpawn(SpawnAction<?> action, Entity entity) {
        if (entity instanceof PokemonEntity pe) giveHiddenAbility(player, pe, RND.nextDouble());
    }

    /** Talent cache selon la chance des leurres actifs ({@code roll} dans [0, 1[). Vrai si le talent a ete donne. */
    public static boolean giveHiddenAbility(UUID player, PokemonEntity pe, double roll) {
        double chance = LureTicker.hiddenAbilityChance(player);
        if (chance <= 0 || roll >= chance) return false;
        Pokemon pk = pe.getPokemon();
        if (pk == null || !pk.isWild()) return false;
        PotentialAbility hidden = null;
        for (PotentialAbility a : pk.getForm().getAbilities()) {
            if (a.getPriority() == Priority.LOW) {
                hidden = a;
                break;
            }
        }
        if (hidden == null || hidden.getTemplate() == pk.getAbility().getTemplate()) return false;
        pk.updateAbility(hidden.getTemplate().create(false, Priority.LOW));
        return true;
    }
}
