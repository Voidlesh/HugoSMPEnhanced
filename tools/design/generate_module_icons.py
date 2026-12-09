"""Draw the mod's original module icons. Requires Pillow; no external artwork or fonts."""

from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
OUTPUT = ROOT / "src/main/resources/assets/hugosmpenhanced/textures/gui/sprites/settings/modules"
SCALE = 4
INK = "#25251f"
CREAM = "#fff3cc"
Color = str | tuple[int, int, int, int]
Bounds = tuple[float, float, float, float]
Point = tuple[float, float]


class Icon:
    def __init__(self) -> None:
        self.image = Image.new("RGBA", (32 * SCALE, 32 * SCALE))
        self.draw = ImageDraw.Draw(self.image)

    def box(self, bounds: Bounds, color: Color, radius: int = 2, outline: Color | None = None) -> None:
        self.draw.rounded_rectangle(
            tuple(round(v * SCALE) for v in bounds), radius=radius * SCALE,
            fill=color, outline=outline, width=SCALE,
        )

    def line(self, points: list[Point], color: Color, width: int = 2) -> None:
        self.draw.line([(round(x * SCALE), round(y * SCALE)) for x, y in points],
                       fill=color, width=width * SCALE, joint="curve")

    def poly(self, points: list[Point], color: Color) -> None:
        self.draw.polygon([(round(x * SCALE), round(y * SCALE)) for x, y in points], fill=color)

    def circle(self, bounds: Bounds, color: Color) -> None:
        self.draw.ellipse(tuple(round(v * SCALE) for v in bounds), fill=color)


def paint(name: str) -> Image.Image:
    i = Icon()
    if name == "stream":
        i.box((3, 7, 23, 25), "#a49aec", 4)
        i.poly([(23, 12), (30, 8), (30, 24), (23, 20)], "#d9ccff")
        i.poly([(10, 12), (10, 21), (18, 16.5)], CREAM)
        i.circle((4, 3, 10, 9), "#f4b277")
    elif name in ("privacy", "guard"):
        color = "#7bd4c7" if name == "privacy" else "#e99783"
        i.poly([(16, 2), (28, 7), (26, 22), (16, 30), (6, 22), (4, 7)], INK)
        i.poly([(16, 4), (26, 8), (24, 21), (16, 27), (8, 21), (6, 8)], color)
        if name == "guard":
            i.line([(10, 16), (14, 20), (22, 11)], CREAM, 3)
        else:
            i.circle((9, 11, 23, 21), CREAM)
            i.circle((13, 13, 19, 19), INK)
            i.line([(8, 24), (24, 8)], INK, 3)
    elif name == "farm":
        i.line([(9, 29), (22, 4)], "#a5c47c", 3)
        for x, y in [(12, 21), (15, 15), (18, 9)]:
            i.poly([(x, y), (x - 7, y - 2), (x - 6, y - 7), (x + 2, y - 3)], "#f2ca72")
            i.poly([(x, y), (x + 8, y), (x + 9, y - 5), (x + 3, y - 5)], "#d8a84c")
    elif name in ("storage", "inventory"):
        i.box((3, 7, 29, 27), "#a97647", 3, INK)
        i.box((3, 6, 29, 14), "#dbad6b", 3, INK)
        i.line([(5, 15), (27, 15)], INK, 2)
        i.box((14, 12, 18, 20), "#ffe3a0", 1)
        if name == "inventory":
            for x in (7, 23):
                i.line([(x, 18), (x, 24)], "#e6c894", 2)
        else:
            i.circle((23, 1, 31, 9), "#8dc795")
    elif name == "heatmap":
        colors = ["#98cfa0", "#b5cf86", "#e5ca72", "#b5cf86", "#edb96d", "#e3936a", "#e5ca72", "#e3936a", "#db7771"]
        for n, color in enumerate(colors):
            x, y = 3 + n % 3 * 9, 3 + n // 3 * 9
            i.box((x, y, x + 7, y + 7), color, 2)
    elif name == "sell":
        i.poly([(3, 5), (29, 5), (22, 17), (19, 17), (19, 28), (12, 28), (12, 17), (10, 17)], "#8fb6aa")
        i.line([(6, 7), (26, 7)], "#d3ebcb", 2)
        i.circle((20, 19, 31, 30), "#e9bd68")
        i.line([(25, 21), (25, 28)], CREAM, 2)
    elif name == "auction":
        i.poly([(9, 7), (13, 3), (25, 15), (21, 19)], "#f3cd83")
        i.line([(16, 14), (7, 24)], "#b88d54", 5)
        i.box((11, 25, 29, 29), "#e2b86f", 1)
    elif name == "wallet":
        i.box((3, 7, 27, 27), "#719e88", 4, INK)
        i.box((5, 5, 24, 11), "#b2d4a3", 2)
        i.box((19, 14, 30, 23), "#365f55", 2)
        i.circle((23, 17, 26, 20), "#f2d089")
    elif name in ("orders", "notes"):
        i.box((6, 4, 26, 29), "#e7dfbc", 3, INK)
        i.box((12, 2, 21, 7), "#a5bcbc", 2)
        for y in (12, 18, 24):
            i.line([(11, y), (21, y)], "#9c9d83", 1)
        if name == "orders":
            i.line([(5, 16), (9, 20), (16, 12)], "#77a786", 3)
        else:
            i.line([(18, 25), (28, 12)], "#d29a64", 4)
            i.poly([(16, 28), (17, 22), (21, 25)], INK)
    elif name == "prices":
        i.poly([(3, 8), (17, 4), (30, 17), (17, 30), (4, 17)], "#e1b573")
        i.circle((7, 9, 12, 14), INK)
        i.line([(16, 15), (22, 21)], CREAM, 2)
        i.line([(14, 18), (19, 23)], CREAM, 2)
    elif name == "messages":
        i.box((2, 4, 24, 21), "#cbdba8", 4)
        i.poly([(5, 19), (5, 27), (13, 20)], "#cbdba8")
        i.box((12, 13, 31, 27), "#80b4ab", 4)
        i.poly([(25, 24), (29, 31), (29, 24)], "#80b4ab")
        i.line([(6, 10), (19, 10)], INK, 2)
    elif name == "alerts":
        i.poly([(6, 23), (9, 17), (9, 10), (12, 6), (20, 6), (23, 10), (23, 17), (26, 23)], "#f0c675")
        i.box((13, 2, 19, 7), "#cf965c", 2)
        i.circle((12, 24, 20, 30), "#cf965c")
        i.line([(5, 7), (2, 13)], CREAM, 2)
        i.line([(27, 7), (30, 13)], CREAM, 2)
    elif name == "filter":
        i.poly([(2, 4), (25, 4), (17, 16), (17, 24), (11, 28), (11, 16)], "#93c5c0")
        i.box((18, 15, 31, 30), "#d7c292", 2, INK)
        for x, y in [(22, 20), (27, 20), (22, 25), (27, 25)]:
            i.circle((x - 1, y - 1, x + 1, y + 1), INK)
    elif name == "players":
        i.circle((17, 5, 27, 15), "#b8a6d3")
        i.box((16, 18, 30, 28), "#867eaf", 4)
        i.circle((5, 3, 18, 16), "#bdd2df")
        i.box((2, 19, 22, 30), "#7ba4bd", 5)
    elif name == "teleport":
        i.circle((3, 3, 29, 29), "#719eaa")
        i.circle((6, 6, 26, 26), "#293d43")
        i.poly([(22, 9), (18, 19), (9, 23), (13, 13)], "#b8e7d0")
        i.poly([(22, 9), (18, 19), (13, 13)], "#e9c983")
    elif name == "palette":
        i.circle((3, 3, 29, 29), "#e9ce99")
        i.circle((20, 21, 31, 32), (0, 0, 0, 0))
        for box, color in [((7, 8, 13, 14), "#dc8b7b"), ((17, 6, 23, 12), "#8dbb94"), ((20, 15, 26, 21), "#91b7d7"), ((6, 18, 12, 24), "#b09ac7")]:
            i.circle(box, color)
    elif name == "gallery":
        i.box((3, 4, 30, 28), "#b9d1d1", 3, INK)
        i.box((6, 7, 27, 25), "#497075", 1)
        i.circle((20, 9, 25, 14), "#e8cf8e")
        i.poly([(6, 25), (13, 13), (18, 21), (22, 17), (27, 25)], "#a6c492")
    elif name == "display":
        i.box((2, 4, 30, 24), "#b7c6c1", 3, INK)
        i.box((5, 7, 27, 20), "#436b66", 1)
        i.line([(8, 16), (12, 11), (16, 15), (23, 10)], "#a9dfad", 2)
        i.box((13, 24, 19, 28), "#809891", 1)
        i.line([(8, 29), (24, 29)], "#b7c6c1", 2)
    elif name == "home":
        i.poly([(2, 15), (16, 3), (30, 15)], "#d6a579")
        i.box((7, 14, 25, 29), "#e7cc9a", 1)
        i.box((13, 19, 19, 29), "#6c8c85", 1)
    elif name == "discord":
        i.poly([(7, 7), (12, 5), (14, 8), (18, 8), (20, 5), (25, 7), (30, 23), (24, 27), (21, 23), (11, 23), (8, 27), (2, 23)], "#b1a8ed")
        i.circle((8, 13, 13, 20), INK)
        i.circle((19, 13, 24, 20), INK)
    elif name == "keyboard":
        i.box((1, 7, 31, 26), "#bbc8c7", 3, INK)
        for y in (11, 16):
            for x in (5, 10, 15, 20, 25):
                i.box((x, y, x + 2, y + 2), "#49615e", 0)
        i.box((9, 21, 23, 23), "#49615e", 0)
    elif name == "settings":
        i.circle((5, 5, 27, 27), "#bcb8a6")
        for box in [(13, 1, 19, 8), (13, 24, 19, 31), (1, 13, 8, 19), (24, 13, 31, 19)]:
            i.box(box, "#bcb8a6", 1)
        i.circle((10, 10, 22, 22), INK)
        i.circle((13, 13, 19, 19), "#e8c98c")
    elif name == "pvp":
        i.line([(5, 5), (22, 22)], "#dfe6e4", 4)
        i.line([(27, 5), (10, 22)], "#b5c4c4", 4)
        i.line([(17, 25), (25, 17)], "#e1b573", 3)
        i.line([(7, 17), (15, 25)], "#e1b573", 3)
        i.line([(22, 22), (28, 28)], "#a97647", 4)
        i.line([(10, 22), (4, 28)], "#a97647", 4)
    elif name == "crosshair":
        i.circle((4, 4, 28, 28), "#e3877d")
        i.circle((8, 8, 24, 24), INK)
        for points in [[(16, 1), (16, 11)], [(16, 21), (16, 31)], [(1, 16), (11, 16)], [(21, 16), (31, 16)]]:
            i.line(points, CREAM, 2)
        i.circle((14, 14, 18, 18), "#f2ca72")
    elif name == "shield":
        i.poly([(16, 2), (28, 6), (26, 21), (16, 30), (6, 21), (4, 6)], INK)
        i.poly([(16, 4), (26, 8), (24, 20), (16, 27), (8, 20), (6, 8)], "#86a9d6")
        i.poly([(16, 9), (22, 14), (16, 22), (10, 14)], CREAM)
    elif name == "death":
        i.circle((5, 3, 27, 24), "#ece6d3")
        i.box((10, 19, 22, 29), "#ece6d3", 2)
        i.circle((8, 11, 14, 18), INK)
        i.circle((18, 11, 24, 18), INK)
        i.poly([(16, 17), (18, 21), (14, 21)], INK)
        for x in (14, 18):
            i.line([(x, 24), (x, 29)], INK, 1)
    elif name == "alarm":
        i.poly([(3, 10), (13, 6), (24, 17), (14, 28), (3, 18)], "#8fb6aa")
        i.circle((6, 11, 10, 15), INK)
        i.circle((17, 3, 29, 15), "#f2ca72")
        i.box((16, 9, 30, 16), "#f2ca72", 1)
        i.circle((21, 16, 25, 20), "#e3936a")
    elif name == "calculator":
        i.box((6, 2, 26, 30), "#b9a6d3", 3, INK)
        i.box((9, 5, 23, 11), "#dff0cf", 1)
        for y in (14, 19, 24):
            for x in (9, 14, 19):
                i.box((x, y, x + 4, y + 3), "#e9bd68" if x == 19 else INK, 1)
    elif name == "tasks":
        for y, color in [(3, "#8dc795"), (13, "#8dc795"), (23, "#e1b573")]:
            i.box((3, y, 10, y + 7), color, 2)
            i.line([(14, y + 3.5), (29, y + 3.5)], "#e7dfbc", 3)
        for y in (3, 13):
            i.line([(4.5, y + 3.5), (6, y + 5), (9, y + 2)], INK, 1)
    elif name == "session":
        i.circle((3, 3, 29, 29), "#80b4ab")
        i.circle((6, 6, 26, 26), CREAM)
        i.line([(16, 9), (16, 16), (21, 19)], INK, 2)
    elif name == "sound":
        i.poly([(3, 12), (9, 12), (17, 5), (17, 27), (9, 20), (3, 20)], "#cbb7e0")
        i.line([(21, 12), (29, 20)], "#e3877d", 3)
        i.line([(29, 12), (21, 20)], "#e3877d", 3)
    elif name == "lyrics":
        i.line([(12, 24), (12, 6), (27, 4), (27, 21)], "#e8a5bd", 3)
        i.circle((4, 20, 14, 29), "#e8a5bd")
        i.circle((19, 17, 29, 26), "#e8a5bd")
    elif name == "emotes":
        i.circle((3, 3, 29, 29), "#f2ca72")
        i.circle((9, 10, 13, 16), INK)
        i.circle((19, 10, 23, 16), INK)
        i.line([(9, 20), (13, 24), (19, 24), (23, 20)], INK, 2)
    else:
        raise ValueError(f"Unknown icon: {name}")
    return i.image.resize((32, 32), Image.Resampling.LANCZOS)


def main() -> None:
    names = "stream privacy farm storage heatmap sell auction wallet orders prices messages alerts filter guard players teleport inventory palette notes gallery display home discord keyboard settings pvp crosshair shield death alarm calculator tasks session sound lyrics emotes".split()
    OUTPUT.mkdir(parents=True, exist_ok=True)
    for name in names:
        paint(name).save(OUTPUT / f"{name}.png")
    print(f"Generated {len(names)} module icons in {OUTPUT}")


if __name__ == "__main__":
    main()
