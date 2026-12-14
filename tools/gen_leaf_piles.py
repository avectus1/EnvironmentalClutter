"""Generates leaf pile models, blockstates, items, loot, recipes, lang, compost and worldgen (vanilla + RU + Ecologics)."""
import json, os
MOD = "environmentalclutter"; R = "src/main/resources"; A = f"{R}/assets/{MOD}"; D = f"{R}/data/{MOD}"
RU = "regions_unexplored"; ECO = "ecologics"

def w(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, "w"), indent=2, ensure_ascii=False)

VANILLA = ["oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "azalea", "flowering_azalea"]
RU_PILES = ["alpha", "ashen", "bamboo", "baobab", "blackwood", "blue_magnolia", "brimwood", "cypress", "dead",
            "dead_pine", "eucalyptus", "golden_larch", "kapok", "larch", "lavender_wisteria", "magnolia", "maple",
            "orange_maple", "palm", "pine", "pink_magnolia", "red_maple", "redwood", "salmon_wisteria", "silver_birch",
            "sky_wisteria", "socotra", "white_magnolia", "willow"]
RU_TEX = {"lavender_wisteria": "wisteria_leaves", "salmon_wisteria": "wisteria_leaves", "sky_wisteria": "wisteria_leaves",
          "palm": "palm_leaves_top"}
ECO_PILES = ["coconut", "green_maple", "orange_maple", "red_maple", "walnut", "yellow_maple"]
ES = {"oak": "roble", "spruce": "abeto", "birch": "abedul", "jungle": "jungla", "acacia": "acacia",
      "dark_oak": "roble oscuro", "mangrove": "mangle", "cherry": "cerezo", "azalea": "azalea",
      "flowering_azalea": "azalea florecida", "alpha": "alfa", "ashen": "ceniza", "bamboo": "bambú",
      "baobab": "baobab", "blackwood": "madera negra", "blue_magnolia": "magnolia azul", "brimwood": "brimwood",
      "cypress": "ciprés", "dead": "árbol muerto", "dead_pine": "pino muerto", "eucalyptus": "eucalipto",
      "golden_larch": "alerce dorado", "kapok": "ceiba", "larch": "alerce", "lavender_wisteria": "glicina lavanda",
      "magnolia": "magnolia", "maple": "arce", "orange_maple": "arce naranja", "palm": "palmera", "pine": "pino",
      "pink_magnolia": "magnolia rosa", "red_maple": "arce rojo", "redwood": "secuoya",
      "salmon_wisteria": "glicina salmón", "silver_birch": "abedul plateado", "sky_wisteria": "glicina celeste",
      "socotra": "socotra", "white_magnolia": "magnolia blanca", "willow": "sauce", "coconut": "cocotero",
      "green_maple": "arce verde", "yellow_maple": "arce amarillo", "walnut": "nogal"}

# ---- our own pile shape: a little leafy hill made of 8x8 leaf pieces.
#  ground pieces cover the block, slope pieces lean in from the four sides (rising to the middle),
#  a cap sits on top and a few loose leaves stick out at angles so it looks bushy. 3 variants.
import random as _r
def piece(name, f, t, uv, rot=None):
    el = {"name": name, "from": f, "to": t, "shade": True, "faces": {
        "up": {"uv": uv, "texture": "#leaves", "tintindex": 0},
        "down": {"uv": [uv[0], uv[3], uv[2], uv[1]], "texture": "#leaves", "tintindex": 0}}}
    if rot: el["rotation"] = rot
    return el
QUADS = [[0, 0, 8, 8], [8, 0, 16, 8], [0, 8, 8, 16], [8, 8, 16, 16]]
def hill(seed, cap_y, slope_len, lean_in, pokers, tier2=None, cap=True):
    rnd = _r.Random(seed); q = lambda: rnd.choice(QUADS)
    els = []
    # ground: four quadrants, each at its own tiny height so none of them share a plane
    for i, (x, z) in enumerate([(0, 0), (8, 0), (0, 8), (8, 8)]):
        y = 0.1 + 0.05 * i
        els.append(piece(f"ground_{i}", [x, y, z], [x + 8, y, z + 8], QUADS[i]))
    # slopes: 8 wide, leaning up toward the centre from each side (rotation sign makes the inner edge rise)
    o = lean_in; L = slope_len
    els.append(piece("slope_n", [4, 0.4, o], [12, 0.4, o + L], q(), {"angle": -22.5, "axis": "x", "origin": [8, 0.4, o]}))
    els.append(piece("slope_s", [4, 0.45, 16 - o - L], [12, 0.45, 16 - o], q(), {"angle": 22.5, "axis": "x", "origin": [8, 0.45, 16 - o]}))
    els.append(piece("slope_w", [o, 0.5, 4], [o + L, 0.5, 12], q(), {"angle": 22.5, "axis": "z", "origin": [o, 0.5, 8]}))
    els.append(piece("slope_e", [16 - o - L, 0.55, 4], [16 - o, 0.55, 12], q(), {"angle": -22.5, "axis": "z", "origin": [16 - o, 0.55, 8]}))
    # second, smaller ring of slopes higher up -> a rounder, taller hill
    if tier2:
        y2, o2, L2 = tier2
        els.append(piece("upper_n", [5, y2, o2], [11, y2, o2 + L2], q(), {"angle": -22.5, "axis": "x", "origin": [8, y2, o2]}))
        els.append(piece("upper_s", [5, y2 + 0.05, 16 - o2 - L2], [11, y2 + 0.05, 16 - o2], q(), {"angle": 22.5, "axis": "x", "origin": [8, y2 + 0.05, 16 - o2]}))
        els.append(piece("upper_w", [o2, y2 + 0.1, 5], [o2 + L2, y2 + 0.1, 11], q(), {"angle": 22.5, "axis": "z", "origin": [o2, y2 + 0.1, 8]}))
        els.append(piece("upper_e", [16 - o2 - L2, y2 + 0.15, 5], [16 - o2, y2 + 0.15, 11], q(), {"angle": -22.5, "axis": "z", "origin": [16 - o2, y2 + 0.15, 8]}))
    # cap (the tall hill has none: its upper slopes already close the top and a cap looked out of place)
    if cap: els.append(piece("cap", [4.5, cap_y, 4.5], [11.5, cap_y, 11.5], q(), {"angle": rnd.choice([22.5, -22.5]), "axis": "y", "origin": [8, cap_y, 8]}))
    # loose leaves sticking out
    for i, (x, z, ax, ang, y) in enumerate(pokers):
        els.append(piece(f"loose_{i}", [x, y, z], [x + 6, y, z + 6], q(), {"angle": ang, "axis": ax, "origin": [x + 3, y, z + 3]}))
    return {"credit": "Environmental Clutter", "render_type": "minecraft:cutout_mipped", "ambientocclusion": False,
            "textures": {"particle": "#leaves"}, "elements": els}
VARIANTS = [   # medium, tall, low
    hill(1, 4.6, 8, 1.0, [(1, 9, "x", 22.5, 1.3), (10, 2, "z", -22.5, 1.6)], tier2=(2.2, 3.5, 5), cap=False),
    hill(2, 5.6, 8, 0.5, [(9, 9, "x", -22.5, 1.5), (2, 1, "z", 22.5, 1.2), (10, 6, "x", 22.5, 3.2)], tier2=(2.6, 3.0, 6), cap=False),
    hill(3, 2.8, 7, 1.5, [(2, 5, "z", -22.5, 1.1), (9, 10, "z", 22.5, 1.4)]),
]
import shutil as _sh
_sh.rmtree(f"{A}/models/block/leaf_pile", ignore_errors=True)
for i, v in enumerate(VARIANTS, 1): w(f"{A}/models/block/leaf_pile/template_{i}.json", v)
# floating on water: flat, like a lily pad, a few leaves overlapping at slightly different heights
_float = []
for i, (x, z) in enumerate([(0, 0), (8, 0), (0, 8), (8, 8)]):
    y = 0.25 + 0.05 * i
    _float.append(piece(f"float_{i}", [x, y, z], [x + 8, y, z + 8], QUADS[i]))
_float.append(piece("float_mid", [4, 0.6, 4], [12, 0.6, 12], QUADS[3], {"angle": 22.5, "axis": "y", "origin": [8, 0.6, 8]}))
w(f"{A}/models/block/leaf_pile/template_floating.json", {"credit": "Environmental Clutter", "render_type": "minecraft:cutout_mipped",
  "ambientocclusion": False, "textures": {"particle": "#leaves"}, "elements": _float})
DISPLAY = {
    "gui": {"rotation": [30, 225, 0], "translation": [0, 2, 0], "scale": [0.8, 0.8, 0.8]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.5, 0.5, 0.5]},
    "fixed": {"rotation": [90, 0, 0], "translation": [0, 0, -2], "scale": [0.8, 0.8, 0.8]},
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.375, 0.375, 0.375]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 4, 0], "scale": [0.4, 0.4, 0.4]},
    "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 4, 0], "scale": [0.4, 0.4, 0.4]},
}

lang_en = json.load(open(f"{A}/lang/en_us.json")); lang_es = json.load(open(f"{A}/lang/es_mx.json"))
mapping = []   # worldgen: leaves block -> pile
compost = {}

def pile(bid, name, leaves, tex, modid=None):
    m = f"{MOD}:block/leaf_pile/{bid}"
    for i in (1, 2, 3, "floating"):
        w(f"{A}/models/block/leaf_pile/{bid}_{i}.json", {"parent": f"{MOD}:block/leaf_pile/template_{i}", "textures": {"leaves": tex}})
    w(f"{A}/blockstates/{bid}.json", {"variants": {
        "floating=false": [{"model": f"{m}_{i}", **({"y": r} if r else {})} for i in (1, 2, 3) for r in (0, 90, 180, 270)],
        "floating=true": [{"model": f"{m}_floating", **({"y": r} if r else {})} for r in (0, 90, 180, 270)]}})
    w(f"{A}/models/item/{bid}.json", {"parent": f"{m}_2", "display": DISPLAY})
    cond = {"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": modid}]} if modid else {}
    w(f"{D}/loot_table/blocks/{bid}.json", {**cond, "type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0,
      "entries": [{"type": "minecraft:item", "name": f"{MOD}:{bid}"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    w(f"{D}/recipe/{bid}.json", {**cond, "type": "minecraft:crafting_shapeless", "category": "building", "group": "leaf_pile",
      "ingredients": [{"item": leaves}, {"item": leaves}], "result": {"id": f"{MOD}:{bid}", "count": 4}})
    nice = name.replace("_", " ").title()
    lang_en[f"block.{MOD}.{bid}"] = f"{nice} Leaf Pile"
    lang_es[f"block.{MOD}.{bid}"] = f"Montón de hojas de {ES[name]}"
    mapping.append({"leaves": leaves, "pile": f"{MOD}:{bid}"})
    if not modid: compost[f"{MOD}:{bid}"] = {"chance": 0.3}

for n in VANILLA: pile(f"{n}_leaf_pile", n, f"minecraft:{n}_leaves", f"minecraft:block/{n}_leaves")
for n in RU_PILES: pile(f"{n}_leaf_pile", n, f"{RU}:{n}_leaves", f"{RU}:block/{RU_TEX.get(n, n + '_leaves')}", RU)
for n in ECO_PILES: pile(f"ecologics_{n}_leaf_pile", n, f"{ECO}:{n}_leaves", f"{ECO}:block/{n}_leaves", ECO)
lang_en[f"block.{MOD}.ecologics_green_maple_leaf_pile"] = "Green Maple Leaf Pile"
# RU leaves without a pile of their own drop the closest one
mapping += [{"leaves": f"{RU}:apple_oak_leaves", "pile": f"{MOD}:oak_leaf_pile"},
            {"leaves": f"{RU}:flowering_leaves", "pile": f"{MOD}:oak_leaf_pile"}]

json.dump(lang_en, open(f"{A}/lang/en_us.json", "w"), indent=2, ensure_ascii=False)
json.dump(lang_es, open(f"{A}/lang/es_mx.json", "w"), indent=2, ensure_ascii=False)
w(f"{R}/data/neoforge/data_maps/item/compostables.json", {"values": compost})

# ---- worldgen, PVJ-like: small patches, only under a canopy, pile matches the leaves overhead.
# Unknown ids (mod not installed) are skipped by the feature, so one feature covers every mod.
w(f"{D}/worldgen/configured_feature/leaf_piles.json", {"type": f"{MOD}:leaf_pile",
  "config": {"mappings": mapping, "tries": 6, "xz_spread": 5, "canopy_search": 24}})
w(f"{D}/worldgen/placed_feature/leaf_piles.json", {"feature": f"{MOD}:leaf_piles", "placement": [
  {"type": "minecraft:count", "count": 2}, {"type": "minecraft:in_square"},
  {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING_NO_LEAVES"}, {"type": "minecraft:biome"}]})
w(f"{D}/neoforge/biome_modifier/leaf_piles.json", {"type": "neoforge:add_features", "biomes": "#minecraft:is_overworld",
  "features": [f"{MOD}:leaf_piles"], "step": "vegetal_decoration"})
print(len(mapping), "mappings")
