#!/usr/bin/env python3
"""云境群岛应用图标：生成三层矢量源稿，渲染 PNG 图层并合成预览。

色彩与造型取自已实现的三章美术：星海夜空、晨庭象牙白金环浮岛与玉青盘、
灯节暮色暖云与孔明灯，以及瓷白尖帽旅者与四色方块烟花。
"""
from __future__ import annotations

import math
import random
import subprocess
import sys
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent
SVG_DIR = ROOT / "svg"
LAYER_DIR = ROOT / "layers"
PREVIEW_DIR = ROOT / "preview"
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
W = H = 1024
CX = 512


# ---------------------------------------------------------------- 通用工具

def sparkle_path(cx: float, cy: float, s: float) -> str:
    k = s * 0.14
    return (
        f"M {cx} {cy - s} Q {cx + k:.1f} {cy - k:.1f} {cx + s} {cy} "
        f"Q {cx + k:.1f} {cy + k:.1f} {cx} {cy + s} "
        f"Q {cx - k:.1f} {cy + k:.1f} {cx - s} {cy} "
        f"Q {cx - k:.1f} {cy - k:.1f} {cx} {cy - s} Z"
    )


def sparkle(cx: float, cy: float, s: float, color: str = "#fff3d2", opacity: float = 0.95, halo: bool = True) -> str:
    out = ""
    if halo:
        out += f'<circle cx="{cx}" cy="{cy}" r="{s * 2.9:.1f}" fill="url(#starGlow)" opacity="{opacity}"/>'
    out += f'<path d="{sparkle_path(cx, cy, s)}" fill="{color}" opacity="{opacity}"/>'
    return out


def svg_doc(body: str, defs: str) -> str:
    return (
        '<svg xmlns="http://www.w3.org/2000/svg" width="1024" height="1024" viewBox="0 0 1024 1024">\n'
        f"{defs}\n{body}\n</svg>\n"
    )


# ---------------------------------------------------------------- 第 0 层：天空星月

BG_DEFS = """<defs>
  <linearGradient id="sky" x1="0.08" y1="0" x2="0.2" y2="1">
    <stop offset="0" stop-color="#0b102c"/>
    <stop offset="0.14" stop-color="#101b40"/>
    <stop offset="0.30" stop-color="#1a2e5c"/>
    <stop offset="0.46" stop-color="#2c4b80"/>
    <stop offset="0.60" stop-color="#4d6ca0"/>
    <stop offset="0.72" stop-color="#8886b4"/>
    <stop offset="0.82" stop-color="#cf96a6"/>
    <stop offset="0.91" stop-color="#f7b497"/>
    <stop offset="1" stop-color="#ffd2a0"/>
  </linearGradient>
  <radialGradient id="nebulaBlue" cx="0.5" cy="0.5" r="0.5">
    <stop offset="0" stop-color="#83a6ff" stop-opacity="0.30"/>
    <stop offset="0.5" stop-color="#8a90f0" stop-opacity="0.10"/>
    <stop offset="1" stop-color="#8a90f0" stop-opacity="0"/>
  </radialGradient>
  <radialGradient id="nebulaRose" cx="0.5" cy="0.5" r="0.5">
    <stop offset="0" stop-color="#ff9fc4" stop-opacity="0.22"/>
    <stop offset="0.55" stop-color="#d599d8" stop-opacity="0.07"/>
    <stop offset="1" stop-color="#d599d8" stop-opacity="0"/>
  </radialGradient>
  <radialGradient id="moonGlow" cx="0.5" cy="0.5" r="0.5">
    <stop offset="0" stop-color="#ffe9ae" stop-opacity="0.62"/>
    <stop offset="0.22" stop-color="#ffdc98" stop-opacity="0.34"/>
    <stop offset="0.55" stop-color="#ffcf92" stop-opacity="0.11"/>
    <stop offset="1" stop-color="#ffcf92" stop-opacity="0"/>
  </radialGradient>
  <radialGradient id="moonColor" cx="0.70" cy="0.28" r="0.88">
    <stop offset="0" stop-color="#fffdf0"/>
    <stop offset="0.45" stop-color="#fff2c4"/>
    <stop offset="0.8" stop-color="#ffdc99"/>
    <stop offset="1" stop-color="#ffc97d"/>
  </radialGradient>
  <radialGradient id="starGlow" cx="0.5" cy="0.5" r="0.5">
    <stop offset="0" stop-color="#fffbe8" stop-opacity="0.5"/>
    <stop offset="0.45" stop-color="#ffecc4" stop-opacity="0.14"/>
    <stop offset="1" stop-color="#ffecc4" stop-opacity="0"/>
  </radialGradient>
  <filter id="nebulaBlur" x="-25%" y="-60%" width="150%" height="220%">
    <feGaussianBlur stdDeviation="24"/>
  </filter>
  <mask id="moonMask" maskUnits="userSpaceOnUse" x="590" y="150" width="275" height="275">
    <circle cx="720" cy="282" r="116" fill="#ffffff"/>
    <circle cx="676" cy="314" r="106" fill="#000000"/>
  </mask>
</defs>"""

MOON_X, MOON_Y = 720, 282


def build_background() -> str:
    rng = random.Random(20261217)
    parts = ['<rect width="1024" height="1024" fill="url(#sky)"/>']
    # 星云与银河微光
    parts.append(
        '<g filter="url(#nebulaBlur)">'
        '<ellipse cx="452" cy="330" rx="540" ry="150" fill="url(#nebulaBlue)" transform="rotate(-17 452 330)"/>'
        '<ellipse cx="610" cy="392" rx="400" ry="112" fill="url(#nebulaRose)" transform="rotate(-15 610 392)"/>'
        "</g>"
    )
    # 月晕与月牙
    parts.append(f'<circle cx="{MOON_X}" cy="{MOON_Y}" r="330" fill="url(#moonGlow)"/>')
    parts.append(f'<circle cx="{MOON_X}" cy="{MOON_Y}" r="160" fill="url(#moonGlow)" opacity="0.7"/>')
    parts.append(
        f'<g mask="url(#moonMask)">'
        f'<circle cx="{MOON_X}" cy="{MOON_Y}" r="116" fill="url(#moonColor)"/>'
        '<circle cx="786" cy="230" r="21" fill="#f4b56b" opacity="0.16"/>'
        '<circle cx="748" cy="332" r="11" fill="#f4b56b" opacity="0.14"/>'
        '<circle cx="806" cy="300" r="8" fill="#f4b56b" opacity="0.12"/>'
        "</g>"
    )
    # 星点
    palette = ["#ffffff", "#ffffff", "#ffffff", "#eef4ff", "#d4e8ff", "#fff1d2", "#c4f1ea", "#ffdcd8"]
    stars = []
    count = 0
    while count < 132:
        x = rng.uniform(12, 1012)
        y = 18 + 630 * (rng.random() ** 1.5)
        if math.hypot(x - MOON_X, y - MOON_Y) < 162:
            continue
        t = rng.random()
        if t < 0.68:
            r = rng.uniform(0.9, 1.9)
        elif t < 0.93:
            r = rng.uniform(2.0, 3.0)
        else:
            r = rng.uniform(3.1, 4.3)
        fade = min(1.0, max(0.28, 1.0 - max(0.0, y - 360) / 500))
        op = rng.uniform(0.42, 0.95) * fade
        color = rng.choice(palette)
        stars.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="{r:.2f}" fill="{color}" opacity="{op:.2f}"/>')
        count += 1
    parts.append("<g>" + "".join(stars) + "</g>")
    # 十字星芒
    for sx, sy, ss, sc, so in [
        (190, 198, 12, "#fff3d2", 0.95),
        (332, 100, 8, "#ffffff", 0.9),
        (96, 388, 8, "#c4f1ea", 0.85),
        (846, 190, 11, "#fff6de", 0.95),
        (920, 420, 8, "#d4e8ff", 0.85),
        (272, 292, 6, "#ffe0d6", 0.8),
        (944, 312, 5.5, "#fff3d2", 0.75),
        (92, 232, 5, "#ffffff", 0.7),
        (420, 150, 5, "#fff1d2", 0.7),
        (768, 118, 4.5, "#fff1d2", 0.7),
    ]:
        parts.append(sparkle(sx, sy, ss, sc, so))
    return svg_doc("\n".join(parts), BG_DEFS)


# ---------------------------------------------------------------- 第 1 层：云海远景

MID_DEFS = """<defs>
  <linearGradient id="cloudFar" gradientUnits="userSpaceOnUse" x1="0" y1="716" x2="0" y2="986">
    <stop offset="0" stop-color="#ffe9cf"/>
    <stop offset="0.14" stop-color="#ffd0b4"/>
    <stop offset="0.38" stop-color="#f6b0ac"/>
    <stop offset="0.68" stop-color="#e39aad"/>
    <stop offset="1" stop-color="#cb8aab"/>
  </linearGradient>
  <linearGradient id="cloudMid" gradientUnits="userSpaceOnUse" x1="0" y1="776" x2="0" y2="1024">
    <stop offset="0" stop-color="#f6bcb0"/>
    <stop offset="0.18" stop-color="#e8a3ac"/>
    <stop offset="0.48" stop-color="#cf8fae"/>
    <stop offset="0.78" stop-color="#b07fa9"/>
    <stop offset="1" stop-color="#9674a6"/>
  </linearGradient>
  <linearGradient id="cloudNear" gradientUnits="userSpaceOnUse" x1="0" y1="846" x2="0" y2="1024">
    <stop offset="0" stop-color="#d39ab5"/>
    <stop offset="0.22" stop-color="#b589b0"/>
    <stop offset="0.55" stop-color="#9176aa"/>
    <stop offset="0.80" stop-color="#7469a4"/>
    <stop offset="1" stop-color="#5d5f9b"/>
  </linearGradient>
  <radialGradient id="lampGlow" cx="0.5" cy="0.5" r="0.5">
    <stop offset="0" stop-color="#ffd48a" stop-opacity="0.55"/>
    <stop offset="0.45" stop-color="#ff9f6e" stop-opacity="0.16"/>
    <stop offset="1" stop-color="#ff9f6e" stop-opacity="0"/>
  </radialGradient>
  <linearGradient id="lampBody" x1="0" y1="0" x2="0" y2="1">
    <stop offset="0" stop-color="#ffd590"/>
    <stop offset="0.55" stop-color="#ffb072"/>
    <stop offset="1" stop-color="#ff8f6a"/>
  </linearGradient>
  <radialGradient id="starGlow" cx="0.5" cy="0.5" r="0.5">
    <stop offset="0" stop-color="#fffbe8" stop-opacity="0.5"/>
    <stop offset="0.45" stop-color="#ffecc4" stop-opacity="0.14"/>
    <stop offset="1" stop-color="#ffecc4" stop-opacity="0"/>
  </radialGradient>
  <linearGradient id="farConeA" x1="0" y1="0" x2="0.8" y2="1">
    <stop offset="0" stop-color="#9a8cbd"/>
    <stop offset="0.45" stop-color="#7373ab"/>
    <stop offset="1" stop-color="#4c5a96"/>
  </linearGradient>
  <linearGradient id="farConeB" x1="0" y1="0" x2="0.8" y2="1">
    <stop offset="0" stop-color="#7a83b6"/>
    <stop offset="0.5" stop-color="#5c6aa4"/>
    <stop offset="1" stop-color="#435690"/>
  </linearGradient>
  <linearGradient id="farTower" x1="0" y1="0" x2="1" y2="0.2">
    <stop offset="0" stop-color="#fbe6d0"/>
    <stop offset="0.55" stop-color="#e6c9c4"/>
    <stop offset="1" stop-color="#b9a2c4"/>
  </linearGradient>
  <linearGradient id="farTowerB" x1="0" y1="0" x2="1" y2="0.2">
    <stop offset="0" stop-color="#f1dbe2"/>
    <stop offset="0.55" stop-color="#cdb8d4"/>
    <stop offset="1" stop-color="#a495c2"/>
  </linearGradient>
  <filter id="bankSoft" x="-5%" y="-10%" width="110%" height="120%">
    <feGaussianBlur stdDeviation="1.4"/>
  </filter>
  <filter id="puffBlur" x="-30%" y="-80%" width="160%" height="260%">
    <feGaussianBlur stdDeviation="3.2"/>
  </filter>
</defs>"""


def puff(cx: float, cy: float, w: float, color: str, opacity: float) -> str:
    return (
        f'<g fill="{color}" opacity="{opacity}" filter="url(#puffBlur)">'
        f'<ellipse cx="{cx}" cy="{cy}" rx="{w * 0.5:.1f}" ry="{w * 0.105:.1f}"/>'
        f'<ellipse cx="{cx - w * 0.17:.1f}" cy="{cy - w * 0.062:.1f}" rx="{w * 0.25:.1f}" ry="{w * 0.105:.1f}"/>'
        f'<ellipse cx="{cx + w * 0.19:.1f}" cy="{cy - w * 0.04:.1f}" rx="{w * 0.29:.1f}" ry="{w * 0.1:.1f}"/>'
        f'<ellipse cx="{cx - w * 0.015:.1f}" cy="{cy - w * 0.125:.1f}" rx="{w * 0.21:.1f}" ry="{w * 0.115:.1f}"/>'
        "</g>"
    )


def lantern(x: float, y: float, w: float, h: float, op: float = 1.0) -> str:
    body = (
        f"M {x - w / 2:.1f} {y + h * 0.16:.1f} "
        f"C {x - w / 2:.1f} {y - h * 0.46:.1f} {x - w * 0.3:.1f} {y - h * 0.5:.1f} {x:.1f} {y - h * 0.5:.1f} "
        f"C {x + w * 0.3:.1f} {y - h * 0.5:.1f} {x + w / 2:.1f} {y - h * 0.46:.1f} {x + w / 2:.1f} {y + h * 0.16:.1f} "
        f"C {x + w / 2:.1f} {y + h * 0.4:.1f} {x + w * 0.3:.1f} {y + h * 0.5:.1f} {x + w * 0.2:.1f} {y + h * 0.5:.1f} "
        f"L {x - w * 0.2:.1f} {y + h * 0.5:.1f} "
        f"C {x - w * 0.3:.1f} {y + h * 0.5:.1f} {x - w / 2:.1f} {y + h * 0.4:.1f} {x - w / 2:.1f} {y + h * 0.16:.1f} Z"
    )
    return (
        f'<g opacity="{op}">'
        f'<circle cx="{x}" cy="{y}" r="{w * 2.9:.1f}" fill="url(#lampGlow)"/>'
        f'<path d="{body}" fill="url(#lampBody)"/>'
        f'<ellipse cx="{x}" cy="{y + h * 0.04:.1f}" rx="{w * 0.22:.1f}" ry="{h * 0.25:.1f}" fill="#fff2c4" opacity="0.88"/>'
        "</g>"
    )


def cloud_bank(seed: int, top_range: tuple[float, float], r_range: tuple[float, float], grad_id: str,
               gap: tuple[float, float], blur: str | None = None, opacity: float = 1.0) -> str:
    rng = random.Random(seed)
    shapes = []
    x = -175.0
    while x < W + 190:
        r = rng.uniform(*r_range)
        top = rng.uniform(*top_range)
        shapes.append(f'<circle cx="{x:.1f}" cy="{top + r:.1f}" r="{r:.1f}"/>')
        x += r * rng.uniform(*gap)
    rect_y = top_range[0] + 2 * r_range[0] - 10
    shapes.append(f'<rect x="0" y="{rect_y:.1f}" width="{W}" height="{H - rect_y:.1f}"/>')
    filt = f' filter="url(#{blur})"' if blur else ""
    return f'<g fill="url(#{grad_id})" opacity="{opacity}"{filt}>' + "".join(shapes) + "</g>"


def far_island_a() -> str:
    cx, cy, rx = 186.0, 466.0, 66.0
    ry = rx * 0.31
    out = []
    # 塔身（位于岛顶面）
    tx = 190.0
    out.append(
        f'<path d="M {tx - 9} 469 L {tx - 6.5} 392 L {tx + 6.5} 392 L {tx + 9} 469 Z" fill="url(#farTower)"/>'
        f'<rect x="{tx - 8.6}" y="431" width="17.2" height="3.6" rx="1.4" fill="#f3b362" opacity="0.85"/>'
        f'<rect x="{tx - 2.6}" y="406" width="5.2" height="12" rx="2.6" fill="#ffe7ad"/>'
    )
    # 塔顶金冠与灯
    out.append(
        f'<circle cx="{tx}" cy="382" r="34" fill="url(#lampGlow)"/>'
        f'<ellipse cx="{tx}" cy="392" rx="10.5" ry="5.2" fill="#f3b362"/>'
        f'<circle cx="{tx}" cy="383" r="6.4" fill="#ffd88c"/>'
        f'<circle cx="{tx - 1.6}" cy="381.2" r="2.4" fill="#fff6da" opacity="0.9"/>'
    )
    # 岛体：倒锥、主题色带、顶面
    out.append(
        f'<path d="M {cx - rx} {cy} A {rx} {ry:.1f} 0 0 0 {cx + rx} {cy} '
        f'L {cx + rx * 0.40:.1f} {cy + rx * 1.12:.1f} Q {cx + rx * 0.22:.1f} {cy + rx * 1.4:.1f} {cx} {cy + rx * 1.64:.1f} '
        f'Q {cx - rx * 0.22:.1f} {cy + rx * 1.4:.1f} {cx - rx * 0.40:.1f} {cy + rx * 1.12:.1f} Z" fill="url(#farConeA)"/>'
        f'<path d="M {cx - rx * 0.97:.1f} {cy + 1} A {rx * 0.97:.1f} {ry * 0.97:.1f} 0 0 0 {cx + rx * 0.97:.1f} {cy + 1} '
        f'L {cx + rx * 0.83:.1f} {cy + rx * 0.33:.1f} A {rx * 0.83:.1f} {ry * 0.81:.1f} 0 0 1 {cx - rx * 0.83:.1f} {cy + rx * 0.33:.1f} Z" '
        'fill="#4f8ba6"/>'
        f'<ellipse cx="{cx}" cy="{cy}" rx="{rx}" ry="{ry:.1f}" fill="#f1e3ea"/>'
        f'<ellipse cx="{cx}" cy="{cy}" rx="{rx * 0.80:.1f}" ry="{ry * 0.78:.1f}" fill="none" stroke="#f3c688" stroke-width="2.6" opacity="0.8"/>'
    )
    out.append(sparkle(tx, 381, 6.5, "#fff1c2", 0.8, halo=False))
    return f'<g opacity="0.94">' + "".join(out) + "</g>"


def far_island_b() -> str:
    cx, cy, rx = 868.0, 522.0, 40.0
    ry = rx * 0.31
    tx = 869.0
    out = []
    out.append(
        f'<path d="M {tx - 5.5} 524 L {tx - 4} 482 L {tx + 4} 482 L {tx + 5.5} 524 Z" fill="url(#farTowerB)"/>'
        f'<ellipse cx="{tx}" cy="482" rx="6" ry="3.2" fill="#f3b362" opacity="0.9"/>'
        f'<circle cx="{tx}" cy="478.5" r="18" fill="url(#lampGlow)"/>'
        f'<circle cx="{tx}" cy="478.5" r="3.8" fill="#ffd88c"/>'
    )
    out.append(
        f'<path d="M {cx - rx} {cy} A {rx} {ry:.1f} 0 0 0 {cx + rx} {cy} '
        f'L {cx + rx * 0.40:.1f} {cy + rx * 1.12:.1f} Q {cx + rx * 0.22:.1f} {cy + rx * 1.4:.1f} {cx} {cy + rx * 1.66:.1f} '
        f'Q {cx - rx * 0.22:.1f} {cy + rx * 1.4:.1f} {cx - rx * 0.40:.1f} {cy + rx * 1.12:.1f} Z" fill="url(#farConeB)"/>'
        f'<path d="M {cx - rx * 0.97:.1f} {cy + 1} A {rx * 0.97:.1f} {ry * 0.97:.1f} 0 0 0 {cx + rx * 0.97:.1f} {cy + 1} '
        f'L {cx + rx * 0.83:.1f} {cy + rx * 0.34:.1f} A {rx * 0.83:.1f} {ry * 0.81:.1f} 0 0 1 {cx - rx * 0.83:.1f} {cy + rx * 0.34:.1f} Z" '
        'fill="#4a7fa0"/>'
        f'<ellipse cx="{cx}" cy="{cy}" rx="{rx}" ry="{ry:.1f}" fill="#dcd4e9"/>'
        f'<ellipse cx="{cx}" cy="{cy}" rx="{rx * 0.8:.1f}" ry="{ry * 0.78:.1f}" fill="none" stroke="#eec291" stroke-width="2" opacity="0.75"/>'
    )
    out.append(sparkle(tx, 478.5, 4.4, "#fff1c2", 0.7, halo=False))
    return '<g opacity="0.9">' + "".join(out) + "</g>"


def build_midground() -> str:
    parts = []
    # 高空薄云
    parts.append(puff(150, 246, 190, "#d7cdf1", 0.22))
    parts.append(puff(858, 468, 150, "#ffdfcd", 0.30))
    parts.append(puff(126, 566, 150, "#f7cfd8", 0.16))
    # 孔明灯
    for lx, ly, lw, lh, lo in [
        (862, 384, 16, 22, 0.96),
        (140, 322, 11, 15, 0.86),
        (238, 386, 7, 10, 0.72),
        (898, 450, 7, 10, 0.7),
    ]:
        parts.append(lantern(lx, ly, lw, lh, lo))
    # 霞光云海三层
    parts.append(cloud_bank(311, (716, 784), (70, 165), "cloudFar", (0.46, 0.82), blur="bankSoft", opacity=0.98))
    parts.append(cloud_bank(523, (776, 842), (72, 190), "cloudMid", (0.45, 0.8), opacity=1.0))
    parts.append(cloud_bank(733, (846, 906), (70, 210), "cloudNear", (0.45, 0.8), opacity=1.0))
    # 远处浮岛灯塔
    parts.append(far_island_a())
    parts.append(far_island_b())
    return svg_doc("\n".join(parts), MID_DEFS)


# ---------------------------------------------------------------- 第 2 层：浮岛星门与旅者

FG_DEFS = """<defs>
  <linearGradient id="topFace" x1="0.08" y1="0" x2="0.86" y2="1">
    <stop offset="0" stop-color="#fffef7"/>
    <stop offset="0.42" stop-color="#fff6e2"/>
    <stop offset="1" stop-color="#ffe4c1"/>
  </linearGradient>
  <linearGradient id="ivorySide" x1="0" y1="0" x2="0.92" y2="0.7">
    <stop offset="0" stop-color="#fff7e6"/>
    <stop offset="0.36" stop-color="#f7e2c7"/>
    <stop offset="0.72" stop-color="#e8c8b6"/>
    <stop offset="1" stop-color="#d6b0ae"/>
  </linearGradient>
  <linearGradient id="goldBand" x1="0" y1="0" x2="0.98" y2="0.75">
    <stop offset="0" stop-color="#ffeab0"/>
    <stop offset="0.3" stop-color="#f9c878"/>
    <stop offset="0.64" stop-color="#f0ad5f"/>
    <stop offset="1" stop-color="#d38b4f"/>
  </linearGradient>
  <linearGradient id="tealSide" x1="0" y1="0" x2="0.96" y2="0.8">
    <stop offset="0" stop-color="#96e2cf"/>
    <stop offset="0.3" stop-color="#5cbdb2"/>
    <stop offset="0.64" stop-color="#3a929a"/>
    <stop offset="1" stop-color="#26697f"/>
  </linearGradient>
  <linearGradient id="stoneSide" x1="0" y1="0" x2="0.96" y2="0.85">
    <stop offset="0" stop-color="#fde0c4"/>
    <stop offset="0.34" stop-color="#f0bfa9"/>
    <stop offset="0.7" stop-color="#d59eab"/>
    <stop offset="1" stop-color="#b382a8"/>
  </linearGradient>
  <linearGradient id="stoneLower" x1="0" y1="0" x2="0.96" y2="0.85">
    <stop offset="0" stop-color="#e3b8b8"/>
    <stop offset="0.4" stop-color="#bf96b3"/>
    <stop offset="0.75" stop-color="#977cab"/>
    <stop offset="1" stop-color="#7a6ba4"/>
  </linearGradient>
  <linearGradient id="stonePurple" x1="0" y1="0" x2="0.96" y2="0.85">
    <stop offset="0" stop-color="#a99ac6"/>
    <stop offset="0.42" stop-color="#8680b2"/>
    <stop offset="0.78" stop-color="#6769a2"/>
    <stop offset="1" stop-color="#535a95"/>
  </linearGradient>
  <linearGradient id="stoneDeep" x1="0" y1="0" x2="0.96" y2="0.85">
    <stop offset="0" stop-color="#7f81b4"/>
    <stop offset="0.5" stop-color="#5f67a0"/>
    <stop offset="1" stop-color="#454d89"/>
  </linearGradient>
  <linearGradient id="coneTip" x1="0.1" y1="0" x2="0.9" y2="1">
    <stop offset="0" stop-color="#7277b0"/>
    <stop offset="0.45" stop-color="#545d99"/>
    <stop offset="1" stop-color="#3a4079"/>
  </linearGradient>
  <linearGradient id="goldRing" x1="0" y1="0" x2="0.85" y2="1">
    <stop offset="0" stop-color="#fff2c6"/>
    <stop offset="0.28" stop-color="#ffd88c"/>
    <stop offset="0.55" stop-color="#f5b665"/>
    <stop offset="0.82" stop-color="#e09a54"/>
    <stop offset="1" stop-color="#c57e45"/>
  </linearGradient>
  <linearGradient id="crystalGrad" x1="0.1" y1="0" x2="0.86" y2="1">
    <stop offset="0" stop-color="#fbfffd"/>
    <stop offset="0.25" stop-color="#c8fbf0"/>
    <stop offset="0.55" stop-color="#7ee2d6"/>
    <stop offset="0.82" stop-color="#49bfb9"/>
    <stop offset="1" stop-color="#2fa3a8"/>
  </linearGradient>
  <linearGradient id="colLeft" x1="0" y1="0" x2="1" y2="0.15">
    <stop offset="0" stop-color="#fffdf2"/>
    <stop offset="0.5" stop-color="#ffeed2"/>
    <stop offset="1" stop-color="#e7cab3"/>
  </linearGradient>
  <linearGradient id="colRight" x1="0" y1="0" x2="1" y2="0.15">
    <stop offset="0" stop-color="#fff2dc"/>
    <stop offset="0.5" stop-color="#f0d7bd"/>
    <stop offset="1" stop-color="#d2ab9e"/>
  </linearGradient>
  <linearGradient id="tealBase" x1="0" y1="0" x2="0.4" y2="1">
    <stop offset="0" stop-color="#8adccb"/>
    <stop offset="0.45" stop-color="#4fa9a8"/>
    <stop offset="1" stop-color="#2a7084"/>
  </linearGradient>
  <linearGradient id="coatGrad" x1="0.12" y1="0" x2="0.88" y2="1">
    <stop offset="0" stop-color="#ffffff"/>
    <stop offset="0.4" stop-color="#fffcf0"/>
    <stop offset="0.75" stop-color="#e6f1ef"/>
    <stop offset="1" stop-color="#c4dde3"/>
  </linearGradient>
  <linearGradient id="mantleGrad" x1="0.1" y1="0" x2="0.9" y2="1">
    <stop offset="0" stop-color="#f0fbf7"/>
    <stop offset="0.5" stop-color="#c6dee2"/>
    <stop offset="1" stop-color="#9ecad6"/>
  </linearGradient>
  <linearGradient id="hoodGrad" x1="0.14" y1="0.1" x2="0.9" y2="1">
    <stop offset="0" stop-color="#ffffff"/>
    <stop offset="0.45" stop-color="#f2faf7"/>
    <stop offset="1" stop-color="#cfe4e8"/>
  </linearGradient>
  <linearGradient id="ribbonGrad" x1="0" y1="0" x2="1" y2="0.3">
    <stop offset="0" stop-color="#e8f6f8"/>
    <stop offset="0.55" stop-color="#b6d8e4"/>
    <stop offset="1" stop-color="#8ec0d4"/>
  </linearGradient>
  <linearGradient id="badgeGrad" x1="0" y1="0" x2="1" y2="1">
    <stop offset="0" stop-color="#ffe9a8"/>
    <stop offset="0.5" stop-color="#f3b362"/>
    <stop offset="1" stop-color="#d88f4e"/>
  </linearGradient>
  <radialGradient id="haloGlow" cx="0.5" cy="0.5" r="0.5">
    <stop offset="0" stop-color="#ffe8b0" stop-opacity="0.5"/>
    <stop offset="0.32" stop-color="#ffd692" stop-opacity="0.24"/>
    <stop offset="0.68" stop-color="#ffbf8f" stop-opacity="0.07"/>
    <stop offset="1" stop-color="#ffbf8f" stop-opacity="0"/>
  </radialGradient>
  <radialGradient id="ringGlow" cx="0.5" cy="0.5" r="0.5">
    <stop offset="0" stop-color="#fff4cf" stop-opacity="0.55"/>
    <stop offset="0.5" stop-color="#ffd58c" stop-opacity="0.2"/>
    <stop offset="1" stop-color="#ffd58c" stop-opacity="0"/>
  </radialGradient>
  <radialGradient id="portalFill" cx="0.5" cy="0.5" r="0.5">
    <stop offset="0" stop-color="#f3fffb" stop-opacity="0.62"/>
    <stop offset="0.45" stop-color="#a4eee1" stop-opacity="0.26"/>
    <stop offset="0.85" stop-color="#ffd98c" stop-opacity="0.07"/>
    <stop offset="1" stop-color="#ffd98c" stop-opacity="0"/>
  </radialGradient>
  <radialGradient id="crystalGlow" cx="0.5" cy="0.5" r="0.5">
    <stop offset="0" stop-color="#ffffff" stop-opacity="0.95"/>
    <stop offset="0.22" stop-color="#d5fff6" stop-opacity="0.62"/>
    <stop offset="0.55" stop-color="#9feede" stop-opacity="0.22"/>
    <stop offset="1" stop-color="#9feede" stop-opacity="0"/>
  </radialGradient>
  <radialGradient id="doorLight" cx="0.5" cy="0.5" r="0.5">
    <stop offset="0" stop-color="#fff3c8" stop-opacity="0.8"/>
    <stop offset="0.45" stop-color="#ffd890" stop-opacity="0.35"/>
    <stop offset="1" stop-color="#ffd890" stop-opacity="0"/>
  </radialGradient>
  <radialGradient id="badgeGlow" cx="0.5" cy="0.5" r="0.5">
    <stop offset="0" stop-color="#ffe2a0" stop-opacity="0.55"/>
    <stop offset="1" stop-color="#ffe2a0" stop-opacity="0"/>
  </radialGradient>
  <radialGradient id="starGlow" cx="0.5" cy="0.5" r="0.5">
    <stop offset="0" stop-color="#fffbe8" stop-opacity="0.5"/>
    <stop offset="0.45" stop-color="#ffecc4" stop-opacity="0.14"/>
    <stop offset="1" stop-color="#ffecc4" stop-opacity="0"/>
  </radialGradient>
  <radialGradient id="mistGlow" cx="0.5" cy="0.5" r="0.5">
    <stop offset="0" stop-color="#ffe6f0" stop-opacity="0.34"/>
    <stop offset="1" stop-color="#ffe6f0" stop-opacity="0"/>
  </radialGradient>
  <filter id="blur2" x="-40%" y="-120%" width="180%" height="340%">
    <feGaussianBlur stdDeviation="2.4"/>
  </filter>
  <filter id="blur6" x="-25%" y="-160%" width="150%" height="420%">
    <feGaussianBlur stdDeviation="6"/>
  </filter>
  <filter id="figureShadow" x="-45%" y="-25%" width="190%" height="160%">
    <feDropShadow dx="0" dy="4" stdDeviation="5" flood-color="#16254f" flood-opacity="0.32"/>
  </filter>
</defs>"""


def band(ty: float, trx: float, try_: float, by: float, brx: float, bry: float, fill: str,
         hi: bool = True, hi_op: float = 0.42) -> str:
    d = (
        f"M {CX - trx} {ty} A {trx} {try_} 0 0 0 {CX + trx} {ty} "
        f"L {CX + brx} {by} A {brx} {bry} 0 0 1 {CX - brx} {by} Z"
    )
    out = f'<path d="{d}" fill="url(#{fill})"/>'
    if hi:
        hi_d = f"M {CX - trx + 3} {ty + 2.4} A {trx - 3} {try_} 0 0 0 {CX + trx - 3} {ty + 2.4}"
        out += f'<path d="{hi_d}" fill="none" stroke="#fff9e8" stroke-opacity="{hi_op}" stroke-width="2.2"/>'
    return out


def island_stack() -> str:
    out = []
    # 悬浮核心微光与锥尖金饰
    out.append('<circle cx="512" cy="884" r="52" fill="url(#badgeGlow)" opacity="0.9"/>')
    # 倒锥尖端
    out.append(
        '<path d="M 418 822 A 94 27 0 0 0 606 822 Q 570 844 540 870 Q 524 884 512 894 Q 500 884 484 870 Q 454 844 418 822 Z" '
        'fill="url(#coneTip)"/>'
    )
    # 从下往上叠层圆盘
    out.append(band(794, 112, 33, 826, 92, 27, "stoneDeep", hi_op=0.34))
    out.append(band(758, 172, 50, 798, 144, 42, "stonePurple", hi_op=0.36))
    out.append(band(720, 232, 68, 762, 212, 62, "stoneLower", hi_op=0.42))
    out.append(band(684, 286, 84, 724, 274, 79, "tealSide", hi_op=0.5))
    out.append(band(660, 308, 90, 688, 303, 88, "goldBand", hi_op=0.62))
    out.append(band(634, 302, 87, 664, 302, 87, "ivorySide", hi_op=0.5))
    # 锥尖吊饰
    out.append('<circle cx="512" cy="893" r="26" fill="url(#badgeGlow)" opacity="0.85"/>')
    out.append('<path d="M 512 882 L 521 893 L 512 904 L 503 893 Z" fill="url(#goldBand)" stroke="#fff0c2" stroke-width="1.2"/>')
    out.append('<path d="M 512 886 L 516 893 L 512 899 L 508 893 Z" fill="#fff3cf" opacity="0.55"/>')
    # 顶面
    out.append('<ellipse cx="512" cy="634" rx="302" ry="87" fill="url(#topFace)"/>')
    out.append('<ellipse cx="512" cy="634" rx="302" ry="87" fill="none" stroke="#ffffff" stroke-opacity="0.55" stroke-width="2"/>')
    # 顶面前缘暖色反光
    out.append(
        '<path d="M 213 640 A 302 87 0 0 0 811 640" fill="none" stroke="#ffd9a0" stroke-opacity="0.55" stroke-width="3"/>'
    )
    # 顶面柔光与星盘刻度
    out.append('<ellipse cx="420" cy="596" rx="176" ry="40" fill="#ffffff" opacity="0.2"/>')
    out.append('<ellipse cx="512" cy="634" rx="280" ry="79.6" fill="none" stroke="#eeb56a" stroke-opacity="0.32" stroke-width="1.6"/>')
    for i in range(24):
        a = math.radians(i * 15 + 7.5)
        x1 = 512 + 267 * math.cos(a)
        y1 = 634 + 75.5 * math.sin(a)
        x2 = 512 + 280 * math.cos(a)
        y2 = 634 + 79.2 * math.sin(a)
        out.append(
            f'<line x1="{x1:.1f}" y1="{y1:.1f}" x2="{x2:.1f}" y2="{y2:.1f}" stroke="#eeb56a" '
            'stroke-opacity="0.4" stroke-width="1.6" stroke-linecap="round"/>'
        )
    # 内圈金环
    out.append('<ellipse cx="512" cy="634" rx="253" ry="71" fill="none" stroke="url(#goldRing)" stroke-width="6.4"/>')
    out.append('<ellipse cx="512" cy="634" rx="253" ry="71" fill="none" stroke="#fff3d0" stroke-opacity="0.42" stroke-width="1.4"/>')
    # 金环节点
    for i in range(12):
        a = math.radians(i * 30 + 15)
        nx = 512 + 253 * math.cos(a)
        ny = 634 + 71 * math.sin(a)
        out.append(
            f'<path d="M {nx:.1f} {ny - 6:.1f} L {nx + 6:.1f} {ny:.1f} L {nx:.1f} {ny + 6:.1f} L {nx - 6:.1f} {ny:.1f} Z" '
            'fill="#f7c377" stroke="#fff0c8" stroke-width="1.2"/>'
        )
    # 顶面受光与散落星尘
    out.append('<ellipse cx="462" cy="650" rx="196" ry="58" fill="url(#doorLight)" opacity="0.9"/>')
    for px, py, pr, pc, po in [
        (700, 650, 2.6, "#ffe9b8", 0.85),
        (724, 664, 1.8, "#ffffff", 0.75),
        (686, 678, 2.2, "#ffd98a", 0.7),
        (306, 662, 2.4, "#ffe9b8", 0.8),
        (332, 680, 1.7, "#ffffff", 0.7),
        (742, 640, 1.5, "#ffe9b8", 0.6),
    ]:
        out.append(f'<circle cx="{px}" cy="{py}" r="{pr * 3.2:.1f}" fill="url(#badgeGlow)" opacity="{po * 0.55}"/>')
        out.append(f'<circle cx="{px}" cy="{py}" r="{pr}" fill="{pc}" opacity="{po}"/>')
    return "\n".join(out)


def arc(cx: float, cy: float, r: float, a1: float, a2: float) -> str:
    p1 = (cx + r * math.cos(math.radians(a1)), cy + r * math.sin(math.radians(a1)))
    p2 = (cx + r * math.cos(math.radians(a2)), cy + r * math.sin(math.radians(a2)))
    return f"M {p1[0]:.1f} {p1[1]:.1f} A {r} {r} 0 0 1 {p2[0]:.1f} {p2[1]:.1f}"


def star_gate() -> str:
    out = []
    gx = 462.0
    # 门后大光晕
    out.append(f'<circle cx="{gx}" cy="438" r="330" fill="url(#haloGlow)"/>')
    # 柱基投影
    for c in (382, 542):
        out.append(f'<ellipse cx="{c}" cy="655" rx="33" ry="8" fill="#6b5289" opacity="0.28" filter="url(#blur2)"/>')
    # 两根石柱
    for c, colgrad in ((382, "colLeft"), (542, "colRight")):
        # 柱身
        out.append(f'<rect x="{c - 17}" y="522" width="34" height="106" rx="3" fill="url(#{colgrad})"/>')
        # 柱身棱线
        out.append(f'<line x1="{c - 7}" y1="528" x2="{c - 7}" y2="622" stroke="#dcbca6" stroke-opacity="0.4" stroke-width="1.4"/>')
        out.append(f'<line x1="{c + 8}" y1="528" x2="{c + 8}" y2="622" stroke="#fff8ea" stroke-opacity="0.38" stroke-width="1.4"/>')
        # 金腰带
        out.append(f'<rect x="{c - 20}" y="565" width="40" height="8" rx="3.5" fill="url(#goldBand)"/>')
        out.append(f'<rect x="{c - 17}" y="566.2" width="34" height="2.2" rx="1.1" fill="#fff3cf" opacity="0.55"/>')
        # 柱头金帽
        out.append(f'<rect x="{c - 22}" y="497" width="44" height="27" rx="5" fill="url(#goldBand)"/>')
        out.append(f'<rect x="{c - 18}" y="499.5" width="36" height="5.5" rx="2.7" fill="#fff4cf" opacity="0.5"/>')
        # 柱底垫片
        out.append(f'<rect x="{c - 20}" y="620" width="40" height="8" rx="3.5" fill="#f9e5c3"/>')
        out.append(f'<rect x="{c - 17}" y="621.2" width="34" height="2" rx="1" fill="#ffffff" opacity="0.5"/>')
        # 玉青基座
        out.append(f'<rect x="{c - 25}" y="627" width="50" height="27" rx="5" fill="url(#tealBase)"/>')
        out.append(f'<rect x="{c - 21}" y="629.5" width="42" height="4" rx="2" fill="#ffffff" opacity="0.28"/>')
    # 星环辉光
    out.append(f'<circle cx="{gx}" cy="438" r="132" fill="url(#ringGlow)"/>')
    # 星环
    out.append(f'<circle cx="{gx}" cy="438" r="91" fill="none" stroke="url(#goldRing)" stroke-width="18"/>')
    out.append(f'<circle cx="{gx}" cy="438" r="100" fill="none" stroke="#fff4d2" stroke-opacity="0.5" stroke-width="1.6"/>')
    out.append(f'<circle cx="{gx}" cy="438" r="82.5" fill="none" stroke="#a86a38" stroke-opacity="0.35" stroke-width="1.6"/>')
    out.append(f'<path d="{arc(gx, 438, 94.2, 198, 262)}" fill="none" stroke="#fff8e3" stroke-opacity="0.9" stroke-width="3.4" stroke-linecap="round"/>')
    out.append(f'<path d="{arc(gx, 438, 94.2, 300, 336)}" fill="none" stroke="#ffe7b6" stroke-opacity="0.35" stroke-width="2.4" stroke-linecap="round"/>')
    out.append(f'<path d="{arc(gx, 438, 87.6, 18, 62)}" fill="none" stroke="#ffe9c2" stroke-opacity="0.4" stroke-width="2.4" stroke-linecap="round"/>')
    # 环上金饰节点
    for deg in (45, 135, 225, 315):
        a = math.radians(deg)
        nx = gx + 91 * math.cos(a)
        ny = 438 + 91 * math.sin(a)
        out.append(
            f'<path d="M {nx:.1f} {ny - 5.2:.1f} L {nx + 5.2:.1f} {ny:.1f} L {nx:.1f} {ny + 5.2:.1f} L {nx - 5.2:.1f} {ny:.1f} Z" '
            'fill="#fff3cf" stroke="#c8843f" stroke-opacity="0.6" stroke-width="1.2"/>'
        )
    out.append(f'<circle cx="{gx}" cy="340" r="4.6" fill="#fff4d0" stroke="#c8843f" stroke-opacity="0.55" stroke-width="1.2"/>')
    # 环内光幕
    out.append(f'<circle cx="{gx}" cy="438" r="82" fill="url(#portalFill)"/>')
    out.append(f'<circle cx="{gx}" cy="438" r="74" fill="none" stroke="#d9fff5" stroke-opacity="0.4" stroke-width="1.6"/>')
    # 水晶辉光与主体
    out.append(f'<circle cx="{gx}" cy="434" r="78" fill="url(#crystalGlow)"/>')
    out.append(f'<path d="M {gx} 384 L {gx + 31} 434 L {gx} 486 L {gx - 31} 434 Z" fill="url(#crystalGrad)"/>')
    out.append(f'<path d="M {gx} 384 L {gx - 31} 434 L {gx} 434 Z" fill="#ffffff" opacity="0.42"/>')
    out.append(f'<path d="M {gx} 486 L {gx + 31} 434 L {gx} 434 Z" fill="#1c8c93" opacity="0.32"/>')
    out.append(f'<line x1="{gx}" y1="384" x2="{gx}" y2="486" stroke="#ffffff" stroke-opacity="0.35" stroke-width="1.2"/>')
    out.append(f'<path d="M {gx} 384 L {gx + 31} 434 L {gx} 486 L {gx - 31} 434 Z" fill="none" stroke="#e6fff9" stroke-opacity="0.7" stroke-width="1.6"/>')
    # 晶面星芒
    out.append(f'<circle cx="{gx}" cy="432" r="42" fill="url(#starGlow)" opacity="0.9"/>')
    out.append(f'<path d="{sparkle_path(gx, 432, 32)}" fill="#ffffff" opacity="0.92"/>')
    out.append(f'<circle cx="{gx}" cy="432" r="4.6" fill="#ffffff" opacity="0.95"/>')
    return "\n".join(out)


def traveler() -> str:
    out = []
    # 足下投影
    out.append('<ellipse cx="650" cy="704" rx="47" ry="11.5" fill="#7d6593" opacity="0.32" filter="url(#blur2)"/>')
    fig = []
    # 飘带（脑后侧羽）
    fig.append(
        '<path d="M 666 588 C 688 590 704 582 724 588 C 734 590 742 586 748 580 C 744 591 734 599 720 598 '
        'C 702 596 686 601 668 598 Z" fill="url(#ribbonGrad)"/>'
        '<path d="M 670 597 C 686 604 700 608 716 606 C 708 614 692 614 678 607 Z" fill="#a9d0de" opacity="0.85"/>'
    )
    # 双脚
    fig.append('<rect x="631" y="693" width="18" height="10" rx="5" fill="#587887"/>')
    fig.append('<rect x="657" y="693" width="18" height="10" rx="5" fill="#4d6d7c"/>')
    # 瓷白大衣
    fig.append(
        '<path d="M 648 586 C 662 588 672 606 677 636 C 681 660 683 680 686 690 '
        'C 682 700 664 705 648 705 C 632 705 620 700 615 691 '
        'C 619 668 623 640 631 614 C 636 600 642 590 648 586 Z" fill="url(#coatGrad)"/>'
    )
    # 衣褶与背光面
    fig.append(
        '<path d="M 664 600 C 674 620 682 660 684 690 C 676 700 660 704 654 704 '
        'C 664 680 668 640 664 600 Z" fill="#a9cdd8" opacity="0.34"/>'
    )
    fig.append('<path d="M 646 642 C 642 662 636 684 634 700" fill="none" stroke="#9cc4d2" stroke-opacity="0.55" stroke-width="2" stroke-linecap="round"/>')
    fig.append('<path d="M 658 642 C 660 664 664 684 666 700" fill="none" stroke="#9cc4d2" stroke-opacity="0.55" stroke-width="2" stroke-linecap="round"/>')
    fig.append('<path d="M 634 632 C 628 652 622 674 621 692" fill="none" stroke="#9cc4d2" stroke-opacity="0.36" stroke-width="2" stroke-linecap="round"/>')
    # 下摆内描线
    fig.append('<path d="M 617 692 C 626 700 636 704 648 704 C 664 704 678 699 684 692" fill="none" stroke="#b7d6dc" stroke-opacity="0.6" stroke-width="2"/>')
    # 折领披肩
    fig.append(
        '<path d="M 649 582 C 638 588 627 600 622 616 C 632 624 646 626 652 625 '
        'C 662 625 669 622 675 617 C 670 601 661 588 649 582 Z" fill="url(#mantleGrad)"/>'
    )
    fig.append('<path d="M 623 615 C 634 622 648 624 660 621" fill="none" stroke="#f4fffb" stroke-opacity="0.65" stroke-width="1.8" stroke-linecap="round"/>')
    # 金色菱形徽记
    fig.append('<circle cx="651" cy="632" r="19" fill="url(#badgeGlow)"/>')
    fig.append('<path d="M 651 620 L 662 632 L 651 644 L 640 632 Z" fill="url(#badgeGrad)"/>')
    fig.append('<path d="M 651 625 L 658 632 L 651 639 L 644 632 Z" fill="#fff1c4" opacity="0.55"/>')
    # 瓷白尖兜帽
    fig.append(
        '<path d="M 660 552 C 663 568 672 580 674 592 C 675 604 666 615 652 616 '
        'C 638 617 627 610 627 599 C 627 586 640 574 660 552 Z" fill="url(#hoodGrad)"/>'
    )
    fig.append(
        '<path d="M 664 562 C 672 578 674 594 667 606 C 664 611 658 614 652 615 '
        'C 662 610 666 600 666 590 C 666 580 664 570 664 562 Z" fill="#a9cfd9" opacity="0.35"/>'
    )
    fig.append('<path d="M 657 562 C 646 576 636 589 633 600 C 634 590 644 576 657 562 Z" fill="#ffffff" opacity="0.75"/>')
    fig.append('<path d="M 632 604 C 640 615 660 618 670 605" fill="none" stroke="#9fc7d4" stroke-opacity="0.45" stroke-width="2" stroke-linecap="round"/>')
    out.append(
        '<g transform="translate(650 704) scale(1.14) translate(-650 -704)">'
        '<g filter="url(#figureShadow)">' + "".join(fig) + "</g></g>"
    )
    return "\n".join(out)


def firework_particles() -> str:
    out = []
    # 双簇升腾的方块星火（金、雪白、薄荷、玫瑰）
    gold, snow, mint, rose, bright = "#f3b362", "#fffefa", "#a4eee1", "#de716b", "#ffd98a"
    diamonds = [
        # 左侧主弧：自星环左上方升起
        (372, 346, 8.5, gold, 18), (342, 326, 6.5, mint, 10), (314, 318, 5.5, rose, 30),
        (288, 320, 7.5, bright, 25), (262, 330, 5, snow, 15), (238, 344, 4.5, mint, 20),
        # 右侧主弧：自星环右上方散开
        (540, 346, 7.8, mint, 20), (566, 326, 6, bright, 15), (592, 318, 5.5, rose, 30),
        (618, 322, 6.8, gold, 25), (642, 334, 4.8, snow, 15), (662, 350, 4.2, mint, 20),
        # 外围散粒
        (300, 286, 4.5, gold, 35), (584, 292, 4.5, gold, 35), (350, 298, 4, snow, 15), (630, 298, 3.8, snow, 20),
        # 浮岛两侧漂浮
        (232, 600, 6.5, mint, 15), (788, 596, 6.5, gold, 20), (808, 560, 4.8, rose, 30),
    ]
    for x, y, s, color, rot in diamonds:
        out.append(f'<circle cx="{x}" cy="{y}" r="{s * 1.55:.1f}" fill="{color}" opacity="0.2" filter="url(#blur2)"/>')
        out.append(
            f'<rect x="{x - s / 2:.1f}" y="{y - s / 2:.1f}" width="{s}" height="{s}" rx="{s * 0.22:.1f}" '
            f'fill="{color}" transform="rotate({rot} {x} {y})"/>'
        )
    # 细小光点
    dots = [
        # 左侧散点
        (358, 306, 4.2, mint, 0.95), (330, 292, 3.4, snow, 0.9), (300, 290, 3.6, gold, 0.9),
        (272, 302, 3, rose, 0.85), (246, 316, 3.2, mint, 0.85), (300, 354, 3.4, gold, 0.9),
        (274, 364, 2.8, snow, 0.85), (338, 362, 2.8, bright, 0.85), (286, 270, 2.6, snow, 0.8),
        (366, 316, 2.8, snow, 0.8), (226, 312, 2.6, gold, 0.8),
        # 右侧散点
        (556, 304, 4, snow, 0.95), (584, 290, 3.4, gold, 0.9), (606, 292, 3.2, mint, 0.9),
        (630, 304, 3, rose, 0.85), (654, 320, 2.8, bright, 0.85), (672, 340, 3, mint, 0.8),
        (594, 344, 2.8, snow, 0.85), (626, 290, 2.4, snow, 0.8),
        # 浮岛光尘
        (206, 640, 3.2, gold, 0.85), (812, 628, 3.2, mint, 0.85), (764, 560, 2.8, bright, 0.8),
        (274, 566, 2.8, snow, 0.75), (256, 632, 2.4, rose, 0.8),
        # 旅者足边微光
        (604, 668, 3.2, gold, 0.9), (696, 686, 2.8, mint, 0.9), (600, 628, 2.4, snow, 0.8),
        (706, 650, 2.4, bright, 0.8), (600, 696, 2.2, mint, 0.75),
    ]
    for x, y, r, color, op in dots:
        out.append(f'<circle cx="{x}" cy="{y}" r="{r}" fill="{color}" opacity="{op}"/>')
    return "\n".join(out)


def front_clouds() -> str:
    rng = random.Random(4411)
    shapes = []
    x = -170.0
    while x < W + 190:
        r = rng.uniform(68, 148)
        base = 902 + 68 * math.exp(-((x - 512) / 168.0) ** 2)
        top = base + rng.uniform(-6, 24)
        shapes.append(f'<circle cx="{x:.1f}" cy="{top + r:.1f}" r="{r:.1f}"/>')
        x += r * rng.uniform(0.5, 0.82)
    shapes.append('<rect x="0" y="986" width="1024" height="38"/>')
    out = []
    # 薄雾
    out.append('<ellipse cx="322" cy="838" rx="210" ry="16" fill="url(#mistGlow)" transform="rotate(-4 322 838)"/>')
    out.append('<ellipse cx="716" cy="856" rx="224" ry="17" fill="url(#mistGlow)" transform="rotate(3 716 856)"/>')
    out.append(
        '<defs><linearGradient id="cloudFront" gradientUnits="userSpaceOnUse" x1="0" y1="900" x2="0" y2="1024">'
        '<stop offset="0" stop-color="#bb90b9"/><stop offset="0.3" stop-color="#987aad"/>'
        '<stop offset="0.65" stop-color="#776ba3"/><stop offset="1" stop-color="#595d99"/>'
        "</linearGradient></defs>"
    )
    out.append('<g fill="url(#cloudFront)">' + "".join(shapes) + "</g>")
    return "\n".join(out)


def build_foreground() -> str:
    parts = []
    parts.append(island_stack())
    parts.append(star_gate())
    parts.append(traveler())
    parts.append(firework_particles())
    parts.append(front_clouds())
    return svg_doc("\n".join(parts), FG_DEFS)


# ---------------------------------------------------------------- 渲染与预览

def render_svg(svg_path: Path, png_path: Path) -> None:
    png_path.unlink(missing_ok=True)
    cmd = [
        CHROME, "--headless", "--disable-gpu", "--no-sandbox", "--disable-crash-reporter", "--disable-breakpad",
        "--hide-scrollbars", "--force-device-scale-factor=1", "--window-size=1024,1024",
        "--user-data-dir=/tmp/icon-chrome-build", "--default-background-color=00000000",
        f"--screenshot={png_path}", svg_path.as_uri(),
    ]
    result = subprocess.run(cmd, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=120)
    if result.returncode != 0 or not png_path.exists():
        raise RuntimeError(f"渲染失败: {svg_path.name} (exit {result.returncode})")


def compose_preview() -> Image.Image:
    layers = [Image.open(LAYER_DIR / f"layer{i}.png").convert("RGBA") for i in range(3)]
    comp = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    for im in layers:
        if im.size != (W, H):
            raise RuntimeError(f"图层尺寸异常: {im.size}")
        comp = Image.alpha_composite(comp, im)
    comp.save(PREVIEW_DIR / "composite.png")

    # 圆形遮罩
    mask = Image.new("L", (W, H), 0)
    ImageDraw.Draw(mask).ellipse((10, 10, W - 10, H - 10), fill=255)
    rounded = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    rounded.paste(comp, (0, 0), mask)
    rounded.save(PREVIEW_DIR / "round.png")

    # 多尺寸缩略对照（深色底与浅色底）
    sheet = Image.new("RGBA", (1200, 760), (20, 22, 36, 255))
    ImageDraw.Draw(sheet).rectangle((600, 0, 1200, 760), fill=(236, 233, 224, 255))
    for ox in (0, 600):
        hero = comp.resize((280, 280), Image.Resampling.LANCZOS)
        hero_mask = mask.resize((280, 280), Image.Resampling.LANCZOS)
        sheet.alpha_composite(_round_icon(hero, hero_mask), (ox + (600 - 280) // 2, 70))
        small_sizes = [128, 72, 48]
        total = sum(small_sizes) + 24 * (len(small_sizes) - 1)
        sx = ox + (600 - total) // 2
        for s in small_sizes:
            small = comp.resize((s, s), Image.Resampling.LANCZOS)
            smask = mask.resize((s, s), Image.Resampling.LANCZOS)
            sheet.alpha_composite(_round_icon(small, smask), (sx, 480 + (128 - s) // 2))
            sx += s + 24
    sheet.convert("RGB").save(PREVIEW_DIR / "sizes.png")
    return comp


def _round_icon(small: Image.Image, smask: Image.Image) -> Image.Image:
    layer = Image.new("RGBA", small.size, (0, 0, 0, 0))
    layer.paste(small, (0, 0), smask)
    return layer


def main() -> None:
    for d in (SVG_DIR, LAYER_DIR, PREVIEW_DIR):
        d.mkdir(parents=True, exist_ok=True)
    builders = [
        ("layer0_sky", build_background),
        ("layer1_horizon", build_midground),
        ("layer2_island", build_foreground),
    ]
    for i, (name, builder) in enumerate(builders):
        svg_path = SVG_DIR / f"{name}.svg"
        svg_path.write_text(builder(), encoding="utf-8")
        render_svg(svg_path, LAYER_DIR / f"layer{i}.png")
        print(f"已渲染 {name}")
    compose_preview()
    print("预览已合成到", PREVIEW_DIR)


if __name__ == "__main__":
    main()
