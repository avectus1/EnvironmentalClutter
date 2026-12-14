"""Generates hollow log models, blockstates, loot, recipes, tags, lang and worldgen (vanilla + Regions Unexplored)."""
import json, os
MOD = "environmentalclutter"; R = "src/main/resources"; A = f"{R}/assets/{MOD}"; D = f"{R}/data/{MOD}"
RU = "regions_unexplored"
RU_COND = [{"type": "neoforge:mod_loaded", "modid": RU}]

def w(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, "w"), indent=2, ensure_ascii=False)

# wood: (namespace, biomes, rarity) ; rarity = 1 log per N chunks on average
VANILLA = {
    "oak": ((["forest", "flower_forest", "windswept_forest", "swamp", "wooded_badlands"], 1)),
    "spruce": ((["taiga", "snowy_taiga", "old_growth_pine_taiga", "old_growth_spruce_taiga"], 1)),
    "birch": ((["birch_forest", "old_growth_birch_forest"], 1)),
    "jungle": ((["jungle", "sparse_jungle", "bamboo_jungle"], 1)),
    "acacia": ((["savanna", "savanna_plateau", "windswept_savanna"], 3)),
    "dark_oak": ((["dark_forest"], 1)),
    "mangrove": ((["mangrove_swamp"], 1)),
    "cherry": ((["cherry_grove"], 1)),
}
RUW = {
    "baobab": (["baobab_savanna"], 3, {}),
    "blackwood": (["blackwood_taiga"], 1, {}),
    "cypress": (["bayou", "old_growth_bayou"], 1, {}),
    "dead": (["dry_bushland"], 3, {}),
    "eucalyptus": (["eucalyptus_forest"], 1, {"overlay": f"{RU}:block/eucalyptus_log_overlay"}),
    "kapok": (["rainforest", "sparse_rainforest"], 1, {}),
    "larch": (["boreal_taiga", "cold_boreal_taiga", "golden_boreal_taiga", "old_growth_boreal_taiga",
               "old_growth_golden_boreal_taiga"], 1, {}),
    "magnolia": (["magnolia_woodland"], 1, {}),
    "maple": (["maple_forest", "autumnal_maple_forest", "windswept_maple_forest", "temperate_grove"], 1, {}),
    "palm": (["tropics"], 3, {}),
    "pine": (["pine_taiga", "pine_slopes", "frozen_pine_taiga", "mountains", "towering_cliffs", "icy_heights"], 3, {}),
    "redwood": (["redwoods", "sparse_redwoods"], 1, {}),
    "willow": (["willow_forest", "marsh"], 1, {}),
    "silver_birch": (["silver_birch_forest"], 1, {}),
    # added: every other RU wood
    "alpha": (["alpha_grove"], 1, {"side": f"{RU}:block/alpha_log_side", "inside": f"{RU}:block/alpha_planks"}),
    "ashen": (["ashen_woodland"], 3, {"inside": f"{RU}:block/stripped_dead_log"}),
    "joshua": (["joshua_desert"], 3, {}),
    "socotra": (["dry_bushland", "outback"], 4, {}),
    "wisteria": (["wisteria_grove", "mauve_hills"], 1, {}),
    "bamboo": (["bamboo_forest"], 3, {"end": f"{RU}:block/bamboo_log", "inside": f"{RU}:block/bamboo_log", "small": True}),  # bamboo is green inside, not the yellow stripped texture
    "small_oak": ([], 0, {"end": f"{RU}:block/small_oak_log", "small": True}),
    "brimwood": ([], 0, {}),
    "cobalt": ([], 0, {}),
    "blue_bioshroom": ([], 0, {"suffix": "stem"}),
    "green_bioshroom": ([], 0, {"suffix": "stem"}),
    "pink_bioshroom": (["fungal_fen"], 3, {"suffix": "stem"}),
    "yellow_bioshroom": ([], 0, {"suffix": "stem"}),
}
RU_OAK_BIOMES = ["deciduous_forest", "cold_deciduous_forest", "old_growth_forest", "fen", "orchard"]
ES = {"alpha": "alfa", "ashen": "ceniza", "joshua": "árbol de Josué", "socotra": "socotra", "wisteria": "glicina",
      "bamboo": "bambú", "small_oak": "roble pequeño", "brimwood": "brimwood", "cobalt": "cobalto",
      "blue_bioshroom": "biohongo azul", "green_bioshroom": "biohongo verde", "pink_bioshroom": "biohongo rosa",
      "yellow_bioshroom": "biohongo amarillo","walnut": "nogal", "coconut": "coco", "azalea": "azalea", "ecologics_maple": "arce","oak": "roble", "spruce": "abeto", "birch": "abedul", "jungle": "jungla", "acacia": "acacia",
      "dark_oak": "roble oscuro", "mangrove": "mangle", "cherry": "cerezo", "baobab": "baobab",
      "blackwood": "madera negra", "cypress": "ciprés", "dead": "árbol muerto", "eucalyptus": "eucalipto",
      "kapok": "ceiba", "larch": "alerce", "magnolia": "magnolia", "maple": "arce", "palm": "palmera",
      "pine": "pino", "redwood": "secuoya", "willow": "sauce", "silver_birch": "abedul plateado"}

# ---- template model: vertical hollow log (opening up/down), rotated by the blockstate like vanilla logs.
def faces(spec):
    out = {}
    for d, tex in spec.items():
        f = {"texture": tex}
        if tex == "#side": f["cullface"] = d
        out[d] = f
    return out
template = {
    "credit": "Environmental Clutter", "render_type": "minecraft:cutout", "ambientocclusion": True,
    "textures": {"particle": "#side"},
    "elements": [
        {"name": "north_wall", "from": [0, 0, 0], "to": [16, 16, 2],
         "faces": faces({"north": "#side", "south": "#inside", "east": "#side", "west": "#side", "up": "#end", "down": "#end"})},
        {"name": "south_wall", "from": [0, 0, 14], "to": [16, 16, 16],
         "faces": faces({"south": "#side", "north": "#inside", "east": "#side", "west": "#side", "up": "#end", "down": "#end"})},
        {"name": "west_wall", "from": [0, 0, 2], "to": [2, 16, 14],
         "faces": faces({"west": "#side", "east": "#inside", "up": "#end", "down": "#end"})},
        {"name": "east_wall", "from": [14, 0, 2], "to": [16, 16, 14],
         "faces": faces({"east": "#side", "west": "#inside", "up": "#end", "down": "#end"})},
    ]}
# up/down cullface for the ring faces too
for e in template["elements"]:
    e["faces"]["up"]["cullface"] = "up"; e["faces"]["down"]["cullface"] = "down"
w(f"{A}/models/block/hollow_log/template.json", template)
# mossy: same, plus a 1px moss lining on the inside of the north wall (the floor once rotated to lie down)
import copy as _copy
mossy = _copy.deepcopy(template)
import random as _random
def _runs(depths):
    """merge neighbouring columns with the same depth -> (start, end, depth)"""
    out=[]; i=0
    while i < len(depths):
        j=i
        while j+1 < len(depths) and depths[j+1]==depths[i]: j+=1
        if depths[i] > 0: out.append((i, j+1, depths[i]))
        i=j+1
    return out
def _depths(seed, n, lo, hi, gap=0.12):
    r=_random.Random(seed); d=[]
    for _ in range(n):
        if r.random() < gap: d.append(0); continue
        v = lo + (1 if r.random() < 0.55 else 0)
        if r.random() < 0.25: v += 1
        if r.random() < 0.10: v += 1
        d.append(min(v, hi))
    return d
def _mf(*dirs): return {d: {"texture": "#moss"} for d in dirs}
def drips_over_rim(seed, end):
    """moss hanging from the inner floor over the opening's bottom rim (template coords: floor = north wall z0..2,
    lining top at z=3; ends are y=16 ("top") and y=0 ("bottom"))"""
    els=[]
    for a0, a1, d in _runs(_depths(seed, 12, 1, 3)):
        x0, x1 = 2 + a0, 2 + a1
        if end == "top": f, t = [x0, 16.01, 3 - d], [x1, 17, 3]
        else:            f, t = [x0, -1, 3 - d], [x1, -0.01, 3]
        els.append({"name": "moss_drip", "from": f, "to": t,
                    "faces": _mf("up" if end == "top" else "down", "north", "south", "east", "west")})
    return els
M = lambda: {"texture": "#moss"}
# moss lining on the inner floor (north wall's inside; it becomes the floor once the log lies down)
mossy["elements"].append({"name": "moss_lining", "from": [2, 0, 2], "to": [14, 16, 3], "faces": {
    "south": M(), "east": M(), "west": M()}})
# spilling out of both openings as 3D drips hanging over the floor rim (1px thick, uneven lengths)
for _el in drips_over_rim(seed=3, end="top") + drips_over_rim(seed=8, end="bottom"):
    mossy["elements"].append(_el)
# a small patch creeping up the inside of one side wall
mossy["elements"].append({"name": "moss_creep", "from": [2, 4, 3], "to": [3, 11, 5], "faces": {
    "east": M(), "south": M(), "up": M(), "down": M()}})
mossy["textures"]["moss"] = "minecraft:block/moss_block"
# Moss on top: a real 1px-thick layer (template south face = top of the lying log) with 3D drips
# hanging down both sides (x=-1 / x=16) and over one end (y=16). Everything uses the vanilla moss block texture.
TOP_MOSS_ELS = [{"name": "top_moss", "from": [0, 0, 16], "to": [16, 16, 17], "faces": _mf("south", "east", "west", "up", "down")}]
for a0, a1, d in _runs(_depths(11, 16, 1, 4)):      # left side
    TOP_MOSS_ELS.append({"name": "top_moss_drip_l", "from": [-1, a0, 17 - 1 - d], "to": [0, a1, 17],
                         "faces": _mf("west", "north", "south", "up", "down")})
for a0, a1, d in _runs(_depths(23, 16, 1, 4)):      # right side
    TOP_MOSS_ELS.append({"name": "top_moss_drip_r", "from": [16, a0, 17 - 1 - d], "to": [17, a1, 17],
                         "faces": _mf("east", "north", "south", "up", "down")})
for a0, a1, d in _runs(_depths(37, 16, 1, 3)):      # one end, over the rings
    TOP_MOSS_ELS.append({"name": "top_moss_drip_end", "from": [a0, 16.01, 17 - 1 - d], "to": [a1, 17, 16.98],
                         "faces": _mf("up", "north", "south", "east", "west")})
def with_top_moss(t):
    t = _copy.deepcopy(t); t["elements"] += _copy.deepcopy(TOP_MOSS_ELS)
    t["textures"]["moss"] = "minecraft:block/moss_block"
    return t
mossy = _copy.deepcopy(template)   # inner moss removed on request: mossy == plain
w(f"{A}/models/block/hollow_log/template_mossy.json", mossy)
def with_overlay(t):
    t = _copy.deepcopy(t); extra = []
    for e in t["elements"]:
        outer = {d: {"texture": "#overlay", "tintindex": 0, **({"cullface": f["cullface"]} if "cullface" in f else {})}
                 for d, f in e["faces"].items() if f["texture"] == "#side"}
        if outer: extra.append({"name": e["name"] + "_overlay", "from": e["from"], "to": e["to"], "faces": outer})
    t["elements"] += extra; return t
w(f"{A}/models/block/hollow_log/template_overlay.json", with_overlay(template))

# Inventory icon: the same log lying on its side (hole facing the viewer), like Project: Vibrant Journeys.
# Rotates the upright template like the blockstate's x:90 does: up -> north, north -> down.
DIR_MAP = {"up": "north", "north": "down", "down": "south", "south": "up", "east": "east", "west": "west"}
def lying(t):
    t = _copy.deepcopy(t)
    for e in t["elements"]:
        (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
        e["from"], e["to"] = [x0, z0, 16 - y1], [x1, z1, 16 - y0]
        faces = {}
        for d, f in e["faces"].items():
            f = dict(f); f.pop("cullface", None)
            nd = DIR_MAP[d]
            if nd in ("east", "west") and f["texture"] in ("#side", "#inside", "#overlay"):
                f["rotation"] = 90   # keep the bark grain running along the log
            faces[nd] = f
        e["faces"] = faces
    return t
w(f"{A}/models/block/hollow_log/item_template.json", lying(template))
w(f"{A}/models/block/hollow_log/item_template_overlay.json", lying(with_overlay(template)))

# RU "small logs" (bamboo, small oak): a thin 8x8 tube with a 4x4 hole, like RU's own thin logs.
# Their texture is an atlas: left 8px = bark strip, top-right 8x8 = end rings - exactly the tube's size, so no stretching.
def auto_uv(d, f, t):
    if d == "down":  return [f[0], 16 - t[2], t[0], 16 - f[2]]
    if d == "up":    return [f[0], f[2], t[0], t[2]]
    if d == "north": return [16 - t[0], 16 - t[1], 16 - f[0], 16 - f[1]]
    if d == "south": return [f[0], 16 - t[1], t[0], 16 - f[1]]
    if d == "west":  return [f[2], 16 - t[1], t[2], 16 - f[1]]
    return [16 - t[2], 16 - t[1], 16 - f[2], 16 - f[1]]  # east
def small_face(d, tex, f, t):
    u0, v0, u1, v1 = auto_uv(d, f, t)
    if tex == "#end": uv = [u0 - 4 + 8, v0 - 4, u1 - 4 + 8, v1 - 4]   # rings: top-right 8x8
    else:             uv = [u0 - 4, v0, u1 - 4, v1]                   # bark/stripped: left 8px strip
    face = {"texture": tex, "uv": uv}
    if tex == "#end": face["cullface"] = d
    return face
SMALL_WALLS = [  # (name, from, to, outer side, inner side)
    ("north_wall", [4, 0, 4], [12, 16, 6], "north", "south"),
    ("south_wall", [4, 0, 10], [12, 16, 12], "south", "north"),
    ("west_wall", [4, 0, 6], [6, 16, 10], "west", "east"),
    ("east_wall", [10, 0, 6], [12, 16, 10], "east", "west"),
]
small_els = []
for nm, f, t, outer, inner in SMALL_WALLS:
    faces = {outer: small_face(outer, "#side", f, t), inner: small_face(inner, "#inside", f, t),
             "up": small_face("up", "#end", f, t), "down": small_face("down", "#end", f, t)}
    if nm in ("north_wall", "south_wall"):  # the corner edges of the outer bark
        faces["east"] = small_face("east", "#side", f, t); faces["west"] = small_face("west", "#side", f, t)
    small_els.append({"name": nm, "from": f, "to": t, "faces": faces})
small_tpl = {"credit": "Environmental Clutter", "render_type": "minecraft:cutout", "ambientocclusion": True,
             "textures": {"particle": "#side"}, "elements": small_els}
w(f"{A}/models/block/hollow_log/template_small.json", small_tpl)
w(f"{A}/models/block/hollow_log/template_small_mossy.json", small_tpl)  # too thin for a moss lining
# lying down the tube must rest on the ground: shift it 4px toward the side that becomes the bottom (template z)
small_lying = _copy.deepcopy(small_tpl)
for _e in small_lying["elements"]:
    _e["from"][2] -= 4; _e["to"][2] -= 4
w(f"{A}/models/block/hollow_log/template_small_lying.json", small_lying)
w(f"{A}/models/block/hollow_log/template_overlay_mossy.json", with_overlay(mossy))


# same camera angles vanilla uses for full blocks (minecraft:block/block), so the item renders as a 3D block
BLOCK_DISPLAY = {
    "gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.625, 0.625, 0.625]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.25, 0.25, 0.25]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.5, 0.5, 0.5]},
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.375, 0.375, 0.375]},
    "thirdperson_lefthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.375, 0.375, 0.375]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.40, 0.40, 0.40]},
    "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 0, 0], "scale": [0.40, 0.40, 0.40]},
}
# ---- outer cover (moss / snow): top fully covered, ragged edge on the sides from the mask ----
from PIL import Image as _Image
_mask = _Image.open("tools/cover_edge_mask.png").convert("RGBA")
EDGE = []
for _x in range(16):
    _n = 0
    while _n < 16 and _mask.getpixel((_x, _n))[3] > 0: _n += 1
    EDGE.append(_n)
def _edge_runs(heights):
    out = []; i = 0
    while i < 16:
        j = i
        while j + 1 < 16 and heights[j + 1] == heights[i]: j += 1
        if heights[i] > 0: out.append((i, j + 1, heights[i]))
        i = j + 1
    return out
O = 0   # coplanar with the log face and drawn after it (like the vanilla grass overlay) -> no z-fighting at distance
def cover_main():
    els = [{"name": "cover_top", "from": [0, 0, 16], "to": [16, 16, 16 + O], "faces": {"south": {"texture": "#cover", "cullface": "south"}}}]
    for a0, a1, h in _edge_runs(EDGE):                       # side 1 (east), edge along the top
        els.append({"name": "cover_side_e", "from": [16, a0, 16 - h], "to": [16 + O, a1, 16], "faces": {"east": {"texture": "#cover", "cullface": "east"}}})
    for a0, a1, h in _edge_runs(EDGE[::-1]):                 # side 2 (west), mirrored
        els.append({"name": "cover_side_w", "from": [-O, a0, 16 - h], "to": [0, a1, 16], "faces": {"west": {"texture": "#cover", "cullface": "west"}}})
    return els
def cover_end(pos):
    # on the ends only cover the wood ring: full edge on the 2px corner walls, at most the 2px rim above the hole
    hs = [EDGE[x] if (x < 2 or x >= 14) else min(EDGE[x], 2) for x in range(16)]
    if not pos: hs = hs[::-1]
    els = []
    for a0, a1, h in _edge_runs(hs):
        if pos: els.append({"name": "cover_end", "from": [a0, 16, 16 - h], "to": [a1, 16 + O, 16], "faces": {"up": {"texture": "#cover", "cullface": "up"}}})
        else:   els.append({"name": "cover_end", "from": [a0, -O, 16 - h], "to": [a1, 0, 16], "faces": {"down": {"texture": "#cover", "cullface": "down"}}})
    return els
COVER_TEX = {"moss": "minecraft:block/moss_block", "snow": "minecraft:block/snow"}
for _c, _tex in COVER_TEX.items():
    for _part, _els in (("main", cover_main()), ("end_pos", cover_end(True)), ("end_neg", cover_end(False))):
        w(f"{A}/models/block/hollow_log/cover_{_c}_{_part}.json",
          {"credit": "Environmental Clutter", "textures": {"cover": _tex, "particle": _tex}, "elements": _els})


# ---- covered base models: the outer faces are cut into cover pieces and wood pieces, nothing overlaps
# (overlay quads on top of the log z-fight / lose the depth test with some renderers)
def _cov_east(y, z):  return z >= 16 - EDGE[y]
def _cov_west(y, z):  return z >= 16 - EDGE[15 - y]
_HS = [EDGE[x] if (x < 2 or x >= 14) else min(EDGE[x], 2) for x in range(16)]
def _ring(x, z): return x < 2 or x >= 14 or z < 2 or z >= 14
def _cov_up(x, z):   return z >= 16 - _HS[x]
def _cov_down(x, z): return z >= 16 - _HS[15 - x]
def _rects(grid):
    """greedy merge of a 16x16 label grid (None = no face) -> [(label, a0, a1, b0, b1)]"""
    used = [[False]*16 for _ in range(16)]; out = []
    for a in range(16):
        for b in range(16):
            lab = grid[a][b]
            if lab is None or used[a][b]: continue
            b1 = b
            while b1 + 1 < 16 and grid[a][b1 + 1] == lab and not used[a][b1 + 1]: b1 += 1
            a1 = a
            while a1 + 1 < 16 and all(grid[a1 + 1][k] == lab and not used[a1 + 1][k] for k in range(b, b1 + 1)): a1 += 1
            for i in range(a, a1 + 1):
                for k in range(b, b1 + 1): used[i][k] = True
            out.append((lab, a, a1 + 1, b, b1 + 1))
    return out
def covered_template(overlay=False):
    t = _copy.deepcopy(template)
    OUTER = {"north_wall": ("east", "west"), "south_wall": ("east", "west", "south"),
             "west_wall": ("west",), "east_wall": ("east",)}    # the inner (#inside) faces stay
    for e in t["elements"]:           # drop every outer face; they are rebuilt below
        for d in OUTER[e["name"]] + ("up", "down"): e["faces"].pop(d, None)
        assert e["faces"], e["name"]
    els = []
    def add(lab, d, frm, to):
        tex = "#cover" if lab == "c" else ("#end" if d in ("up", "down") else "#side")
        els.append({"name": "cov_" + d, "from": frm, "to": to, "faces": {d: {"texture": tex, "cullface": d}}})
        if overlay and tex == "#side":
            els.append({"name": "cov_" + d + "_overlay", "from": frm, "to": to,
                        "faces": {d: {"texture": "#overlay", "tintindex": 0, "cullface": d}}})
    # top of the lying log (template south, z=16): fully covered
    add("c", "south", [0, 0, 16], [16, 16, 16])
    for d, x, fn in (("east", 16, _cov_east), ("west", 0, _cov_west)):      # grid[y][z]
        g = [["c" if fn(y, z) else "w" for z in range(16)] for y in range(16)]
        for lab, y0, y1, z0, z1 in _rects(g): add(lab, d, [x, y0, z0], [x, y1, z1])
    for d, y, fn in (("up", 16, _cov_up), ("down", 0, _cov_down)):          # grid[x][z], ring only
        g = [[(("c" if fn(x, z) else "w") if _ring(x, z) else None) for z in range(16)] for x in range(16)]
        for lab, x0, x1, z0, z1 in _rects(g): add(lab, d, [x0, y, z0], [x1, y, z1])
    t["elements"] += els
    return t
w(f"{A}/models/block/hollow_log/template_covered.json", covered_template())
w(f"{A}/models/block/hollow_log/template_overlay_covered.json", covered_template(overlay=True))
# the old overlay-only cover models are no longer used
for _c in COVER_TEX:
    for _part in ("main", "end_pos", "end_neg"):
        _f = f"{A}/models/block/hollow_log/cover_{_c}_{_part}.json"
        if os.path.exists(_f): os.remove(_f)

lang_en = json.load(open(f"{A}/lang/en_us.json")); lang_es = json.load(open(f"{A}/lang/es_mx.json"))
axe = []
def wood(name, ns, biomes, rarity, ru, tex=None, modid=RU, biome_ns=None, suffix="log",
         side=None, end=None, inside=None, overlay=None, small=False, near=None):
    tex = tex or name
    bid = f"hollow_{name}_{suffix}"
    side = side or f"{ns}:block/{tex}_{suffix}"
    end = end or f"{ns}:block/{tex}_{suffix}_top"
    inside = inside or ("minecraft:block/stripped_birch_log" if name == "silver_birch" else f"{ns}:block/stripped_{tex}_{suffix}")
    tpl = "template_small" if small else ("template_overlay" if overlay else "template")
    texs = {"side": side, "end": end, "inside": inside, "particle": side}
    if overlay: texs["overlay"] = overlay
    w(f"{A}/models/block/hollow_log/{bid}.json", {"parent": f"{MOD}:block/hollow_log/{tpl}", "textures": texs})
    w(f"{A}/models/block/hollow_log/{bid}_mossy.json", {"parent": f"{MOD}:block/hollow_log/{tpl}_mossy", "textures": texs})
    m = f"{MOD}:block/hollow_log/{bid}"
    ROT = {"y": {}, "z": {"x": 90}, "x": {"x": 90, "y": 90}}
    if small:
        w(f"{A}/models/block/hollow_log/{bid}_lying.json", {"parent": f"{MOD}:block/hollow_log/template_small_lying", "textures": texs})
        parts = [{"when": {"axis": "y"}, "apply": {"model": m}}] + \
                [{"when": {"axis": ax}, "apply": {"model": m + "_lying", **ROT[ax]}} for ax in ("z", "x")]
    else:
        parts = [{"when": {"axis": ax}, "apply": {"model": m, **ROT[ax]}} for ax in ("y", "z", "x")]
    if not small:   # lying logs with a cover use the cut-up covered model instead of the plain one
        parts = [{"when": {"axis": "y"}, "apply": {"model": m}}]
        for ax in ("z", "x"):
            parts.append({"when": {"axis": ax, "cover": "none"}, "apply": {"model": m, **ROT[ax]}})
            for c in COVER_TEX:
                parts.append({"when": {"axis": ax, "cover": c}, "apply": {"model": f"{m}_{c}", **ROT[ax]}})
        for c, ctex in COVER_TEX.items():
            w(f"{A}/models/block/hollow_log/{bid}_{c}.json",
              {"parent": f"{MOD}:block/hollow_log/{tpl}_covered", "textures": {**texs, "cover": ctex}})
    w(f"{A}/blockstates/{bid}.json", {"multipart": parts})
    if small:   # thin RU logs keep their upright pole icon
        w(f"{A}/models/item/{bid}.json", {"parent": m, "display": BLOCK_DISPLAY})
    else:
        w(f"{A}/models/item/{bid}.json", {"parent": f"{MOD}:block/hollow_log/item_{tpl}", "textures": texs,
                                          "display": BLOCK_DISPLAY})
    cond = {"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": modid}]} if ru else {}
    w(f"{D}/loot_table/blocks/{bid}.json", {**cond, "type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0,
      "entries": [{"type": "minecraft:item", "name": f"{MOD}:{bid}"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    w(f"{D}/recipe/{bid}.json", {**cond, "type": "minecraft:crafting_shaped", "category": "building",
      "pattern": [" L ", "L L", " L "], "key": {"L": {"item": f"{ns}:{tex}_{suffix}"}},
      "result": {"id": f"{MOD}:{bid}", "count": 4}})
    lang_en[f"block.{MOD}.{bid}"] = "Hollow " + name.replace("_", " ").title() + (" Stem" if suffix == "stem" else " Log")
    lang_es[f"block.{MOD}.{bid}"] = ("Tallo hueco de " if suffix == "stem" else "Tronco hueco de ") + ES[name]
    if name == "ecologics_maple": lang_en[f"block.{MOD}.{bid}"] = "Hollow Maple Log"
    axe.append({"id": f"{MOD}:{bid}", "required": False} if ru else f"{MOD}:{bid}")
    # worldgen
    if not biomes: return  # block only, no worldgen (e.g. azalea grows underground)
    w(f"{D}/worldgen/configured_feature/fallen_{bid}.json", {**cond, "type": f"{MOD}:fallen_hollow_log", "config": {
      "log": {"Name": f"{MOD}:{bid}", "Properties": {"axis": "x", "mossy": "false", "cover": "none", "connected_pos": "false", "connected_neg": "false"}}, "min_length": 3, "max_length": 4,
      "decoration_chance": 0.25, "inside_moss_chance": 0.5, "top_moss_chance": 0.45, **({"near_block": near, "near_radius": 7} if near else {})}})
    w(f"{D}/worldgen/placed_feature/fallen_{bid}.json", {**cond, "feature": f"{MOD}:fallen_{bid}", "placement": [
      ({"type": "minecraft:count", "count": 1} if rarity <= 1 else {"type": "minecraft:rarity_filter", "chance": rarity}), {"type": "minecraft:in_square"},
      {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING_NO_LEAVES"}, {"type": "minecraft:biome"}]})
    bns = biome_ns or (RU if ru else "minecraft")
    path = f"{D}/neoforge/biome_modifier/" + (f"compat/{modid}/" if ru else "") + f"fallen_{bid}.json"
    w(path, {**cond, "type": "neoforge:add_features", "biomes": [f"{bns}:{b}" for b in biomes],
             "features": [f"{MOD}:fallen_{bid}"], "step": "vegetal_decoration"})

for n, (b, r) in VANILLA.items(): wood(n, "minecraft", b, r, False)
for n, (b, r, kw) in RUW.items(): wood(n, RU, b, r, True, **kw)
# Ecologics: its trees grow in vanilla biomes (maple in forests, walnut in plains, coconut on beaches)
ECO = {
    "walnut": ("walnut", ["plains"], 1),  # only next to walnut trees (near_block below)
    "coconut": ("coconut", ["beach"], 6),
    "azalea": ("azalea", [], 0),
    "ecologics_maple": ("maple", ["forest", "flower_forest", "windswept_forest"], 3),
}
for n, (t, b, r) in ECO.items():
    wood(n, "ecologics", b, r, True, tex=t, modid="ecologics", biome_ns="minecraft",
         near="ecologics:walnut_log" if n == "walnut" else None)
# RU biomes that grow vanilla oak
w(f"{D}/neoforge/biome_modifier/compat/regions_unexplored/fallen_hollow_oak_log.json", {"neoforge:conditions": RU_COND,
  "type": "neoforge:add_features", "biomes": [f"{RU}:{b}" for b in RU_OAK_BIOMES],
  "features": [f"{MOD}:fallen_hollow_oak_log_ru"], "step": "vegetal_decoration"})
# own copy of the placed feature: one placed feature must never be added by two biome modifiers (feature order cycle)
w(f"{D}/worldgen/placed_feature/fallen_hollow_oak_log_ru.json",
  {"neoforge:conditions": RU_COND, **json.load(open(f"{D}/worldgen/placed_feature/fallen_hollow_oak_log.json"))})
w(f"{R}/data/minecraft/tags/block/mineable/axe.json", {"replace": False, "values": axe})
w(f"{A}/lang/en_us.json", lang_en); w(f"{A}/lang/es_mx.json", lang_es)
print(len(VANILLA) + len(RUW), "hollow logs")
