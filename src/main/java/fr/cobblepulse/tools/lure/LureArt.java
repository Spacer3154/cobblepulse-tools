package fr.cobblepulse.tools.lure;

import java.util.Map;

/** Couleurs de chaque cible (effet de statut ; les sprites utilisent la meme palette, cf. ci/lure_art.py). */
public final class LureArt {
    public static final Map<String, Integer> COLORS = Map.ofEntries(
            // types
            Map.entry("type_normal", 0xA8A77A), Map.entry("type_fire", 0xEE8130), Map.entry("type_water", 0x6390F0),
            Map.entry("type_electric", 0xF7D02C), Map.entry("type_grass", 0x7AC74C), Map.entry("type_ice", 0x96D9D6),
            Map.entry("type_fighting", 0xC22E28), Map.entry("type_poison", 0xA33EA1), Map.entry("type_ground", 0xE2BF65),
            Map.entry("type_flying", 0xA98FF3), Map.entry("type_psychic", 0xF95587), Map.entry("type_bug", 0xA6B91A),
            Map.entry("type_rock", 0xB6A136), Map.entry("type_ghost", 0x735797), Map.entry("type_dragon", 0x6F35FC),
            Map.entry("type_dark", 0x705746), Map.entry("type_steel", 0xB7B7CE), Map.entry("type_fairy", 0xD685AD),
            // groupes d'oeuf
            Map.entry("egg_group_monster", 0x2E7D32), Map.entry("egg_group_water_1", 0x4FA3E0), Map.entry("egg_group_water_2", 0x2B6CB0),
            Map.entry("egg_group_water_3", 0x1E4E8C), Map.entry("egg_group_bug", 0x9CCC3C), Map.entry("egg_group_flying", 0x8EC9F5),
            Map.entry("egg_group_field", 0xA0703C), Map.entry("egg_group_fairy", 0xF6A6C8), Map.entry("egg_group_grass", 0x2BB673),
            Map.entry("egg_group_human_like", 0xE8A46B), Map.entry("egg_group_mineral", 0x9E9E9E), Map.entry("egg_group_amorphous", 0x5B2C83),
            Map.entry("egg_group_ditto", 0xB794E8), Map.entry("egg_group_dragon", 0x3A2C7A),
            // EV
            Map.entry("ev_hp", 0xFF5959), Map.entry("ev_atk", 0xF5AC78), Map.entry("ev_def", 0xFAE078),
            Map.entry("ev_spa", 0x9DB7F5), Map.entry("ev_spd", 0xA7DB8D), Map.entry("ev_spe", 0xFA92B2),
            // speciaux
            Map.entry("hidden_ability", 0x8E44AD), Map.entry("shiny", 0xFFD54F), Map.entry("boss", 0xB71C1C));

    private LureArt() {}

    public static int effectColor(LureDefs.Def d) {
        String k = switch (d.category()) {
            case HIDDEN_ABILITY, SHINY, BOSS -> d.category().id;
            default -> d.category().id + "_" + d.target();
        };
        return COLORS.getOrDefault(k, 0xFFFFFF);
    }
}
