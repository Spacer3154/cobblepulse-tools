"""Datapack de test : espece « Leurrix » (copie de Magicarpe) avec types Feu / Spectre, groupe d'oeuf Draconique,
EV en Attaque Spe., et une entree d'apparition : verifie que les leurres lisent bien les Pokemon de datapacks."""
import glob, io, json, os, re, zipfile


def make(srv):
    dst = os.path.join(srv, "world", "datapacks", "cpt-leurrix.zip")
    if os.path.exists(dst):
        return "deja present"
    jars = [j for j in glob.glob(os.path.join(srv, "mods", "*.jar")) if re.match(r"cobblemon-fabric", os.path.basename(j), re.I)]
    if not jars:
        return "jar Cobblemon introuvable"
    with zipfile.ZipFile(jars[0]) as z:
        names = [n for n in z.namelist() if re.search(r"^data/cobblemon/species/.*/magikarp\.json$", n)]
        if not names:
            return "magikarp.json introuvable"
        sp = json.loads(z.read(names[0]).decode("utf-8"))
    sp["name"] = "Leurrix"
    sp["nationalPokedexNumber"] = 9902
    sp["implemented"] = True
    sp["primaryType"] = "fire"
    sp["secondaryType"] = "ghost"
    sp["eggGroups"] = ["dragon"]
    ev = sp.get("evYield", {})
    for k in list(ev):
        ev[k] = 0
    key = next((k for k in ev if "special" in k.lower() and "attack" in k.lower()), "special_attack")
    ev[key] = 2
    sp["evYield"] = ev
    for k in ("evolutions", "preEvolution", "forms"):
        sp.pop(k, None)
    spawn = {"enabled": True, "neededInstalledMods": [], "neededUninstalledMods": [], "spawns": [
        {"id": "leurrix-1", "pokemon": "leurrix", "presets": ["natural"], "type": "pokemon", "context": "grounded",
         "bucket": "common", "level": "5-30", "weight": 9.0}]}
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    buf = io.BytesIO()
    with zipfile.ZipFile(buf, "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("pack.mcmeta", json.dumps({"pack": {"pack_format": 48, "description": "CobblePulse Tools CI Leurrix"}}))
        z.writestr("data/cobblemon/species/custom/leurrix.json", json.dumps(sp, indent=2))
        z.writestr("data/cobblemon/spawn_pool_world/leurrix.json", json.dumps(spawn, indent=2))
    open(dst, "wb").write(buf.getvalue())
    return "cree (%s, EV %s)" % (names[0], key)
