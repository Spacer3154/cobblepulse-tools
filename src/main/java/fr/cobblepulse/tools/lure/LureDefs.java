package fr.cobblepulse.tools.lure;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Catalogue des leurres (inspires de Pixelmon) : 18 types, 14 groupes d'oeuf (hors Inconnu), 6 statistiques d'EV,
 * talent cache, shiny et Boss, chacun en version faible (argent) et forte (or). La liste est fixe (les objets sont
 * enregistres au demarrage) ; leur reglage (actif, duree, puissance, /repair) est dans lures.json.
 */
public final class LureDefs {
    public enum Category {
        TYPE("type"), EGG_GROUP("egg_group"), EV("ev"), HIDDEN_ABILITY("hidden_ability"), SHINY("shiny"), BOSS("boss");

        public final String id;

        Category(String id) {
            this.id = id;
        }

        public static Category of(String id) {
            for (Category c : values()) if (c.id.equals(id)) return c;
            return null;
        }
    }

    public enum Tier {
        WEAK("weak"), STRONG("strong");

        public final String id;

        Tier(String id) {
            this.id = id;
        }
    }

    /** Un leurre : cle de config (ex. type_fire_weak), categorie, puissance, cible (fire, monster, spa...). */
    public record Def(String key, Category category, Tier tier, String target) {
        /** Identifiant de l'objet : lure_type_fire_weak. */
        public String itemPath() {
            return "lure_" + key;
        }

        /** Effet de statut affiche (commun aux deux puissances) : lure_type_fire, lure_shiny... */
        public String effectPath() {
            return switch (category) {
                case HIDDEN_ABILITY, SHINY, BOSS -> "lure_" + category.id;
                default -> "lure_" + category.id + "_" + target;
            };
        }

        public boolean strong() {
            return tier == Tier.STRONG;
        }
    }

    public static final List<String> TYPES = List.of("normal", "fire", "water", "electric", "grass", "ice", "fighting", "poison",
            "ground", "flying", "psychic", "bug", "rock", "ghost", "dragon", "dark", "steel", "fairy");
    /** Groupes d'oeuf de Cobblemon (EggGroup), en minuscules, sans UNDISCOVERED. */
    public static final List<String> EGG_GROUPS = List.of("monster", "water_1", "water_2", "water_3", "bug", "flying", "field",
            "fairy", "grass", "human_like", "mineral", "amorphous", "ditto", "dragon");
    public static final List<String> EV_STATS = List.of("hp", "atk", "def", "spa", "spd", "spe");

    public static final List<Def> ALL;
    public static final Map<String, Def> BY_KEY;

    static {
        List<Def> l = new ArrayList<>();
        for (Tier t : Tier.values()) {
            for (String ty : TYPES) l.add(new Def("type_" + ty + "_" + t.id, Category.TYPE, t, ty));
            for (String g : EGG_GROUPS) l.add(new Def("egg_group_" + g + "_" + t.id, Category.EGG_GROUP, t, g));
            for (String s : EV_STATS) l.add(new Def("ev_" + s + "_" + t.id, Category.EV, t, s));
            l.add(new Def("hidden_ability_" + t.id, Category.HIDDEN_ABILITY, t, "hidden_ability"));
            l.add(new Def("shiny_" + t.id, Category.SHINY, t, "shiny"));
            l.add(new Def("boss_" + t.id, Category.BOSS, t, "boss"));
        }
        ALL = Collections.unmodifiableList(l);
        Map<String, Def> m = new LinkedHashMap<>();
        for (Def d : l) m.put(d.key(), d);
        BY_KEY = Collections.unmodifiableMap(m);
    }

    private LureDefs() {}

    /** Effets distincts (un par categorie + cible). */
    public static List<Def> effectRepresentatives() {
        Map<String, Def> m = new LinkedHashMap<>();
        for (Def d : ALL) m.putIfAbsent(d.effectPath(), d);
        return new ArrayList<>(m.values());
    }

    public static Def byItemPath(String path) {
        return path != null && path.startsWith("lure_") ? BY_KEY.get(path.substring(5).toLowerCase(Locale.ROOT)) : null;
    }
}
