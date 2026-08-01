#!/usr/bin/env python3
"""Genera un logo pixel-art con estrusione 3D e gradiente, in stile logo di mod Minecraft.

Il trucco per l'aspetto "pixel": tutto viene disegnato su una griglia a bassa
risoluzione (1 cella = 1 pixel logico) e solo alla fine si ingrandisce con
NEAREST. Cosi' il gradiente viene a bande nette invece che sfumato, e i bordi
restano squadrati.

Uso:
    python3 tools/make_logo.py                       # AUTO BACKUP / MOD
    python3 tools/make_logo.py --righe "CIAO,MONDO"  # testo tuo
"""
import argparse

from PIL import Image

# Font 7x9 disegnato a mano, con tratti spessi 2px: e' lo spessore che da'
# l'aria "da logo" invece che da font di sistema. Aggiungere una lettera
# significa solo aggiungere una voce qui, rispettando 7 colonne x 9 righe.
GLYPHS = {
    "A": ["..###..", ".#####.", "##...##", "##...##", "#######",
          "#######", "##...##", "##...##", "##...##"],
    "B": ["#####..", "######.", "##...##", "######.", "######.",
          "##...##", "##...##", "######.", "#####.."],
    "C": [".#####.", "#######", "##...##", "##.....", "##.....",
          "##.....", "##...##", "#######", ".#####."],
    "D": ["#####..", "######.", "##...##", "##...##", "##...##",
          "##...##", "##...##", "######.", "#####.."],
    "E": ["#######", "#######", "##.....", "######.", "######.",
          "##.....", "##.....", "#######", "#######"],
    "G": [".#####.", "#######", "##...##", "##.....", "##..###",
          "##..###", "##...##", "#######", ".#####."],
    "I": ["#######", "#######", "..###..", "..###..", "..###..",
          "..###..", "..###..", "#######", "#######"],
    "K": ["##...##", "##..##.", "##.##..", "#####..", "####...",
          "#####..", "##.##..", "##..##.", "##...##"],
    "L": ["##.....", "##.....", "##.....", "##.....", "##.....",
          "##.....", "##.....", "#######", "#######"],
    "M": ["##...##", "###.###", "#######", "##.#.##", "##...##",
          "##...##", "##...##", "##...##", "##...##"],
    "N": ["##...##", "###..##", "####.##", "##.####", "##..###",
          "##...##", "##...##", "##...##", "##...##"],
    "O": [".#####.", "#######", "##...##", "##...##", "##...##",
          "##...##", "##...##", "#######", ".#####."],
    "P": ["#####..", "######.", "##...##", "##...##", "######.",
          "#####..", "##.....", "##.....", "##....."],
    "R": ["#####..", "######.", "##...##", "######.", "#####..",
          "##.##..", "##..##.", "##...##", "##...##"],
    "S": [".######", "#######", "##.....", "######.", ".#####.",
          ".....##", ".....##", "#######", "######."],
    "T": ["#######", "#######", "..###..", "..###..", "..###..",
          "..###..", "..###..", "..###..", "..###.."],
    "U": ["##...##", "##...##", "##...##", "##...##", "##...##",
          "##...##", "##...##", "#######", ".#####."],
    "V": ["##...##", "##...##", "##...##", "##...##", "##...##",
          ".##.##.", ".##.##.", "..###..", "...#..."],
    "W": ["##...##", "##...##", "##...##", "##...##", "##.#.##",
          "#######", "#######", "###.###", "##...##"],
    "Y": ["##...##", "##...##", ".##.##.", "..###..", "..###..",
          "..###..", "..###..", "..###..", "..###.."],
    " ": [".......", ".......", ".......", ".......", ".......",
          ".......", ".......", ".......", "......."],
}

GLYPH_W, GLYPH_H = 7, 9
LETTER_GAP = 1


def text_mask(text):
    """Sagoma della scritta come insieme di celle accese, piu' le sue dimensioni."""
    cells = set()
    x = 0
    for ch in text.upper():
        glyph = GLYPHS.get(ch)
        if glyph is None:
            raise SystemExit(f"Carattere non disponibile nel font: {ch!r}. "
                             f"Aggiungilo in GLYPHS dentro tools/make_logo.py.")
        for row, line in enumerate(glyph):
            for col, c in enumerate(line):
                if c == "#":
                    cells.add((x + col, row))
        x += GLYPH_W + LETTER_GAP
    width = x - LETTER_GAP if text else 0
    return cells, width, GLYPH_H


def lerp(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def ramp(stops, t):
    """Gradiente a piu' stop: [(posizione, colore), ...] con posizione da 0 a 1.

    Con due soli colori il centro del logo diventa una via di mezzo fangosa;
    passando per un arancione pieno a meta' strada i colori restano saturi.
    """
    t = min(max(t, 0.0), 1.0)
    for i in range(len(stops) - 1):
        p0, c0 = stops[i]
        p1, c1 = stops[i + 1]
        if p0 <= t <= p1:
            local = 0 if p1 == p0 else (t - p0) / (p1 - p0)
            return lerp(c0, c1, local)
    return stops[-1][1]


def load_texture(path):
    """Carica una texture di blocco Minecraft, tenendo solo il primo fotogramma.

    Le texture animate (sculk, lava, portal...) sono strisce verticali di
    fotogrammi 16x16 impilati: presa cosi' com'e' verrebbe schiacciata.
    """
    if path is None:
        return None
    im = Image.open(path).convert("RGBA")
    w, h = im.size
    if h > w:
        im = im.crop((0, 0, w, w))
    return im


def build(lines, scale, depth, stops, outline_color,
          shade, line_gap, stripes_from, texture=None, texture_tint=0.0):
    # --- posizionamento delle righe (ognuna centrata, con la sua scala) ---
    rendered = []
    for text, size in lines:
        cells, w, h = text_mask(text)
        rendered.append({"cells": cells, "w": w * size, "h": h * size, "size": size})

    content_w = max(r["w"] for r in rendered)
    content_h = sum(r["h"] for r in rendered) + line_gap * (len(rendered) - 1)

    # margine per estrusione e contorno
    pad = depth + 2
    W = content_w + pad * 2
    H = content_h + pad * 2

    face = set()
    y = pad
    for r in rendered:
        x0 = pad + (content_w - r["w"]) // 2
        s = r["size"]
        for (cx, cy) in r["cells"]:
            for dy in range(s):
                for dx in range(s):
                    face.add((x0 + cx * s + dx, y + cy * s + dy))
        y += r["h"] + line_gap

    # --- estrusione: la sagoma ripetuta in basso a sinistra ---
    extrusion = set()
    for d in range(1, depth + 1):
        for (px, py) in face:
            extrusion.add((px - d, py + d))
    extrusion -= face

    solid = face | extrusion

    # --- contorno: dilatazione di 1 cella intorno a tutto il solido ---
    outline = set()
    for (px, py) in solid:
        for dx in (-1, 0, 1):
            for dy in (-1, 0, 1):
                n = (px + dx, py + dy)
                if n not in solid:
                    outline.add(n)

    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    px = img.load()

    def put(cells, color_fn):
        for (cx, cy) in cells:
            if 0 <= cx < W and 0 <= cy < H:
                px[cx, cy] = color_fn(cx, cy) + (255,)

    top_y, bot_y = pad, pad + content_h
    tex = texture.load() if texture is not None else None
    tex_w, tex_h = texture.size if texture is not None else (0, 0)

    def face_color(cx, cy):
        t = min(max((cy - top_y) / max(1, bot_y - top_y), 0.0), 1.0)
        if tex is not None:
            # la texture si ripete sulla griglia logica, quindi resta alla stessa
            # risoluzione dei pixel del logo: e' cosi' che si legge come "blocco".
            r, g, b, _ = tex[cx % tex_w, cy % tex_h]
            c = (r, g, b)
            if texture_tint > 0:
                c = lerp(c, ramp(stops, t), texture_tint)
        else:
            c = ramp(stops, t)
        # righe orizzontali in stile CRT sulla parte bassa, come nel logo di riferimento
        if stripes_from is not None and t >= stripes_from and (cy % 2 == 0):
            c = tuple(round(v * 0.72) for v in c)
        return c

    def side_color(cx, cy):
        c = face_color(cx, cy)
        return tuple(round(v * shade) for v in c)

    put(outline, lambda cx, cy: outline_color)
    put(extrusion, side_color)
    put(face, face_color)

    return img.resize((W * scale, H * scale), Image.NEAREST)


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--righe", default="AUTO BACKUP,MOD",
                   help="righe separate da virgola")
    p.add_argument("--scale", type=int, default=10)
    p.add_argument("--depth", type=int, default=3, help="profondita' dell'estrusione")
    p.add_argument("--out", default="art/logo.png")
    p.add_argument("--texture", default=None,
                   help="png di una texture di blocco da usare come riempimento "
                        "(es. art/textures/amethyst_block.png); esclude il gradiente")
    p.add_argument("--tint", type=float, default=0.0,
                   help="0..1, quanto tingere la texture col gradiente")
    p.add_argument("--outline", default="1a0e26",
                   help="colore del contorno in esadecimale, senza '#' "
                        "(usa ffffff sui banner con sfondo fotografico)")
    p.add_argument("--stripes", type=float, default=0.60,
                   help="da che punto in giu' partono le righe CRT; -1 per toglierle")
    args = p.parse_args()

    outline_rgb = tuple(int(args.outline[i:i + 2], 16) for i in (0, 2, 4))

    parts = [s for s in args.righe.split(",")]
    # prima riga grande, le successive un po' piu' piccole (come nel riferimento),
    # ma non minuscole: sotto scala 2 le lettere perdono lo spessore del tratto.
    sizes = [3] + [2] * (len(parts) - 1) if len(parts) > 1 else [3]
    lines = list(zip(parts, sizes))

    img = build(
        lines,
        scale=args.scale,
        depth=args.depth,
        stops=[
            (0.00, (255, 214, 120)),   # oro chiaro
            (0.45, (255, 140, 66)),    # arancione pieno
            (1.00, (255, 46, 147)),    # magenta
        ],
        outline_color=outline_rgb,
        shade=0.42,
        line_gap=2,
        stripes_from=None if args.stripes < 0 else args.stripes,
        texture=load_texture(args.texture),
        texture_tint=args.tint,
    )
    img.save(args.out)
    print(f"scritto {args.out}  {img.size[0]}x{img.size[1]}")


if __name__ == "__main__":
    main()
