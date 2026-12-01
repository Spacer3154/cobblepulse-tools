#!/usr/bin/env python3
"""Genere les sprites des leurres (32x32), des pendentifs vides, des effets (18x18) et l'icone de l'emplacement.
Usage : python3 ci/lure_art.py <dossier assets/cobblepulse_tools/textures>

Direction artistique (specification CobblePulse) :
- faible : cadre argent sombre, chaine grise, petite gemme / icone discrete ;
- fort : cadre or lumineux, chaine doree, face coloree et icone detaillee ;
- types : medaillon octogonal ; groupes d'oeuf : ovale a encoches (oeuf) ; talent cache : losange ;
  EV : rond ; shiny : octogone etoile ; Boss : octogone couronne ; pendentifs vides : centre evide."""
import math, os, sys
from PIL import Image

OUT = sys.argv[1] if len(sys.argv) > 1 else "src/main/resources/assets/cobblepulse_tools/textures"

# --------------------------------------------------------------------------- palettes
SILVER = dict(dark=(46, 49, 56), mid=(92, 97, 107), light=(150, 156, 166), shine=(205, 210, 218), face=(34, 36, 42))
GOLD = dict(dark=(110, 70, 12), mid=(206, 152, 30), light=(246, 205, 92), shine=(255, 242, 180), face=(60, 40, 10))
CHAIN = {"weak": [(70, 74, 82), (128, 133, 142), (188, 192, 200)], "strong": [(122, 82, 14), (214, 164, 40), (255, 226, 120)]}

COLORS = {
    "type_normal": "A8A77A", "type_fire": "EE8130", "type_water": "6390F0", "type_electric": "F7D02C", "type_grass": "7AC74C",
    "type_ice": "96D9D6", "type_fighting": "C22E28", "type_poison": "A33EA1", "type_ground": "E2BF65", "type_flying": "A98FF3",
    "type_psychic": "F95587", "type_bug": "A6B91A", "type_rock": "B6A136", "type_ghost": "735797", "type_dragon": "6F35FC",
    "type_dark": "705746", "type_steel": "B7B7CE", "type_fairy": "D685AD",
    "egg_group_monster": "2E7D32", "egg_group_water_1": "4FA3E0", "egg_group_water_2": "2B6CB0", "egg_group_water_3": "1E4E8C",
    "egg_group_bug": "9CCC3C", "egg_group_flying": "8EC9F5", "egg_group_field": "A0703C", "egg_group_fairy": "F6A6C8",
    "egg_group_grass": "2BB673", "egg_group_human_like": "E8A46B", "egg_group_mineral": "9E9E9E", "egg_group_amorphous": "5B2C83",
    "egg_group_ditto": "B794E8", "egg_group_dragon": "3A2C7A",
    "ev_hp": "FF5959", "ev_atk": "F5AC78", "ev_def": "FAE078", "ev_spa": "9DB7F5", "ev_spd": "A7DB8D", "ev_spe": "FA92B2",
    "hidden_ability": "8E44AD", "shiny": "FFD54F", "boss": "B71C1C",
}


def hexc(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def mix(a, b, t):
    return tuple(round(a[i] * (1 - t) + b[i] * t) for i in range(3))


# --------------------------------------------------------------------------- glyphes 10x10 ('#' clair, '+' teinte)
G = {}


def glyph(name, rows):
    G[name] = [r.ljust(10)[:10] for r in rows] + [" " * 10] * (10 - len(rows))


glyph("normal", ["    ##    ", "    ##    ", "   ####   ", "##########", " ######## ", "  ######  ", "  ##  ##  ", " ##    ## ", " #      # ", "          "])
glyph("fire", ["    #     ", "   ##     ", "   ##  #  ", "  ### ##  ", "  ######  ", " ###++### ", " ##++++## ", " ##++++## ", "  #++++#  ", "   ####   "])
glyph("water", ["    #     ", "    ##    ", "   ###    ", "   ####   ", "  ######  ", "  #+####  ", " ##+##### ", " ##+##### ", "  ######  ", "   ####   "])
glyph("electric", ["     ###  ", "    ###   ", "   ###    ", "  ###     ", " ######## ", "    ###   ", "   ###    ", "  ###     ", "  ##      ", "  #       "])
glyph("grass", ["        ##", "      ####", "    ######", "   ####+##", "  ####+###", "  ###+####", "  ##+#### ", "  #+####  ", " #+ ##    ", "#+        "])
glyph("ice", ["    ##    ", " #  ##  # ", "  # ## #  ", "   ####   ", "##########", "##########", "   ####   ", "  # ## #  ", " #  ##  # ", "    ##    "])
glyph("fighting", ["          ", " ######## ", "##+#+#+## ", "##+#+#+## ", "######### ", "##+###### ", " #+###### ", " ######## ", "  ######  ", "   ####   "])
glyph("poison", ["   ####   ", "  ######  ", " ######## ", " #++##++# ", " #++##++# ", " ######## ", "  ##++##  ", "   ####   ", "  # ## #  ", "  # ## #  "])
glyph("ground", ["          ", "    ##    ", "   ####   ", "  ##+###  ", "  ##+####  ", " ###+#### ", " ##+++### ", "#####+####", "##########", "          "])
glyph("flying", ["#         ", "##        ", "####      ", "######    ", " #######  ", " ##+######", "  ##+#####", "   ##+### ", "    ####  ", "      #   "])
glyph("psychic", ["          ", "   ####   ", " ##++++## ", "##+####+##", "#+##++##+#", "#+##++##+#", "##+####+##", " ##++++## ", "   ####   ", "          "])
glyph("bug", ["  #    #  ", "   #  #   ", "   ####   ", "  ##++##  ", "# ###### #", " ##+##+## ", "# ###### #", " ##+##+## ", "  ######  ", "   ####   "])
glyph("rock", ["          ", "   ####   ", "  ##++##  ", " ##+#####  ", " #+###### ", "##+#######", "#########+", " ######++ ", "  ####++  ", "          "])
glyph("ghost", ["   ####   ", "  ######  ", " ######## ", " #++##++# ", " #++##++# ", " ######## ", " ######## ", " ######## ", " ## ## ## ", " #  #  #  "])
glyph("dragon", ["#        #", "##      ##", " ##    ## ", " ######## ", "##+####+##", "##########", " ######## ", "  ##++##  ", "   ####   ", "    ##    "])
glyph("dark", ["   #####  ", "  ###     ", " ###      ", " ##       ", "###       ", "###       ", " ##       ", " ###      ", "  ###     ", "   #####  "])
glyph("steel", ["   #  #   ", "  ######  ", "### ++ ###", " #+####+# ", "##+#  #+##", "##+#  #+##", " #+####+# ", "### ++ ###", "  ######  ", "   #  #   "])
glyph("fairy", ["          ", " ##    ## ", "####  ####", "##+####+##", " ##+##+## ", "  ##++##  ", " ##+##+## ", "##+#  #+##", " ##    ## ", "          "])
# groupes d'oeuf (symbole pose sur l'oeuf)
glyph("eg_monster", ["#  #  #   ", "#  #  #   ", "## ## ##  ", " ## ## ## ", "  #  #  # ", "  #  #  # ", "          ", "          ", "          ", "          "])
glyph("eg_water_1", ["          ", "  ##    ##", " #  #  #  ", "#    ##   ", "          ", "  ##    ##", " #  #  #  ", "#    ##   ", "          ", "          "])
glyph("eg_water_2", ["          ", "    ###   ", "  ######  ", "#########+", "  #######+", "#########+", "  ######  ", "    ###   ", "          ", "          "])
glyph("eg_water_3", ["   ####   ", "  # ## #  ", " # # # ## ", " #+# #+# #", "#+#+#+#+# ", "#+#+#+#+# ", " ######## ", "   ####   ", "          ", "          "])
glyph("eg_bug", [" #     #  ", "  #   #   ", "   ###    ", "  #####   ", " ##+#+##  ", "  #####   ", " ##+#+##  ", "  #####   ", "          ", "          "])
glyph("eg_flying", ["      ##  ", "     ###  ", "    ####  ", "   ##+##  ", "  ##+##   ", " ##+##    ", " #+##     ", "#+        ", "          ", "          "])
glyph("eg_field", [" #   #    ", "##   ##   ", "  # #     ", " ##  ##   ", "  ####    ", " ######   ", " ######   ", "  ####    ", "          ", "          "])
glyph("eg_fairy", ["    #     ", "    #     ", "   ###    ", "#########", " ####### ", "  #####  ", " ### ### ", " #     # ", "          ", "          "])
glyph("eg_grass", ["  ##  ##  ", " ####### ", " ##+#+## ", "  ##+##  ", "    #    ", "    #    ", "    #    ", "   ###   ", "          ", "          "])
glyph("eg_human_like", ["   ##     ", "  ####    ", "   ##     ", " ###### ", "#  ##  # ", "   ##     ", "  #  #    ", " #    #   ", "          ", "          "])
glyph("eg_mineral", ["    #     ", "   ###    ", "  ##+##   ", " ##+#+##  ", " #+###+#  ", "  ##+##   ", "   ###    ", "    #     ", "          ", "          "])
glyph("eg_amorphous", ["    #     ", "   ##     ", "  ####    ", " ##++##   ", " #++++#   ", " ##++##   ", "  ####  # ", "   ##  ## ", "          ", "          "])
glyph("eg_ditto", ["  ######  ", " ######## ", "## #### ##", "##########", "## #### ##", "###    ###", " ######## ", "  ######  ", "          ", "          "])
glyph("eg_dragon", ["    #     ", "   ###    ", "  ##+## # ", " ##+#+### ", " #+###+## ", " ##+#+##  ", "  ##+##   ", "   ###    ", "          ", "          "])
# EV
glyph("ev_hp", ["          ", " ###  ### ", "##########", "#####+####", "####+++###", " ###+#+## ", "  ######  ", "   ####   ", "    ##    ", "          "])
glyph("ev_atk", ["        ##", "       ###", "      ### ", "     ###  ", " #  ###   ", " ##+##    ", "  +##     ", " ++ ##    ", "++   #    ", "+         "])
glyph("ev_def", [" ######## ", "##########", "####++####", "####++####", "##++++++##", "##++++++##", " ###++### ", "  ##++##  ", "   ####   ", "    ##    "])
glyph("ev_spa", ["    #     ", "   ###    ", "#########", " ##+#+## ", "  #####  ", " ##+#+## ", "##     ##", "#       #", "          ", "          "])
glyph("ev_spd", [" ######## ", "##########", "####  ####", "###    ###", "##  ##  ##", "##  ##  ##", " ###  ### ", "  ######  ", "   ####   ", "    ##    "])
glyph("ev_spe", ["   ####   ", "  ##  ##  ", "  #    #  ", "  ##  ##  ", " ######   ", "##+###### ", "##+######+", "  ##   ## ", " ##    ## ", "          "])
# speciaux
glyph("ha_eye_closed", ["          ", "          ", "          ", "##      ##", " ######## ", "  #++++#  ", "   ####   ", "  # # # # ", "          ", "          "])
glyph("ha_eye_open", ["  ######  ", " ##++++## ", "##+####+##", "#+##  ##+#", "#+#    #+#", "#+##  ##+#", "##+####+##", " ##++++## ", "  ######  ", "          "])
glyph("shiny_small", ["          ", "    #     ", "    #     ", "   ###    ", "#########", "   ###    ", "    #     ", "    #     ", "        # ", "          "])
glyph("shiny_big", ["    #     ", "    #   # ", "   ###    ", "   ###    ", "#########+", " #######+ ", "   ###    ", "   ###  # ", "    #  ###", "    #   # "])
glyph("crown_small", ["#  #  #", "## # ##", "#######", "#######"])
glyph("boss", ["          ", "#   ##   #", "## #### ##", "##########", "##+####+##", "##########", "##########", " ######## ", "          ", "          "])


def draw_glyph(img, name, x0, y0, light, tint, scale=1):
    for gy, row in enumerate(G[name]):
        for gx, ch in enumerate(row):
            c = light if ch == "#" else tint if ch == "+" else None
            if c is None:
                continue
            for sy in range(scale):
                for sx in range(scale):
                    x, y = x0 + gx * scale + sx, y0 + gy * scale + sy
                    if 0 <= x < img.width and 0 <= y < img.height:
                        img.putpixel((x, y), c + (255,))


# --------------------------------------------------------------------------- formes (centre, rayon)
CX, CY, R = 11.5, 20.0, 10.6


def inside(shape, x, y, r):
    dx, dy = x + 0.5 - CX, y + 0.5 - CY
    if shape == "octagon":
        return max(abs(dx), abs(dy), (abs(dx) + abs(dy)) / 1.38) <= r
    if shape == "circle":
        return dx * dx + dy * dy <= r * r
    if shape == "diamond":
        return abs(dx) + abs(dy) <= r * 1.22 and max(abs(dx), abs(dy)) <= r * 1.02
    if shape == "egg":
        # ovale vertical a encoches laterales
        ex, ey = dx / (r * 0.82), dy / (r * 1.0)
        notch = abs(dy) < 1.6 and abs(dx) > r * 0.72
        return ex * ex + ey * ey <= 1.0 and not notch
    raise ValueError(shape)


def chain(img, tier):
    dark, mid, light = CHAIN[tier]
    # boucle de chaine en haut a droite, accrochee au sommet du medaillon
    pts = []
    for i in range(0, 13):
        a = math.radians(200 - i * 20)
        pts.append((22.5 + 7.6 * math.cos(a), 9.0 - 7.4 * math.sin(a)))
    for k, (x, y) in enumerate(pts):
        x, y = int(round(x)), int(round(y))
        horiz = k % 2 == 0
        cells = [(-1, 0), (0, 0), (1, 0), (-1, 1), (1, 1), (0, 1)] if horiz else [(0, -1), (1, -1), (0, 0), (1, 0), (0, 1), (1, 1)]
        for dx, dy in cells:
            px, py = x + dx, y + dy
            if 0 <= px < 32 and 0 <= py < 32:
                inner = (horiz and (dx, dy) == (0, 0)) or (not horiz and (dx, dy) in ((0, 0),))
                if inner:
                    continue
                c = light if dy <= 0 and dx <= 0 else mid if dy <= 0 or dx <= 0 else dark
                img.putpixel((px, py), c + (255,))
    # anneau d'accroche
    for (px, py) in ((15, 9), (16, 9), (14, 10), (17, 10), (15, 11), (16, 11)):
        img.putpixel((px, py), mid + (255,))


def medallion(tier, shape, face=None, hollow=False):
    pal = SILVER if tier == "weak" else GOLD
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    chain(img, tier)
    for y in range(32):
        for x in range(32):
            if not inside(shape, x, y, R):
                continue
            inner = inside(shape, x, y, R - 2.6)
            if inner:
                if hollow:
                    img.putpixel((x, y), (0, 0, 0, 0))
                    continue
                img.putpixel((x, y), (face or pal["face"]) + (255,))
                continue
            # cadre : lumiere en haut a gauche, ombre en bas a droite
            dx, dy = x + 0.5 - CX, y + 0.5 - CY
            t = (dx + dy) / (R * 2)
            c = pal["light"] if t < -0.18 else pal["mid"] if t < 0.2 else pal["dark"]
            if not inside(shape, x, y, R - 0.9):
                c = mix(c, pal["dark"], 0.55)
            img.putpixel((x, y), c + (255,))
    # reflet du cadre
    for (x, y) in ((4, 13), (5, 12), (6, 11)):
        if inside(shape, x, y, R) and not inside(shape, x, y, R - 2.6):
            img.putpixel((x, y), pal["shine"] + (255,))
    if hollow:
        # bord interieur assombri
        for y in range(32):
            for x in range(32):
                if inside(shape, x, y, R - 2.6) is False and inside(shape, x, y, R - 1.6):
                    p = img.getpixel((x, y))
                    if p[3]:
                        img.putpixel((x, y), mix(p[:3], (0, 0, 0), 0.35) + (255,))
    return img


def gem(img, color, radius=3.2, cx=CX, cy=CY):
    """Petite gemme ronde facettee (leurre faible)."""
    hi, lo = mix(color, (255, 255, 255), 0.55), mix(color, (0, 0, 0), 0.45)
    for y in range(32):
        for x in range(32):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            d = math.hypot(dx, dy)
            if d <= radius:
                c = color if d < radius - 0.9 else lo
                if dx + dy < -radius * 0.6 and d < radius - 0.5:
                    c = hi
                img.putpixel((x, y), c + (255,))
    img.putpixel((int(cx - radius * 0.45), int(cy - radius * 0.45)), (255, 255, 255, 255))


def face_color(key, tier):
    c = hexc(COLORS[key])
    return mix(c, (0, 0, 0), 0.08) if tier == "strong" else (34, 36, 42)


def egg(img, color, glyph_name=None, light=(255, 255, 255), small=False):
    """Oeuf (groupe d'oeuf) dans le medaillon."""
    rx, ry = (3.6, 4.6) if small else (5.6, 7.0)
    cy = CY + 0.3
    hi, lo = mix(color, (255, 255, 255), 0.45), mix(color, (0, 0, 0), 0.4)
    for y in range(32):
        for x in range(32):
            dx, dy = x + 0.5 - CX, y + 0.5 - cy
            k = 1 + (0.18 if dy < 0 else 0)  # haut plus etroit
            v = (dx * k / rx) ** 2 + (dy / ry) ** 2
            if v <= 1:
                c = lo if v > 0.72 else color
                if dx + dy * 0.6 < -rx * 0.45 and v < 0.6:
                    c = hi
                img.putpixel((x, y), c + (255,))
    if glyph_name:
        draw_glyph(img, glyph_name, int(CX - 4), int(cy - 3), light, mix(color, (0, 0, 0), 0.55))


def save(img, rel):
    p = os.path.join(OUT, rel)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    img.save(p)


TYPES = ["normal", "fire", "water", "electric", "grass", "ice", "fighting", "poison", "ground", "flying", "psychic", "bug", "rock",
         "ghost", "dragon", "dark", "steel", "fairy"]
EGGS = ["monster", "water_1", "water_2", "water_3", "bug", "flying", "field", "fairy", "grass", "human_like", "mineral",
        "amorphous", "ditto", "dragon"]
EVS = ["hp", "atk", "def", "spa", "spd", "spe"]


def light_for(color):
    lum = 0.299 * color[0] + 0.587 * color[1] + 0.114 * color[2]
    return (255, 255, 255) if lum < 170 else (40, 34, 30)


def lure(category, target, tier):
    key = f"{category}_{target}" if category in ("type", "egg_group", "ev") else category
    col = hexc(COLORS[key])
    if category == "type":
        if tier == "weak":
            img = medallion(tier, "octagon")
            gem(img, col)
        else:
            img = medallion(tier, "octagon", face=face_color(key, tier))
            draw_glyph(img, target, int(CX - 4.5), int(CY - 4.5), light_for(col), mix(col, (0, 0, 0), 0.5))
    elif category == "egg_group":
        if tier == "weak":
            img = medallion(tier, "egg", face=(190, 194, 200))
            egg(img, col, small=True)
        else:
            img = medallion(tier, "egg", face=(255, 236, 170))
            egg(img, col, "eg_" + target, light_for(col))
    elif category == "ev":
        if tier == "weak":
            img = medallion(tier, "circle")
            gem(img, col, 3.4)
            # petite fleche de progression
            for (x, y) in ((CX + 4, CY - 6), (CX + 3, CY - 5), (CX + 5, CY - 5), (CX + 4, CY - 4)):
                img.putpixel((int(x), int(y)), (230, 230, 230, 255))
        else:
            img = medallion(tier, "circle", face=face_color(key, tier))
            draw_glyph(img, "ev_" + target, int(CX - 4.5), int(CY - 4.5), light_for(col), mix(col, (0, 0, 0), 0.5))
    elif category == "hidden_ability":
        if tier == "weak":
            img = medallion(tier, "diamond", face=(40, 30, 52))
            draw_glyph(img, "ha_eye_closed", int(CX - 4.5), int(CY - 4.5), (150, 110, 220), (80, 200, 220))
        else:
            img = medallion(tier, "diamond", face=(70, 30, 100))
            draw_glyph(img, "ha_eye_open", int(CX - 4.5), int(CY - 4.5), (120, 240, 255), (255, 90, 210))
    elif category == "shiny":
        if tier == "weak":
            img = medallion(tier, "octagon")
            draw_glyph(img, "shiny_small", int(CX - 4.5), int(CY - 4.5), (255, 230, 120), (255, 255, 255))
        else:
            img = medallion(tier, "octagon", face=(40, 60, 120))
            draw_glyph(img, "shiny_big", int(CX - 4.5), int(CY - 4.5), (255, 240, 140), (120, 230, 255))
    elif category == "boss":
        if tier == "weak":
            img = medallion(tier, "octagon")
            gem(img, col, 2.8, cy=CY + 2.0)
            draw_glyph(img, "crown_small", int(CX - 3), int(CY - 4.5), (205, 208, 214), (150, 150, 160), 1)
        else:
            img = medallion(tier, "octagon", face=face_color(key, tier))
            draw_glyph(img, "boss", int(CX - 4.5), int(CY - 4.5), (255, 214, 64), (200, 140, 20))
    return img


def effect_icon(category, target):
    key = f"{category}_{target}" if category in ("type", "egg_group", "ev") else category
    col = hexc(COLORS[key])
    img = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    lo = mix(col, (0, 0, 0), 0.45)
    for y in range(1, 17):
        for x in range(1, 17):
            corner = (x in (1, 16)) and (y in (1, 16))
            if corner:
                continue
            edge = x in (1, 16) or y in (1, 16)
            img.putpixel((x, y), (lo if edge else col) + (255,))
    name = {"type": target, "egg_group": "eg_" + target, "ev": "ev_" + target,
            "hidden_ability": "ha_eye_open", "shiny": "shiny_big", "boss": "boss"}[category]
    draw_glyph(img, name, 4, 4, light_for(col), mix(col, (0, 0, 0), 0.5))
    return img


def slot_icon():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    c = (139, 139, 139, 255)
    for y in range(16):
        for x in range(16):
            dx, dy = x + 0.5 - 6.5, y + 0.5 - 10
            o = max(abs(dx), abs(dy), (abs(dx) + abs(dy)) / 1.38)
            if 3.4 <= o <= 5.2:
                img.putpixel((x, y), c)
    for i, (x, y) in enumerate(((9, 4), (10, 3), (11, 2), (12, 2), (13, 3), (13, 4), (13, 5), (12, 6), (11, 7))):
        img.putpixel((x, y), c)
    return img


def main():
    n = 0
    for tier in ("weak", "strong"):
        for t in TYPES:
            save(lure("type", t, tier), f"item/lure_type_{t}_{tier}.png"); n += 1
        for g in EGGS:
            save(lure("egg_group", g, tier), f"item/lure_egg_group_{g}_{tier}.png"); n += 1
        for s in EVS:
            save(lure("ev", s, tier), f"item/lure_ev_{s}_{tier}.png"); n += 1
        for c in ("hidden_ability", "shiny", "boss"):
            save(lure(c, c, tier), f"item/lure_{c}_{tier}.png"); n += 1
    save(medallion("weak", "octagon", hollow=True), "item/empty_silver_pendant.png")
    save(medallion("strong", "octagon", hollow=True), "item/empty_gold_pendant.png")
    for t in TYPES:
        save(effect_icon("type", t), f"mob_effect/lure_type_{t}.png")
    for g in EGGS:
        save(effect_icon("egg_group", g), f"mob_effect/lure_egg_group_{g}.png")
    for s in EVS:
        save(effect_icon("ev", s), f"mob_effect/lure_ev_{s}.png")
    for c in ("hidden_ability", "shiny", "boss"):
        save(effect_icon(c, c), f"mob_effect/lure_{c}.png")
    save(slot_icon(), "gui/slot/lure.png")
    print(f"{n} leurres + 2 pendentifs + effets + icone d'emplacement")


if __name__ == "__main__":
    main()
