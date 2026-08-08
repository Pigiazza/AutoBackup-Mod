#!/usr/bin/env python3
"""Project Mojang 1.14.4 names onto older 1.14.x intermediary mappings.

Mojang published official mappings starting at 1.14.4. Fabric intermediary IDs are
stable across these adjacent releases, so shared classes/members can retain the exact
Mojmap source names while their per-release obfuscated names come from Yarn's official
->intermediary table. Members absent in 1.14.4 keep their Yarn name; Auto Backup does
not reference such version-exclusive members.
"""
import sys, zipfile

target_jar, reference_jar, output_jar = sys.argv[1:]

def read(jar):
    with zipfile.ZipFile(jar) as z:
        return z.read("mappings/mappings.tiny").decode().splitlines()

reference = read(reference_jar)
class_names = {}
member_names = {}
owner = None
for line in reference[1:]:
    cols = line.split("\t")
    if cols[0] == "c":
        owner = cols[2]
        class_names[owner] = cols[3]
    elif cols[0] == "" and len(cols) >= 6 and cols[1] in ("f", "m"):
        member_names[(owner, cols[1], cols[4])] = cols[5]

target = read(target_jar)
result = [target[0]]
owner = None
used_members = set()
for line in target[1:]:
    cols = line.split("\t")
    if cols[0] == "c":
        owner = cols[1]
        if owner in class_names:
            cols[2] = class_names[owner]
        else:
            cols[2] = owner
    elif cols[0] == "" and len(cols) >= 5 and cols[1] in ("f", "m"):
        original_name = cols[4]
        replacement = member_names.get((owner, cols[1], cols[3]))
        if replacement:
            cols[4] = replacement
        signature = (owner, cols[1], cols[2], cols[4])
        if signature in used_members:
            cols[4] = original_name
            signature = (owner, cols[1], cols[2], cols[4])
        used_members.add(signature)
    result.append("\t".join(cols))

with zipfile.ZipFile(output_jar, "w", zipfile.ZIP_DEFLATED) as z:
    z.writestr("mappings/mappings.tiny", "\n".join(result) + "\n")
