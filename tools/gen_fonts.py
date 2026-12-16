#!/usr/bin/env python3
"""Builds the terminal fonts in app/src/main/res/font/ from Google Fonts (all SIL OFL 1.1).

Adapted from scrollwerk's tools/gen_fonts.py. Every family is monospaced, cut to static Regular and
Bold (variable fonts via fontTools' instancer) and subset to Latin plus what a terminal draws with:
box drawing, blocks, arrows, geometric shapes and Powerline separators, where the font has them.
Other characters fall back to the phone's own fonts. Each family's OFL.txt goes to
app/src/main/assets/licenses/fonts/<family>.txt.

Usage: tools/gen_fonts.py [CACHE_DIR]   (needs fontTools: pip install fonttools)
"""
import os
import sys
import urllib.parse
import urllib.request

from fontTools import subset
from fontTools.pens.boundsPen import BoundsPen
from fontTools.ttLib import TTFont
from fontTools.ttLib.scaleUpem import scale_upem
from fontTools.varLib import instancer

BASE = "https://raw.githubusercontent.com/google/fonts/main/ofl"
WEIGHTS = {"regular": 400, "bold": 700}

# resource prefix: (google/fonts dir, variable file or None, {weight: static file})
FAMILIES = {
    "jetbrains_mono": ("jetbrainsmono", "JetBrainsMono[wght].ttf", None),
    "fira_code": ("firacode", "FiraCode[wght].ttf", None),
    "cascadia_code": ("cascadiacode", "CascadiaCode[wght].ttf", None),
    "source_code_pro": ("sourcecodepro", "SourceCodePro[wght].ttf", None),
    "geist_mono": ("geistmono", "GeistMono[wght].ttf", None),
    "red_hat_mono": ("redhatmono", "RedHatMono[wght].ttf", None),
    "victor_mono": ("victormono", "VictorMono[wght].ttf", None),
    "inconsolata": ("inconsolata", "Inconsolata[wdth,wght].ttf", None),
    "mplus_1_code": ("mplus1code", "MPLUS1Code[wght].ttf", None),
    "ibm_plex_mono": ("ibmplexmono", None, {"regular": "IBMPlexMono-Regular.ttf", "bold": "IBMPlexMono-Bold.ttf"}),
    "space_mono": ("spacemono", None, {"regular": "SpaceMono-Regular.ttf", "bold": "SpaceMono-Bold.ttf"}),
    "dm_mono": ("dmmono", None, {"regular": "DMMono-Regular.ttf", "bold": "DMMono-Medium.ttf"}),
    "share_tech_mono": ("sharetechmono", None, {"regular": "ShareTechMono-Regular.ttf"}),
    "vt323": ("vt323", None, {"regular": "VT323-Regular.ttf"}),
}

# Scaled so their capitals stand as tall as the others', so switching theme doesn't change the text size.
SMALL = {"vt323", "share_tech_mono"}
CAP_HEIGHT = 0.70

UNICODES = (
    list(range(0x20, 0x7F)) + list(range(0xA0, 0x180))           # ASCII, Latin-1, Latin Extended-A
    + list(range(0x2010, 0x2028)) + list(range(0x2030, 0x203B))  # dashes, quotes, bullets
    + [0x20AC, 0x2122, 0x2212, 0x2248, 0x2260, 0x2264, 0x2265]   # € ™ − ≈ ≠ ≤ ≥
    + list(range(0x2190, 0x219A))                                # arrows
    + list(range(0x2500, 0x2600))                                # box drawing, blocks, geometric shapes
    + [0x2713, 0x2717, 0x276F]                                   # ✓ ✗ ❯
    + list(range(0xE0A0, 0xE0A3)) + list(range(0xE0B0, 0xE0B4))  # Powerline
)

cache = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), ".cache", "fonts")
out_dir = "app/src/main/res/font"
lic_dir = "app/src/main/assets/licenses/fonts"
for d in (cache, out_dir, lic_dir):
    os.makedirs(d, exist_ok=True)


def fetch(path):
    local = os.path.join(cache, path.replace("/", "__"))
    if not os.path.exists(local):
        with urllib.request.urlopen(f"{BASE}/{urllib.parse.quote(path)}", timeout=60) as r:
            data = r.read()
        with open(local, "wb") as f:
            f.write(data)
    return local


def save_subset(font, dest):
    opts = subset.Options()
    opts.notdef_outline = True
    opts.hinting = False
    # No ligatures: in a terminal "->" and "!=" must stay the characters that were typed.
    opts.layout_features = [f for f in opts.layout_features if f not in ("liga", "clig", "calt", "dlig")]
    sub = subset.Subsetter(opts)
    sub.populate(unicodes=UNICODES)
    sub.subset(font)
    font.save(dest)


def size_factor(font):
    glyphs, pen = font.getGlyphSet(), None
    pen = BoundsPen(glyphs)
    glyphs[font.getBestCmap()[ord("H")]].draw(pen)
    return CAP_HEIGHT / (pen.bounds[3] / font["head"].unitsPerEm)


def enlarge(font, factor):
    upem = font["head"].unitsPerEm
    scale_upem(font, round(upem * factor))
    font["head"].unitsPerEm = upem


total = 0
for prefix, (folder, variable, statics) in FAMILIES.items():
    with open(fetch(f"{folder}/OFL.txt"), encoding="utf-8") as src:
        text = src.read()
    with open(f"{lic_dir}/{prefix}.txt", "w", encoding="utf-8") as dst:
        dst.write("\n".join(line.rstrip() for line in text.splitlines()) + "\n")
    for wname, wvalue in WEIGHTS.items():
        if statics is not None and wname not in statics:
            continue  # single-weight family
        if variable:
            font = TTFont(fetch(f"{folder}/{variable}"))
            pin = {a.axisTag: a.defaultValue for a in font["fvar"].axes}
            wght = next(a for a in font["fvar"].axes if a.axisTag == "wght")
            pin["wght"] = max(wght.minValue, min(wght.maxValue, wvalue))
            font = instancer.instantiateVariableFont(font, pin, updateFontNames=False)
        else:
            font = TTFont(fetch(f"{folder}/{statics[wname]}"))
        if prefix in SMALL:
            enlarge(font, size_factor(font))
        dest = f"{out_dir}/{prefix}_{wname}.ttf"
        save_subset(font, dest)
        cmap = font.getBestCmap()
        widths = {font["hmtx"][cmap[ord(c)]][0] for c in "iWm0 å"}
        assert len(widths) == 1, f"{prefix} isn't monospaced: {widths}"
        total += os.path.getsize(dest)
    print(f"{prefix}: ok, box drawing {'yes' if 0x2502 in cmap else 'no'}, powerline {'yes' if 0xE0B0 in cmap else 'no'}")
print(f"{len(FAMILIES)} families, {total // 1024} KB -> {out_dir}")
