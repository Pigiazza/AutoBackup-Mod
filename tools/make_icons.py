#!/usr/bin/env python3
"""Genera le icone 15x15 dei bottoni quadrati della schermata Backups.

Stesso schema delle icone gia' presenti (trash, backups): quattro toni per icona
— contorno scurissimo, ombra, base, luce — con la luce sul bordo alto/sinistro,
cosi' le nuove non stonano accanto alle vecchie.

Uso: python3 tools/make_icons.py
"""
import math

from PIL import Image

SIZE = 15
OUT_DIR = "common/src/main/resources/assets/autobackup/textures/gui/sprites/icon/"

# (contorno, ombra, base, luce)
PALETTES = {
    "plus": ("#0e3a16", "#1d7a33", "#35b04f", "#6fe084"),
    "settings": ("#22262e", "#5a616e", "#8a929f", "#c3cad6"),
    "folder": ("#4a3410", "#a3730f", "#dba32a", "#f2ca62"),
    "star_filled": ("#3a2400", "#c47a00", "#ffb300", "#ffe066"),   # oro acceso
    "star_outline": ("#0d1620", "#3f7ca8", "#7fd1ff", "#e8fbff"),  # azzurro acceso
    "ellipsis": ("#22262e", "#5a616e", "#8a929f", "#c3cad6"),      # stessa palette di 'settings'
    "restore": ("#0d2b33", "#1f6b78", "#33a3b5", "#7fe0ee"),       # ciano, colore non riusato altrove
}


def rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def plus_cells():
    """Croce a bracci spessi 5px."""
    cells = set()
    for r in range(SIZE):
        for c in range(SIZE):
            vertical = 5 <= c <= 9 and 2 <= r <= 12
            horizontal = 5 <= r <= 9 and 2 <= c <= 12
            if vertical or horizontal:
                cells.add((c, r))
    return cells


def folder_cells():
    """Cartella: linguetta in alto a sinistra, corpo sotto."""
    cells = set()
    for c in range(2, 7):
        for r in range(3, 5):
            cells.add((c, r))
    for c in range(2, 13):
        for r in range(5, 12):
            cells.add((c, r))
    return cells


def art_cells(art):
    return {(c, r) for r, line in enumerate(art)
            for c, ch in enumerate(line) if ch == "#"}


# Tre cursori orizzontali (stile equalizzatore) invece della rotellina: un
# ingranaggio a 15px legge sempre male, sia per formula circolare (bordo a
# zigzag che l'ombreggiatura per-cella scambia per rumore) sia disegnato ad
# angoli retti (si confonde con un dado/trottola). I cursori sono solo
# rettangoli: restano puliti a qualunque dimensione e si leggono subito come
# "impostazioni", lo stesso linguaggio visivo usato dalla stragrande
# maggioranza delle UI moderne per questa stessa ragione.
def settings_cells():
    # Margine 2 su ogni lato come le altre icone: raw bbox 11x11, che con la
    # dilatazione di 1px del contorno diventa 13x13 — identico a plus/backups.
    # Con margine 1 (bordo quasi a contatto col canvas) il contorno lo spingeva
    # a riempire tutti i 15x15, facendo sembrare quest'icona piu' grande delle altre.
    rows = [3, 7, 11]
    knob_x = [3, 9, 5]
    track_cols = (2, 12)
    knob_w, knob_h = 3, 3
    cells = set()
    for row in rows:
        for c in range(track_cols[0], track_cols[1] + 1):
            cells.add((c, row))
    for row, x in zip(rows, knob_x):
        for dr in range(-(knob_h // 2), knob_h // 2 + 1):
            for dc in range(knob_w):
                cells.add((x + dc, row + dr))
    return cells


def star_cells(margin=1.5, points=5, rotation=-90, inner_ratio=0.45):
    """Stella a 5 punte esatta per geometria (poligono + point-in-polygon), non
    disegnata a mano: una stella ha lati dritti, quindi a differenza del cerchio
    della vecchia rotellina il bordo rasterizzato resta pulito. La rotazione a
    -90 mette una punta dritta in alto, il che la rende simmetrica sull'asse
    verticale per costruzione (non serve aggiustarla a mano).
    """
    # SIZE/2, non (SIZE-1)/2: il test inside() campiona il centro di ogni pixel
    # (c+0.5, r+0.5), e in quella stessa convenzione il centro della griglia è
    # SIZE/2 (7.5 su 15), non l'indice centrale (SIZE-1)/2 (7.0). Con 7.0 il
    # poligono era spostato di mezzo pixel rispetto alla griglia di campionamento,
    # e il risultato era un margine da un lato e uno diverso dall'altro (1 contro 2),
    # su entrambi gli assi — invisibile nella matematica del poligono (che è
    # simmetrico per costruzione) ma visibile nel raster finale.
    cx = cy = SIZE / 2
    outer_r = (SIZE - 2 * margin) / 2
    inner_r = outer_r * inner_ratio
    verts = []
    for i in range(points * 2):
        angle = math.radians(rotation + i * 360 / (points * 2))
        r = outer_r if i % 2 == 0 else inner_r
        verts.append((cx + r * math.cos(angle), cy + r * math.sin(angle)))

    def inside(px, py):
        n = len(verts)
        c = False
        for i in range(n):
            x1, y1 = verts[i]
            x2, y2 = verts[(i + 1) % n]
            if (y1 > py) != (y2 > py) and px < (x2 - x1) * (py - y1) / (y2 - y1) + x1:
                c = not c
        return c

    return {(c, r) for r in range(SIZE) for c in range(SIZE) if inside(c + 0.5, r + 0.5)}


def ellipsis_cells():
    """Tre puntini quadrati per il bottone "numero personalizzato" accanto agli
    slider. Quadrati e non cerchi: alla stessa scala un cerchio produce rumore
    nell'ombreggiatura per-cella (lo stesso problema che ha bocciato la vecchia
    rotellina), un quadratino no.
    """
    cells = set()
    for x0 in (2, 6, 10):
        for c in range(x0, x0 + 3):
            for r in range(6, 9):
                cells.add((c, r))
    return cells


def _sign(p1, p2, p3):
    return (p1[0] - p3[0]) * (p2[1] - p3[1]) - (p2[0] - p3[0]) * (p1[1] - p3[1])


def _point_in_triangle(pt, v1, v2, v3):
    d1, d2, d3 = _sign(pt, v1, v2), _sign(pt, v2, v3), _sign(pt, v3, v1)
    has_neg = d1 < 0 or d2 < 0 or d3 < 0
    has_pos = d1 > 0 or d2 > 0 or d3 > 0
    return not (has_neg and has_pos)


def restore_cells():
    """Rewind: due triangoli pieni rivolti a sinistra, come il tasto 'indietro'
    di un lettore multimediale — si legge subito come 'torna a una versione
    precedente'. Scartata una prima versione a freccia circolare (anello +
    punta triangolare): tecnicamente pulita ma bocciata a vista dall'utente.
    """
    # Attaccati stavolta (bordo condiviso, non un quasi-tocco che si fonde male
    # come nei tentativi precedenti): la punta di tri1 e la base di tri2 sono
    # sulla stessa colonna (x=7), un confine netto invece di un varco ambiguo.
    #
    # Due triangoli DAVVERO identici, attaccati, danno sempre una larghezza
    # totale pari (2 volte la larghezza di uno) — e una larghezza pari non puo'
    # mai avere margini interi uguali su un canvas dispari (15px). Qui tri2 e'
    # largo 5 invece di 6 (un pixel in meno): la differenza e' invisibile a
    # questa scala (verificato affiancandoli), ma la bbox totale diventa 13
    # (dispari), margini (1,1) su entrambi gli assi — centrata per davvero.
    tri1 = [(13, 3), (13, 12), (7, 7.5)]
    tri2 = [(7, 3), (7, 12), (2, 7.5)]
    cells = set()
    for r in range(SIZE):
        for c in range(SIZE):
            pt = (c + 0.5, r + 0.5)
            if _point_in_triangle(pt, *tri1) or _point_in_triangle(pt, *tri2):
                cells.add((c, r))
    return cells


def render(cells, palette):
    outline, shadow, base, light = (rgb(x) for x in palette)
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    px = img.load()

    # contorno: le celle vuote a contatto con la forma
    border = set()
    for (c, r) in cells:
        for dc in (-1, 0, 1):
            for dr in (-1, 0, 1):
                n = (c + dc, r + dr)
                if n not in cells and 0 <= n[0] < SIZE and 0 <= n[1] < SIZE:
                    border.add(n)

    for (c, r) in border:
        px[c, r] = outline

    for (c, r) in cells:
        # luce dove sopra/a sinistra non c'e' forma, ombra dove sotto/a destra non c'e'
        top_free = (c, r - 1) not in cells
        left_free = (c - 1, r) not in cells
        bottom_free = (c, r + 1) not in cells
        right_free = (c + 1, r) not in cells
        if top_free or left_free:
            px[c, r] = light
        elif bottom_free or right_free:
            px[c, r] = shadow
        else:
            px[c, r] = base

    return img


def main():
    # star_filled/star_outline NON sono nel generatore: l'utente le ha rifatte a
    # mano, e ri-generarle qui le sovrascriverebbe. star_cells() resta nel file
    # solo come riferimento, non viene piu' chiamata da main().
    builders = {
        "plus": plus_cells,
        "settings": settings_cells,
        "folder": folder_cells,
        "ellipsis": ellipsis_cells,
        "restore": restore_cells,
    }
    for name, build in builders.items():
        img = render(build(), PALETTES[name])
        path = OUT_DIR + name + ".png"
        img.save(path)
        print("scritto", path)


if __name__ == "__main__":
    main()
