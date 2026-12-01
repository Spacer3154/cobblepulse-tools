#!/usr/bin/env python3
"""Genere les donnees des leurres : modeles d'objets, emplacement Accessories, tag, recettes, traductions.
Usage : python3 ci/lure_data.py (depuis la racine du depot). Les recettes sont modifiables ensuite a la main."""
import json, os

R = "src/main/resources"
A = R + "/assets/cobblepulse_tools"
D = R + "/data/cobblepulse_tools"
NS = "cobblepulse_tools"

TYPES = ["normal", "fire", "water", "electric", "grass", "ice", "fighting", "poison", "ground", "flying", "psychic", "bug", "rock",
         "ghost", "dragon", "dark", "steel", "fairy"]
EGGS = ["monster", "water_1", "water_2", "water_3", "bug", "flying", "field", "fairy", "grass", "human_like", "mineral",
        "amorphous", "ditto", "dragon"]
EVS = ["hp", "atk", "def", "spa", "spd", "spe"]

TYPE_FR = dict(normal="Normal", fire="Feu", water="Eau", electric="Électrik", grass="Plante", ice="Glace", fighting="Combat",
               poison="Poison", ground="Sol", flying="Vol", psychic="Psy", bug="Insecte", rock="Roche", ghost="Spectre",
               dragon="Dragon", dark="Ténèbres", steel="Acier", fairy="Fée")
TYPE_EN = {t: t.capitalize() for t in TYPES}
EGG_FR = dict(monster="Monstre", water_1="Aquatique 1", water_2="Aquatique 2", water_3="Aquatique 3", bug="Insectoïde",
              flying="Aérien", field="Terrestre", fairy="Féerique", grass="Végétal", human_like="Humanoïde", mineral="Minéral",
              amorphous="Amorphe", ditto="Métamorph", dragon="Draconique")
EGG_EN = dict(monster="Monster", water_1="Water 1", water_2="Water 2", water_3="Water 3", bug="Bug", flying="Flying",
              field="Field", fairy="Fairy", grass="Grass", human_like="Human-Like", mineral="Mineral", amorphous="Amorphous",
              ditto="Ditto", dragon="Dragon")
EV_FR = dict(hp="PV", atk="Attaque", def_="Défense", spa="Attaque Spé.", spd="Défense Spé.", spe="Vitesse")
EV_FR["def"] = EV_FR.pop("def_")
EV_EN = dict(hp="HP", atk="Attack", spa="Sp. Atk", spd="Sp. Def", spe="Speed")
EV_EN["def"] = "Defense"

# Pixelmon : baie de resistance du type
RESIST = dict(normal="chilan", fire="occa", water="passho", electric="wacan", grass="rindo", ice="yache", fighting="chople",
              poison="kebia", ground="shuca", flying="coba", psychic="payapa", bug="tanga", rock="charti", ghost="kasib",
              dragon="haban", dark="colbur", steel="babiri", fairy="roseli")
EV_BERRY = dict(hp="pomeg", atk="kelpsy", def_="qualot", spa="hondew", spd="grepa", spe="tamato")
EV_BERRY["def"] = EV_BERRY.pop("def_")
POWER = dict(hp="power_weight", atk="power_bracer", spa="power_lens", spd="power_band", spe="power_anklet")
POWER["def"] = "power_belt"
EGG_ITEM = dict(monster="minecraft:bone", water_1="minecraft:prismarine_shard", water_2="minecraft:cod",
                water_3="minecraft:nautilus_shell", bug="minecraft:spider_eye", flying="minecraft:feather", field="minecraft:leather",
                fairy="minecraft:pink_petals", grass="#minecraft:saplings", human_like="minecraft:emerald",
                mineral="minecraft:amethyst_shard", amorphous="minecraft:slime_ball", ditto="cobblemon:metal_powder",
                dragon="cobblemon:dragon_scale")


def w(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8") as fh:
        fh.write(json.dumps(o, indent=2, ensure_ascii=False) + "\n")


def ing(x):
    return {"tag": x[1:]} if x.startswith("#") else {"item": x}


def berry(b):
    return f"cobblemon:{b}_berry"


def lures():
    out = []
    for tier in ("weak", "strong"):
        for t in TYPES:
            out.append(("type", t, tier))
        for g in EGGS:
            out.append(("egg_group", g, tier))
        for s in EVS:
            out.append(("ev", s, tier))
        for c in ("hidden_ability", "shiny", "boss"):
            out.append((c, c, tier))
    return out


def key(cat, target, tier):
    return f"{cat}_{target}_{tier}" if cat in ("type", "egg_group", "ev") else f"{cat}_{tier}"


def recipe(cat, target, tier):
    weak = tier == "weak"
    base = [f"{NS}:empty_silver_pendant" if weak else f"{NS}:empty_gold_pendant", "#c:ingots/iron" if weak else "#c:ingots/gold",
            berry("oran") if weak else berry("sitrus")]
    extra, cond = [], None
    if cat == "type":
        extra = [f"mega_showdown:{target}_tera_shard", berry(RESIST[target])] + ([] if weak else [berry("lum")])
        cond = "mega_showdown"
    elif cat == "egg_group":
        extra = ["minecraft:egg", EGG_ITEM[target]] + ([] if weak else [EGG_ITEM[target]])
    elif cat == "ev":
        extra = [berry(EV_BERRY[target]), berry(EV_BERRY[target])] + ([] if weak else [f"cobblemon:{POWER[target]}"])
    elif cat == "hidden_ability":
        extra = [berry("salac"), berry("petaya"), berry("apicot"), "cobblemon:poke_ball" if weak else "cobblemon:ultra_ball"]
    elif cat == "shiny":
        extra = [berry("starf"), berry("lansat")] + (["cobblemon:great_ball"] if weak else [berry("enigma"), "cobblemon:ultra_ball"])
    elif cat == "boss":
        extra = [berry("liechi"), berry("ganlon"), "cobblemon:dusk_ball"] + ([] if weak else [berry("micle")])
    r = {"type": "minecraft:crafting_shapeless", "category": "misc",
         "ingredients": [ing(x) for x in base + extra],
         "result": {"id": f"{NS}:lure_{key(cat, target, tier)}", "count": 1}}
    if cond:
        r = {"fabric:load_conditions": [{"condition": "fabric:all_mods_loaded", "values": [cond]}], **r}
    assert len(r["ingredients"]) <= 9, key(cat, target, tier)
    return r


def main():
    fr, en = {}, {}
    all_items = []
    for cat, target, tier in lures():
        k = key(cat, target, tier)
        item = f"lure_{k}"
        all_items.append(f"{NS}:{item}")
        w(f"{A}/models/item/{item}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{item}"}})
        w(f"{D}/recipe/lures/{k}.json", recipe(cat, target, tier))
        tf, te = ("faible", "Weak") if tier == "weak" else ("fort", "Strong")
        if cat == "type":
            nf, ne = f"Leurre {TYPE_FR[target]} ({tf})", f"{TYPE_EN[target]} Lure ({te})"
        elif cat == "egg_group":
            nf, ne = f"Leurre {EGG_FR[target]} ({tf})", f"{EGG_EN[target]} Egg Group Lure ({te})"
        elif cat == "ev":
            nf, ne = f"Leurre EV {EV_FR[target]} ({tf})", f"{EV_EN[target]} EV Lure ({te})"
        elif cat == "hidden_ability":
            nf, ne = f"Leurre Talent caché ({tf})", f"Hidden Ability Lure ({te})"
        elif cat == "shiny":
            nf, ne = f"Leurre Shiny ({tf})", f"Shiny Lure ({te})"
        else:
            nf, ne = f"Leurre Boss ({tf})", f"Boss Lure ({te})"
        fr[f"item.{NS}.{item}"], en[f"item.{NS}.{item}"] = nf, ne
    for p in ("empty_silver_pendant", "empty_gold_pendant"):
        w(f"{A}/models/item/{p}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{p}"}})
    # pendentifs vides : 2 ficelles + 4 lingots
    for p, metal in (("empty_silver_pendant", "c:ingots/iron"), ("empty_gold_pendant", "c:ingots/gold")):
        w(f"{D}/recipe/lures/{p}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["S S", "III", " I "],
                                        "key": {"S": {"item": "minecraft:string"}, "I": {"tag": metal}},
                                        "result": {"id": f"{NS}:{p}", "count": 1}})
    fr[f"item.{NS}.empty_silver_pendant"], en[f"item.{NS}.empty_silver_pendant"] = "Pendentif en argent vide", "Empty Silver Pendant"
    fr[f"item.{NS}.empty_gold_pendant"], en[f"item.{NS}.empty_gold_pendant"] = "Pendentif en or vide", "Empty Gold Pendant"
    # Accessories : emplacement dedie, lie aux joueurs, tag des objets acceptes
    w(f"{D}/accessories/slot/cobblepulse_lure.json", {"replace": False, "amount": 1, "operation": "set", "order": 1050,
                                                      "icon": f"{NS}:gui/slot/lure", "validators": ["accessories:tag"]})
    w(f"{D}/accessories/entity/cobblepulse_lure.json", {"replace": False, "entities": ["minecraft:player"], "slots": ["cobblepulse_lure"]})
    w(f"{R}/data/accessories/tags/item/cobblepulse_lure.json", {"replace": False, "values": all_items})
    w(f"{R}/data/{NS}/tags/item/lures.json", {"replace": False, "values": all_items})
    # effets
    for t in TYPES:
        fr[f"effect.{NS}.lure_type_{t}"], en[f"effect.{NS}.lure_type_{t}"] = f"Leurre : Pokémon {TYPE_FR[t]}", f"Lure: {TYPE_EN[t]} Pokémon"
        fr[f"lure.{NS}.type.{t}"], en[f"lure.{NS}.type.{t}"] = TYPE_FR[t], TYPE_EN[t]
    for g in EGGS:
        fr[f"effect.{NS}.lure_egg_group_{g}"], en[f"effect.{NS}.lure_egg_group_{g}"] = f"Leurre : groupe {EGG_FR[g]}", f"Lure: {EGG_EN[g]} egg group"
        fr[f"lure.{NS}.egg_group.{g}"], en[f"lure.{NS}.egg_group.{g}"] = EGG_FR[g], EGG_EN[g]
    for s in EVS:
        fr[f"effect.{NS}.lure_ev_{s}"], en[f"effect.{NS}.lure_ev_{s}"] = f"Leurre : EV {EV_FR[s]}", f"Lure: {EV_EN[s]} EVs"
        fr[f"lure.{NS}.ev.{s}"], en[f"lure.{NS}.ev.{s}"] = EV_FR[s], EV_EN[s]
    for c, f_, e_ in (("hidden_ability", "Talent caché", "Hidden Ability"), ("shiny", "Shiny", "Shiny"), ("boss", "Boss", "Boss")):
        fr[f"effect.{NS}.lure_{c}"], en[f"effect.{NS}.lure_{c}"] = f"Leurre : {f_}", f"Lure: {e_}"
        fr[f"lure.{NS}.{c}.{c}"], en[f"lure.{NS}.{c}.{c}"] = f_, e_
    fr.update({
        f"lure.{NS}.effect.type": "%1$s apparitions des Pokémon de type %2$s",
        f"lure.{NS}.effect.egg_group": "%1$s apparitions du groupe d'œuf %2$s",
        f"lure.{NS}.effect.ev": "%1$s apparitions des Pokémon qui donnent des EV en %2$s",
        f"lure.{NS}.effect.hidden_ability": "%1$s de chances de talent caché à l'apparition",
        f"lure.{NS}.effect.shiny": "Chances de Shiny %1$s",
        f"lure.{NS}.effect.boss": "Chances de Boss %1$s",
        f"lure.{NS}.duration": "Durée : %s (s'use seulement en étant porté)",
        f"lure.{NS}.time_left": "Temps restant : %s sur %s",
        f"lure.{NS}.wear_slot": "À porter dans l'emplacement Leurre (Accessories)",
        f"lure.{NS}.wear_any": "Agit dans l'inventaire",
        f"lure.{NS}.repair_yes": "Réparable avec /repair",
        f"lure.{NS}.repair_no": "Non réparable",
        f"lure.{NS}.disabled": "Désactivé sur ce serveur",
        f"lure.{NS}.expired": "%s est épuisé : un %s rejoint ton inventaire.",
        f"lure.{NS}.warn": "%s : plus que %s",
        f"accessories.slot.cobblepulse_lure": "Leurre",
        f"itemGroup.{NS}.lures": "CobblePulse : Leurres",
    })
    en.update({
        f"lure.{NS}.effect.type": "%1$s spawns of %2$s-type Pokémon",
        f"lure.{NS}.effect.egg_group": "%1$s spawns of the %2$s egg group",
        f"lure.{NS}.effect.ev": "%1$s spawns of Pokémon giving %2$s EVs",
        f"lure.{NS}.effect.hidden_ability": "%1$s Hidden Ability chance on spawn",
        f"lure.{NS}.effect.shiny": "Shiny chance %1$s",
        f"lure.{NS}.effect.boss": "Boss chance %1$s",
        f"lure.{NS}.duration": "Duration: %s (only wears out while worn)",
        f"lure.{NS}.time_left": "Time left: %s of %s",
        f"lure.{NS}.wear_slot": "Wear it in the Lure slot (Accessories)",
        f"lure.{NS}.wear_any": "Works from the inventory",
        f"lure.{NS}.repair_yes": "Repairable with /repair",
        f"lure.{NS}.repair_no": "Not repairable",
        f"lure.{NS}.disabled": "Disabled on this server",
        f"lure.{NS}.expired": "%s ran out: an %s was added to your inventory.",
        f"lure.{NS}.warn": "%s: only %s left",
        f"accessories.slot.cobblepulse_lure": "Lure",
        f"itemGroup.{NS}.lures": "CobblePulse: Lures",
    })
    for lang, vals in (("fr_fr", fr), ("en_us", en)):
        p = f"{A}/lang/{lang}.json"
        cur = json.load(open(p, encoding="utf-8"))
        cur.update(vals)
        w(p, cur)
    print(f"{len(all_items)} leurres, {len(all_items) + 2} recettes, {len(fr)} traductions")


if __name__ == "__main__":
    main()
