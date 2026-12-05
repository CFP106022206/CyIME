"""Turn paths.json (1254 sketch space) into adaptive-icon vector drawables.

The sketch's full 1254 px square is the icon's visible 72 dp; the adaptive canvas is 108 dp,
so the viewport is 1254 * 108 / 72 = 1881 and every coordinate shifts by (1881 - 1254) / 2.
"""
import json
import re
import sys

src, out = sys.argv[1], sys.argv[2]
data = json.load(open(src))
VIEW = 1881
OFF = (VIEW - 1254) / 2


def shift(d):
    nums = re.findall(r"-?\d+(?:\.\d+)?", d)
    it = iter(nums)
    def repl(m):
        return m.group(0)
    # All commands are absolute and every number belongs to an x,y pair.
    tokens = re.findall(r"[MLQZ]|-?\d+(?:\.\d+)?", d)
    res, pair = [], []
    for t in tokens:
        if t in "MLQZ":
            res.append(t)
        else:
            pair.append(float(t))
            if len(pair) == 2:
                res.append("%.1f,%.1f" % (pair[0] + OFF, pair[1] + OFF))
                pair = []
    return " ".join(res)


def argb(hex_rgb):
    return "#FF" + hex_rgb.lstrip("#").upper()


HEAD = ('<?xml version="1.0" encoding="utf-8"?>\n'
        '<!-- fork（ios-look）：CyIME Mod 图标，按用户草图重绘（.github/fork/release，只进 fork 的 release 包）。 -->\n')

fg = [HEAD, '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
      '    xmlns:aapt="http://schemas.android.com/aapt"\n'
      '    android:width="108dp" android:height="108dp"\n'
      '    android:viewportWidth="%d" android:viewportHeight="%d">\n' % (VIEW, VIEW)]
mono = [HEAD, '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        '    android:width="108dp" android:height="108dp"\n'
        '    android:viewportWidth="%d" android:viewportHeight="%d">\n' % (VIEW, VIEW)]
for s in data["shapes"]:
    d = shift(s["d"])
    (x1, y1), (x2, y2) = s["start"], s["end"]
    fg.append('    <!-- %s -->\n    <path android:pathData="%s">\n' % (s["name"], d))
    fg.append('        <aapt:attr name="android:fillColor">\n'
              '            <gradient android:type="linear" android:startX="%.1f" android:startY="%.1f" '
              'android:endX="%.1f" android:endY="%.1f">\n' % (x1 + OFF, y1 + OFF, x2 + OFF, y2 + OFF))
    for color, offset in s["stops"]:
        fg.append('                <item android:offset="%s" android:color="%s" />\n' % (offset, argb(color)))
    fg.append('            </gradient>\n        </aapt:attr>\n    </path>\n')
    mono.append('    <path android:fillColor="#FFFFFFFF" android:pathData="%s" />\n' % d)
fg.append("</vector>\n")
mono.append("</vector>\n")

# Background is drawn in a 108 viewport: sketch coordinate v maps to v * 72 / 1254 + 18.
def dp(v):
    return v * 72 / 1254 + 18


def bg_path(path, g):
    (x1, y1), (x2, y2) = g["start"], g["end"]
    out = ['    <path android:pathData="%s">\n' % path,
           '        <aapt:attr name="android:fillColor">\n'
           '            <gradient android:type="linear" android:startX="%.2f" android:startY="%.2f" '
           'android:endX="%.2f" android:endY="%.2f">\n' % (dp(x1), dp(y1), dp(x2), dp(y2))]
    for color, offset in g["stops"]:
        out.append('                <item android:offset="%s" android:color="%s" />\n' % (offset, argb(color)))
    out.append('            </gradient>\n        </aapt:attr>\n    </path>\n')
    return out


# Light half: everything with x + y >= split (in 108 space the line keeps its 45 degrees).
s = data["split"] * 72 / 1254 + 36
bgx = [HEAD, '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
       '    xmlns:aapt="http://schemas.android.com/aapt"\n'
       '    android:width="108dp" android:height="108dp"\n'
       '    android:viewportWidth="108" android:viewportHeight="108">\n']
bgx += bg_path("M0,0 L108,0 L108,108 L0,108 Z", data["bg"])
bgx += bg_path("M108,%.2f L108,108 L%.2f,108 Z" % (s - 108, s - 108), data["bg_light"])
bgx.append('</vector>\n')

open(out + "/drawable/cyime_mod_icon_foreground.xml", "w").write("".join(fg))
open(out + "/drawable/cyime_mod_icon_monochrome.xml", "w").write("".join(mono))
open(out + "/drawable/cyime_mod_icon_background.xml", "w").write("".join(bgx))
print("ok")
