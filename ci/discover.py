#!/usr/bin/env python3
"""CI : choix des versions Modrinth des mods du serveur de test (Fabric 1.21.1), dependances requises comprises
(recursivement), et telechargement des jars necessaires a la compilation (ci-libs/).

Sortie : <OUT>/modrinth.json = {"picks": [{slug, version, url, filename}], "versions": {...}}"""
import json, os, sys, urllib.request

OUT = sys.argv[1] if len(sys.argv) > 1 else "out/discover"
os.makedirs(OUT, exist_ok=True)
UA = {"User-Agent": "cobblepulse-tools-ci/1.0 (github actions)"}
GV, LOADER = "1.21.1", "fabric"


def get(url):
    req = urllib.request.Request(url, headers=UA)
    with urllib.request.urlopen(req, timeout=300) as r:
        return r.read()


def versions(slug):
    return json.loads(get(f"https://api.modrinth.com/v2/project/{slug}/version?loaders=%5B%22{LOADER}%22%5D&game_versions=%5B%22{GV}%22%5D"))


# slug -> sous-chaine obligatoire dans la version (None = la plus recente)
WANTED = {"cobblemon": "1.8.4", "fabric-api": None, "fabric-language-kotlin": None, "luckperms": None,
          "cobblemon-mega-showdown": "1.8.4", "accessories": None}
picks, seen, log, allv = {}, set(), [], {}


def pick(slug_or_id, constraint=None):
    if slug_or_id in seen:
        return
    seen.add(slug_or_id)
    try:
        vs = versions(slug_or_id)
    except Exception as e:
        log.append(f"{slug_or_id}: ERR {e}")
        return
    if not vs:
        log.append(f"{slug_or_id}: aucune version {LOADER} {GV}")
        return
    v = next((x for x in vs if constraint is None or constraint in x["version_number"]), vs[0])
    try:
        slug = json.loads(get(f"https://api.modrinth.com/v2/project/{v['project_id']}"))["slug"]
    except Exception:
        slug = slug_or_id
    seen.add(slug)
    f = [f for f in v["files"] if f.get("primary")] or v["files"]
    picks[slug] = {"slug": slug, "version": v["version_number"], "url": f[0]["url"], "filename": f[0]["filename"]}
    allv[slug] = [x["version_number"] for x in vs[:8]]
    log.append(f"{slug}: {v['version_number']} (deps requises : {[d.get('project_id') for d in v.get('dependencies', []) if d.get('dependency_type') == 'required']})")
    for d in v.get("dependencies", []):
        if d.get("dependency_type") == "required" and d.get("project_id"):
            pick(d["project_id"])


for slug, c in WANTED.items():
    pick(slug, c)
json.dump({"picks": list(picks.values()), "versions": allv}, open(os.path.join(OUT, "modrinth.json"), "w"), indent=1)

# jars de compilation (API Accessories)
os.makedirs("ci-libs", exist_ok=True)
for slug, name in (("accessories", "accessories.jar"),):
    p = picks.get(slug)
    if p:
        open(os.path.join("ci-libs", name), "wb").write(get(p["url"]))
        log.append(f"ci-libs/{name} <- {p['filename']}")
print("\n".join(log))
