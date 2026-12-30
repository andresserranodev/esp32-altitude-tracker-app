#!/usr/bin/env python3
"""Builds the AT-Buddy icon for Android and iPhone from the shapes below.

A big peak and a small one that walk together along a road, in mountain boots: a
friend on your climbs. Needs Google Chrome and sips (macOS) to draw the PNG files.
    python3 design/icon/build_icon.py
"""
import math
import re
import subprocess
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "Altitudtracker/androidApp/src/main/res"
IOS = ROOT / "Altitudtracker/iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/app-icon-1024.png"
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
SIZES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}


def dot(x, y, r):
    return f"M{x - r:g},{y}a{r},{r} 0,1 0,{2 * r:g} 0a{r},{r} 0,1 0,{-2 * r:g} 0z"


def move(path, x, y, scale, degrees):
    """Places a path that uses only absolute "x,y" points."""
    cos, sin = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))

    def point(match):
        u, v = float(match[1]) * scale, float(match[2]) * scale
        return f"{x + u * cos - v * sin:.2f},{y + u * sin + v * cos:.2f}"

    return re.sub(r"(-?[\d.]+),(-?[\d.]+)", point, path)


# Android canvas of 108 x 108: launchers show the central 72 and may cut it to a circle.
SKY, NIGHT, AMBER, WHITE = "#1B5E7A", "#003548", "#F8BA7A", "#FFFFFF"
RED, CREAM = "#D9532C", "#FFEEE0"
GROUND = "M0,77.5Q28,74.5 54,76T108,75V108H0z"
ROAD = "M21,85L27,84.8M34,84.6L40,84.4M47,84.4L53,84.6M60,84.8L66,84.8M73,84.6L79,84.3"  # center line

# Shapes are (path, fill, stroke, stroke width).


def boot(x, y, scale, degrees, one_color):
    def at(path):
        return move(path, x, y, scale, degrees)

    upper = at("M-3.2,0L3.2,0L3.4,3.6Q8.6,4.2 8.8,8.6L-3.6,8.6z")
    sole = at("M-4,8.2L9.4,8.2L9.4,10.8L2.4,10.8L1.6,9.9L0,9.9L-0.4,10.8L-4,10.8z")
    if one_color:
        return [(upper, WHITE, None, 0), (sole, WHITE, None, 0)]
    return [
        (upper, RED, None, 0),
        (sole, CREAM, None, 0),
        (at("M-3.4,0L3.4,0"), None, CREAM, round(2 * scale, 2)),
        (at("M1.2,3.2L3.6,2.8M2,5.4L4.8,4.4"), None, CREAM, round(0.9 * scale, 2)),  # laces
    ]


def buddy(x, y, scale, body, legs, ink, one_color=False):
    """A smiling peak that walks. (x, y) is the middle of its base."""

    def at(path):
        return move(path, x, y, scale, 3)  # leans into the walk

    shapes = []
    for hip, ankle, foot in (("-8,-3", "-12.5,4.5", 24), ("8,-3", "12,5.2", -9)):  # pushing off, stepping ahead
        shapes.append((at(f"M{hip}L{ankle}"), None, legs, round(5 * scale, 2)))
        ankle_x, ankle_y = map(float, at(ankle).split(","))
        shapes += boot(ankle_x, ankle_y, scale * 1.05, foot, one_color)
    peak = at("M-5,-38Q0,-46 5,-38L23.5,-6Q27,0 20,0L-20,0Q-27,0 -23.5,-6z")
    shapes.append((peak, None, WHITE, 2) if one_color else (peak, body, None, 0))
    snow = "M-5,-38Q0,-46 5,-38L12.5,-25Q9,-21 5.5,-24.5Q2,-27.5 -1.5,-24Q-5,-20.5 -8,-24Q-10.5,-26.5 -12.5,-25z"
    shapes.append((at(snow), WHITE, None, 0))
    for eye in ("-4,-15.5", "8.5,-15.5"):
        eye_x, eye_y = map(float, at(eye).split(","))
        shapes.append((dot(eye_x, eye_y, round(2.5 * scale, 2)), ink, None, 0))
    shapes.append((at("M-2.8,-9.6Q2.3,-4 7.4,-9.6"), None, ink, round(2.5 * scale, 2)))
    return shapes


ART = [
    (dot(68, 36, 6.5), AMBER, None, 0),
    (GROUND, NIGHT, None, 0),
    (ROAD, None, AMBER, 1.5),
    *buddy(41.5, 65.8, 0.8, "#94CEEE", "#5FA8CC", NIGHT),
    *buddy(68.7, 71.2, 0.49, AMBER, "#DD9550", "#492900"),
]
# One color for the themed icons of Android 13 and later: a single peak, to stay clear.
MONOCHROME = buddy(52, 65.8, 0.8, WHITE, WHITE, WHITE, one_color=True)


def svg(shapes, view="0 0 108 108", clip=""):
    paths = "".join(
        f'<path d="{d}" fill="{fill or "none"}"'
        + (f' stroke="{stroke}" stroke-width="{width}" stroke-linecap="round" stroke-linejoin="round"' if stroke else "")
        + "/>"
        for d, fill, stroke, width in shapes
    )
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{view}">{clip}'
        f'<g clip-path="{"url(#c)" if clip else "none"}"><rect width="108" height="108" fill="{SKY}"/>{paths}</g></svg>\n'
    )


def vector(shapes):
    paths = "".join(
        f'    <path\n        android:pathData="{d}"'
        + (f'\n        android:fillColor="{fill}"' if fill else "")
        + (
            f'\n        android:strokeColor="{stroke}"\n        android:strokeWidth="{width}"'
            '\n        android:strokeLineCap="round"\n        android:strokeLineJoin="round"'
            if stroke
            else ""
        )
        + " />\n"
        for d, fill, stroke, width in shapes
    )
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n<!-- Made by design/icon/build_icon.py -->\n'
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n    android:width="108dp"\n'
        '    android:height="108dp"\n    android:viewportWidth="108"\n    android:viewportHeight="108">\n'
        f"{paths}</vector>\n"
    )


def png(image, size, out):
    """Draws at 1024 and reduces, because Chrome does not open very small windows."""
    with tempfile.TemporaryDirectory() as folder:
        page, big = Path(folder, "icon.html"), Path(folder, "icon.png")
        page.write_text(f"<style>body{{margin:0}}svg{{display:block;width:1024px;height:1024px}}</style>{image}")
        subprocess.run(
            [CHROME, "--headless", "--hide-scrollbars", "--window-size=1024,1024", "--force-device-scale-factor=1",
             "--default-background-color=00000000", f"--user-data-dir={folder}/profile",
             f"--screenshot={big}", page.as_uri()],
            check=True, capture_output=True, timeout=60,
        )
        subprocess.run(["sips", "-z", str(size), str(size), str(big), "--out", str(out)], check=True, capture_output=True)


def main():
    square = "18 18 72 72"
    old_square = '<clipPath id="c"><rect x="21" y="21" width="66" height="66" rx="14"/></clipPath>'
    circle = '<clipPath id="c"><circle cx="54" cy="54" r="34"/></clipPath>'
    Path(__file__).with_name("icon.svg").write_text(svg(ART, square))
    (RES / "drawable/ic_launcher_background.xml").write_text(vector([("M0,0h108v108h-108z", SKY, None, 0)]))
    (RES / "drawable-v24/ic_launcher_foreground.xml").write_text(vector(ART))
    (RES / "drawable/ic_launcher_monochrome.xml").write_text(vector(MONOCHROME))
    png(svg(ART, square), 1024, IOS)
    for density, size in SIZES.items():
        png(svg(ART, square, old_square), size, RES / f"mipmap-{density}/ic_launcher.png")
        png(svg(ART, square, circle), size, RES / f"mipmap-{density}/ic_launcher_round.png")


if __name__ == "__main__":
    main()
