#!/usr/bin/env python3
"""Build intermediary->Mojmap mappings by matching stable 1.14.x obfuscated IDs."""
import re, sys, zipfile

intermediary_jar, reference_jar, output_jar = sys.argv[1:]

def read(jar):
    with zipfile.ZipFile(jar) as z:
        return z.read("mappings/mappings.tiny").decode().splitlines()

classes = {}
members = {}
owner = None
for line in read(reference_jar)[1:]:
    c = line.split("\t")
    if c[0] == "c":
        owner = c[1]
        classes[owner] = c[3]
    elif c[0] == "" and len(c) >= 6 and c[1] in ("f", "m"):
        members[(owner, c[1], c[2], c[3])] = c[5]

base = read(intermediary_jar)
official_to_intermediary = {}
for line in base[1:]:
    c = line.split("\t")
    if c[0] == "c":
        official_to_intermediary[c[1]] = c[2]

def descriptor_to_intermediary(desc):
    return re.sub(r"L([^;]+);", lambda m: "L" + official_to_intermediary.get(m.group(1), m.group(1)) + ";", desc)

out = ["tiny\t2\t0\tintermediary\tnamed"]
owner_official = owner_intermediary = None
used = set()
for line in base[1:]:
    c = line.split("\t")
    if c[0] == "c":
        owner_official, owner_intermediary = c[1], c[2]
        out.append("c\t%s\t%s" % (owner_intermediary, classes.get(owner_official, owner_intermediary)))
    elif c[0] == "" and len(c) >= 5 and c[1] in ("f", "m"):
        kind, desc, official_name, intermediary_name = c[1:5]
        named = members.get((owner_official, kind, desc, official_name), intermediary_name)
        mapped_desc = descriptor_to_intermediary(desc)
        signature = (owner_intermediary, kind, mapped_desc, named)
        if signature in used:
            named = intermediary_name
            signature = (owner_intermediary, kind, mapped_desc, named)
        used.add(signature)
        out.append("\t%s\t%s\t%s\t%s" % (kind, mapped_desc, intermediary_name, named))

with zipfile.ZipFile(output_jar, "w", zipfile.ZIP_DEFLATED) as z:
    z.writestr("mappings/mappings.tiny", "\n".join(out) + "\n")
