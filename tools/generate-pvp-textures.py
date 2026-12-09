"""Generate the mod's original 16px geometric totem icons without third-party artwork."""
from pathlib import Path
import json
import struct
import zlib

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/hugosmpenhanced"
PIXELS = [
    "................",
    "......oooo......",
    ".....obbbbo.....",
    ".....obhhbo.....",
    ".....oebbeo.....",
    "......obbo......",
    "..oo..obbo..oo..",
    ".obb.oobboo.bbo.",
    ".obhobbbbbbohbo.",
    "..oobbhhbbboo...",
    "....obbbbbo.....",
    ".....obbo.......",
    "....obbbbo......",
    "....obhhbo......",
    ".....oooo.......",
    "................",
]


def chunk(kind: bytes, data: bytes) -> bytes:
    return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))


def generate() -> None:
    palettes = {
        "mint": ((63, 205, 155, 255), (147, 255, 219, 255)),
        "gold": ((236, 172, 37, 255), (255, 233, 128, 255)),
        "violet": ((151, 95, 228, 255), (222, 182, 255, 255)),
    }
    for name, (base, highlight) in palettes.items():
        colors = {".": (0, 0, 0, 0), "o": (39, 35, 46, 255), "b": base, "h": highlight, "e": (255, 255, 237, 255)}
        assert len(PIXELS) == 16 and all(len(row) == 16 for row in PIXELS)
        raw = b"".join(b"\0" + bytes(c for pixel in row for c in colors[pixel]) for row in PIXELS)
        png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", 16, 16, 8, 6, 0, 0, 0))
        png += chunk(b"IDAT", zlib.compress(raw)) + chunk(b"IEND", b"")
        stem = f"pvp/totem_{name}"
        texture = ROOT / "textures" / "item" / f"{stem}.png"
        model = ROOT / "models" / f"{stem}.json"
        item = ROOT / "items" / f"{stem}.json"
        for path in (texture, model, item):
            path.parent.mkdir(parents=True, exist_ok=True)
        texture.write_bytes(png)
        model.write_text(json.dumps({"parent": "minecraft:item/generated", "textures": {"layer0": f"hugosmpenhanced:item/{stem}"}}), encoding="utf-8")
        item.write_text(json.dumps({"model": {"type": "minecraft:model", "model": f"hugosmpenhanced:{stem}"}}), encoding="utf-8")


if __name__ == "__main__":
    generate()
