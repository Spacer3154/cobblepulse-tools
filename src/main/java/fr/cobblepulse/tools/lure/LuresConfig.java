package fr.cobblepulse.tools.lure;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import fr.cobblepulse.tools.CobblePulseTools;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * config/cobblepulse/lures.json (format de la specification) : reglages generaux + une entree par leurre.
 * Les entrees manquantes sont ajoutees avec les valeurs par defaut, les reglages existants sont conserves.
 * Rechargee par /cptools reload et envoyee aux clients (info-bulles, barre de duree).
 */
public final class LuresConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static LuresConfig current = defaults();

    public static final class Settings {
        /** L'effet ne joue que si le leurre est dans l'emplacement « Leurre » d'Accessories (sinon : n'importe ou dans l'inventaire). */
        public boolean require_accessory_slot = true;
        /** Frequence du decompte, en ticks (20 = chaque seconde). */
        public int tick_interval = 20;
        /** Duree par defaut (secondes) de chaque puissance, si l'entree du leurre n'en precise pas. */
        public Map<String, Integer> durations_seconds = new LinkedHashMap<>(Map.of("weak", 300, "strong", 600));
        /** Objet rendu quand un leurre s'epuise. */
        public Map<String, String> empty_pendants = new LinkedHashMap<>(Map.of(
                "weak", "cobblepulse_tools:empty_silver_pendant", "strong", "cobblepulse_tools:empty_gold_pendant"));
        /** Avertissement dans la barre d'action quand il reste ce nombre de secondes (0 = jamais). */
        public int warn_seconds = 30;
    }

    public static final class Entry {
        public String category;
        public String tier;
        public String target;
        public Boolean enabled = true;
        /** Facultatif : remplace la duree par defaut de la puissance. */
        public Integer duration_seconds;
        public Boolean allow_repair;
        /** Types, groupes d'oeuf, EV : multiplicateur des apparitions ; shiny : du taux de shiny ; Boss : de la chance de Boss. */
        public Double multiplier;
        /** Talent cache : chance supplementaire (0.15 = +15 %) qu'un Pokemon apparu ait son talent cache. */
        public Double bonus_chance;
    }

    public Settings settings = new Settings();
    public LinkedHashMap<String, Entry> lures = new LinkedHashMap<>();

    public static LuresConfig get() {
        return current;
    }

    public static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("cobblepulse").resolve("lures.json");
    }

    static Entry defaultEntry(LureDefs.Def d) {
        Entry e = new Entry();
        e.category = d.category().id;
        e.tier = d.tier().id;
        e.target = d.target();
        e.enabled = true;
        e.allow_repair = !d.strong();
        boolean s = d.strong();
        switch (d.category()) {
            // valeurs de Spacer (01/12)
            case TYPE, EGG_GROUP, EV -> e.multiplier = s ? 2.5 : 1.25;
            case BOSS -> e.multiplier = s ? 1.75 : 1.25;
            case SHINY -> e.multiplier = s ? 1.8 : 1.3;
            // Cobblemon ne donne jamais le talent cache a l'etat sauvage : le leurre ajoute une chance (1,3 % / 1,8 %)
            case HIDDEN_ABILITY -> e.bonus_chance = s ? 0.018 : 0.013;
        }
        return e;
    }

    public static LuresConfig defaults() {
        LuresConfig c = new LuresConfig();
        c.normalize();
        return c;
    }

    /** Complete les entrees manquantes et borne les valeurs. */
    void normalize() {
        if (settings == null) settings = new Settings();
        settings.tick_interval = Math.max(1, Math.min(200, settings.tick_interval));
        if (settings.durations_seconds == null) settings.durations_seconds = new LinkedHashMap<>();
        settings.durations_seconds.putIfAbsent("weak", 300);
        settings.durations_seconds.putIfAbsent("strong", 600);
        settings.durations_seconds.replaceAll((k, v) -> v == null || v < 1 ? (k.equals("strong") ? 600 : 300) : v);
        if (settings.empty_pendants == null) settings.empty_pendants = new LinkedHashMap<>();
        settings.empty_pendants.putIfAbsent("weak", "cobblepulse_tools:empty_silver_pendant");
        settings.empty_pendants.putIfAbsent("strong", "cobblepulse_tools:empty_gold_pendant");
        settings.warn_seconds = Math.max(0, settings.warn_seconds);
        if (lures == null) lures = new LinkedHashMap<>();
        LinkedHashMap<String, Entry> ordered = new LinkedHashMap<>();
        for (LureDefs.Def d : LureDefs.ALL) {
            Entry e = lures.get(d.key());
            Entry def = defaultEntry(d);
            if (e == null) e = def;
            e.category = d.category().id;
            e.tier = d.tier().id;
            e.target = d.target();
            if (e.enabled == null) e.enabled = true;
            if (e.allow_repair == null) e.allow_repair = def.allow_repair;
            if (e.duration_seconds != null && e.duration_seconds < 1) e.duration_seconds = null;
            if (def.multiplier != null) e.multiplier = e.multiplier == null || !(e.multiplier > 0) ? def.multiplier : Math.min(1000, e.multiplier);
            else e.multiplier = null;
            if (def.bonus_chance != null) e.bonus_chance = e.bonus_chance == null ? def.bonus_chance : Math.max(0, Math.min(1, e.bonus_chance));
            else e.bonus_chance = null;
            ordered.put(d.key(), e);
        }
        // entrees inconnues conservees a la fin (ignorees)
        for (var en : lures.entrySet()) ordered.putIfAbsent(en.getKey(), en.getValue());
        lures = ordered;
    }

    public Entry entry(LureDefs.Def d) {
        Entry e = lures.get(d.key());
        return e != null ? e : defaultEntry(d);
    }

    public int durationSeconds(LureDefs.Def d) {
        Entry e = entry(d);
        if (e.duration_seconds != null && e.duration_seconds > 0) return e.duration_seconds;
        Integer v = settings.durations_seconds.get(d.tier().id);
        return v == null ? (d.strong() ? 600 : 300) : v;
    }

    public int durationTicks(LureDefs.Def d) {
        return durationSeconds(d) * 20;
    }

    public static void load() {
        Path p = path();
        LuresConfig c = null;
        try {
            if (Files.exists(p)) {
                try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
                    c = GSON.fromJson(r, LuresConfig.class);
                }
            }
        } catch (Exception e) {
            CobblePulseTools.LOG.error("[CobblePulse-Tools] lures.json illisible, valeurs par défaut utilisées : {}", e.toString());
        }
        if (c == null) c = new LuresConfig();
        c.normalize();
        current = c;
        try {
            Files.createDirectories(p.getParent());
            try (Writer w = Files.newBufferedWriter(p, StandardCharsets.UTF_8)) {
                GSON.toJson(c, w);
            }
        } catch (Exception e) {
            CobblePulseTools.LOG.warn("[CobblePulse-Tools] Impossible d'écrire {} : {}", p, e.toString());
        }
    }

    public static JsonElement toJson() {
        return GSON.toJsonTree(current);
    }

    /** Copie recue du serveur (client). */
    public static void applyFromServer(JsonElement json) {
        try {
            LuresConfig c = GSON.fromJson(json, LuresConfig.class);
            if (c != null) {
                c.normalize();
                current = c;
            }
        } catch (Exception e) {
            CobblePulseTools.LOG.warn("[CobblePulse-Tools] Réglages des leurres reçus illisibles : {}", e.toString());
        }
    }

    /** Pour les tests : remplace la configuration en memoire. */
    public static void set(LuresConfig c) {
        c.normalize();
        current = c;
    }
}
