#!/usr/bin/env python3
"""Remove the one Mojmap/SRG collision present in Minecraft/Forge 1.16.1."""
import sys
import zipfile

source, output = sys.argv[1:3]
with zipfile.ZipFile(source) as archive:
    entries = {name: archive.read(name) for name in archive.namelist()}

lines = entries["mappings/mappings.tiny"].decode().splitlines()
owner = None
changed = False
for index, line in enumerate(lines):
    columns = line.split("\t")
    if columns[0] == "c":
        owner = columns[1]
    elif owner == "dng" and len(columns) >= 6 and columns[1:5] == ["m", "()I", "e", "method_25364"]:
        columns[5] = "getWidgetHeightCompat"
        lines[index] = "\t".join(columns)
        changed = True

if not changed:
    raise SystemExit("expected dng.e()I mapping was not found")
entries["mappings/mappings.tiny"] = ("\n".join(lines) + "\n").encode()
with zipfile.ZipFile(output, "w", zipfile.ZIP_DEFLATED) as archive:
    for name, data in entries.items():
        archive.writestr(name, data)
