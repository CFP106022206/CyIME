"""Redraw of the user's CyIME Mod icon sketch as clean vector paths.

Coordinates are in the sketch's 1254 x 1254 space. Writes icon.svg (for preview) and
paths.json (path data + gradients, later turned into Android vector drawables).
"""
import json
import math
import re
import sys

OUT = sys.argv[1]


def rounded(points, radii):
    """Closed polygon with each corner rounded by a quadratic curve that starts r away along both edges."""
    n = len(points)
    if isinstance(radii, (int, float)):
        radii = [radii] * n
    segs = []
    for i in range(n):
        p0, p1, p2 = points[i - 1], points[i], points[(i + 1) % n]
        r = radii[i]

        def toward(a, b, d):
            dx, dy = b[0] - a[0], b[1] - a[1]
            length = math.hypot(dx, dy)
            d = min(d, length / 2)
            return (a[0] + dx / length * d, a[1] + dy / length * d)

        a = toward(p1, p0, r)
        b = toward(p1, p2, r)
        segs.append((a, p1, b))
    d = "M%.1f,%.1f" % segs[0][2]
    for i in range(1, n + 1):
        a, c, b = segs[i % n]
        d += " L%.1f,%.1f Q%.1f,%.1f %.1f,%.1f" % (a[0], a[1], c[0], c[1], b[0], b[1])
    return d + " Z"


shapes = []


def shape(name, d, stops, start, end):
    shapes.append({"name": name, "d": d, "stops": stops, "start": start, "end": end})


# Ribbon, upper left: "/" sides at 45 degrees, flat top and bottom; its right end tucks under the top triangle.
# The bottom-left corner curls down into a small tail.
ribbon_ul = (
    "M300,418 L600,418 Q628,418 645,401 L830,216 Q842,204 825,204 L430,204 Q405,204 388,221 "
    "L205,404 Q170,440 190,470 Q200,486 214,492 Q222,494 221,482 Q218,452 238,433 Q256,418 300,418 Z"
)
shape("ribbon_ul", ribbon_ul, [("#3BF2D0", 0), ("#1FD8B6", 0.45), ("#03201E", 1)], (230, 330), (640, 330))

# Ribbon, lower right: the same ribbon turned half a turn, tail curling up at the right.
ribbon_lr = (
    "M906,836 L606,836 Q578,836 561,853 L388,1026 Q376,1038 393,1038 L760,1038 Q785,1038 802,1021 "
    "L985,838 Q1012,808 996,786 Q986,772 973,770 Q964,770 965,782 Q964,806 946,822 Q930,836 906,836 Z"
)
shape("ribbon_lr", ribbon_lr, [("#03201E", 0), ("#19D6B3", 0.55), ("#4AF5D6", 1)], (590, 930), (1000, 930))

# Ribbon, lower left: tucked under the left triangle at the top, vertical right side.
ribbon_ll = "M150,690 L362,690 L362,958 Q362,1016 318,1003 Q300,996 288,984 L120,820 Z"
shape("ribbon_ll", ribbon_ll, [("#02201D", 0), ("#0BAE95", 0.5), ("#16DDB8", 1)], (230, 760), (360, 980))

# Parallelogram, right: two vertical sides and two 45-degree sides.
para_r = rounded([(833, 362), (1112, 641), (1112, 877), (833, 598)], [55, 45, 55, 45])
shape("para_r", para_r, [("#36F4D2", 0), ("#0FCFAE", 0.6), ("#1AE3BF", 1)], (860, 400), (1090, 840))

# Triangles (light): top points down, left points right, bottom points up.
tri_top = rounded([(445, 148), (872, 148), (697, 432)], [42, 50, 38])
shape("tri_top", tri_top, [("#E9FFFA", 0), ("#B5F6E8", 0.5), ("#8AEBD7", 1)], (840, 160), (600, 420))

tri_left = rounded([(96, 476), (360, 690), (176, 868), (96, 790)], [48, 34, 30, 70])
shape("tri_left", tri_left, [("#E6FFF9", 0), ("#A7F4E4", 0.55), ("#6FE4CD", 1)], (110, 520), (330, 820))

tri_bottom = rounded([(526, 822), (762, 1106), (340, 1106)], [38, 46, 42])
shape("tri_bottom", tri_bottom, [("#EEFFFB", 0), ("#A9F3E3", 0.5), ("#5FE0C7", 1)], (380, 1090), (740, 980))

# The sketch's pattern sits left of centre (the wide ribbons on the left carry most of its weight):
# move everything right by DX (and up by DY) so it looks centred on the card.
DX, DY = 35, -8


def moved(d):
    return re.sub(r"(-?\d+(?:\.\d+)?),(-?\d+(?:\.\d+)?)",
                  lambda m: "%.1f,%.1f" % (float(m.group(1)) + DX, float(m.group(2)) + DY), d)


for s in shapes:
    s["d"] = moved(s["d"])
    s["start"] = (s["start"][0] + DX, s["start"][1] + DY)
    s["end"] = (s["end"][0] + DX, s["end"][1] + DY)

ORDER = ["ribbon_ul", "ribbon_lr", "ribbon_ll", "para_r", "tri_top", "tri_left", "tri_bottom"]
shapes.sort(key=lambda s: ORDER.index(s["name"]))

# Background: split by a vertical line one third from the right (x = SPLIT), dark left, light right.
SPLIT = 836
BG = {"stops": [("#1A1E2A", 0), ("#0A0C12", 0.5), ("#040507", 1)], "start": (0, 0), "end": (900, 900)}
BG_LIGHT = {"stops": [("#F9FAFD", 0), ("#EDEFF4", 0.6), ("#E3E6EE", 1)], "start": (SPLIT, 0), "end": (1254, 1254)}

svg = ['<svg xmlns="http://www.w3.org/2000/svg" width="1254" height="1254" viewBox="0 0 1254 1254"><defs>']


def grad(gid, g):
    s = '<linearGradient id="%s" gradientUnits="userSpaceOnUse" x1="%d" y1="%d" x2="%d" y2="%d">' % (
        gid, g["start"][0], g["start"][1], g["end"][0], g["end"][1])
    for color, offset in g["stops"]:
        s += '<stop offset="%s" stop-color="%s"/>' % (offset, color)
    return s + "</linearGradient>"


svg.append(grad("bg", BG))
svg.append(grad("bg_light", BG_LIGHT))
svg.append('<clipPath id="card"><rect width="1254" height="1254" rx="250"/></clipPath>')
for s in shapes:
    svg.append(grad("g_" + s["name"], s))
svg.append("</defs>")
svg.append('<rect width="1254" height="1254" rx="250" fill="url(#bg)"/>')
svg.append('<rect clip-path="url(#card)" fill="url(#bg_light)" x="%d" width="%d" height="1254"/>' % (SPLIT, 1254 - SPLIT))
for s in shapes:
    svg.append('<path d="%s" fill="url(#g_%s)"/>' % (s["d"], s["name"]))
svg.append("</svg>")
open(OUT + "/icon.svg", "w").write("\n".join(svg))
json.dump({"bg": BG, "bg_light": BG_LIGHT, "split": SPLIT, "shapes": shapes}, open(OUT + "/paths.json", "w"), indent=1)
print("ok")
