#!/usr/bin/env python3
"""Project 1.14.4 Mojmap names to older patches through stable Yarn names."""
import os, re, sys, zipfile

target_yarn_jar, reference_yarn_jar, reference_mojmap_jar, output_jar = sys.argv[1:5]
target_intermediary_jar = sys.argv[5] if len(sys.argv) > 5 else None

source_identifiers = set()
for root in ("common", "versioned", "fabric", "forge"):
    for directory, _, files in os.walk(root):
        for filename in files:
            if filename.endswith(".java"):
                with open(os.path.join(directory, filename), encoding="utf-8") as source:
                    source_identifiers.update(re.findall(r"[A-Za-z_$][A-Za-z0-9_$]*", source.read()))

def read(jar):
    with zipfile.ZipFile(jar) as z:
        return z.read("mappings/mappings.tiny").decode().splitlines()

def parse_inter_named(lines):
    sample = [l.split("\t") for l in lines[1:] if l.startswith("c\t")]
    reversed_legacy = sum("/class_" in c[2] for c in sample) > sum("/class_" in c[1] for c in sample)
    classes, members = {}, []
    owner = None
    for line in lines[1:]:
        c = line.split("\t")
        if c[0] == "c":
            owner = c[2] if reversed_legacy else c[1]
            classes[owner] = c[1] if reversed_legacy else c[2]
        elif c[0] == "" and len(c) >= 5 and c[1] in ("f", "m"):
            if reversed_legacy:
                members.append((owner, c[1], c[2], c[4], c[3]))
            else:
                members.append((owner, c[1], c[2], c[3], c[4]))
    return classes, members, reversed_legacy

ref_yarn_classes, ref_yarn_members, _ = parse_inter_named(read(reference_yarn_jar))

# Reference Mojmap is official/intermediary/named.
ref_moj_classes, ref_moj_members = {}, {}
owner = None
for line in read(reference_mojmap_jar)[1:]:
    c = line.split("\t")
    if c[0] == "c":
        owner = c[2]; ref_moj_classes[owner] = c[3]
    elif c[0] == "" and len(c) >= 6 and c[1] in ("f", "m"):
        ref_moj_members[(owner, c[1], c[4])] = c[5]

def remap_desc(desc, classes):
    return re.sub(r"L([^;]+);", lambda m: "L" + classes.get(m.group(1), m.group(1)) + ";", desc)

yarn_class_to_moj = {y: ref_moj_classes[i] for i, y in ref_yarn_classes.items() if i in ref_moj_classes}
moj_class_names = set(ref_moj_classes.values())
legacy_class_aliases = {
    "net/minecraft/client/gui/screen/PauseScreen": "net/minecraft/client/gui/screens/PauseScreen",
}
yarn_member_to_moj = {}
for owner_i, kind, desc_i, inter_name, yarn_name in ref_yarn_members:
    moj = ref_moj_members.get((owner_i, kind, inter_name))
    if moj:
        key = (ref_yarn_classes.get(owner_i, owner_i), kind,
               remap_desc(desc_i, ref_yarn_classes), yarn_name)
        yarn_member_to_moj[key] = moj

target = read(target_yarn_jar)
target_classes, _, target_reversed = parse_inter_named(target)
target_yarn_to_inter = {v: k for k, v in target_classes.items()}
target_official_to_inter = {}
target_inter_to_official = {}
target_member_official = {}
if target_intermediary_jar:
    intermediary_lines = read(target_intermediary_jar)[1:]
    for line in intermediary_lines:
        c = line.split("\t")
        if c[0] == "c":
            target_official_to_inter[c[1]] = c[2]
            target_inter_to_official[c[2]] = c[1]
    intermediary_owner = None
    for line in intermediary_lines:
        c = line.split("\t")
        if c[0] == "c":
            intermediary_owner = c[2]
        elif c[0] == "" and len(c) >= 5 and c[1] in ("f", "m"):
            desc_inter = remap_desc(c[2], target_official_to_inter)
            target_member_official[(intermediary_owner, c[1], desc_inter, c[4])] = (c[2], c[3])
legacy_descriptor_to_inter = dict(target_yarn_to_inter)
legacy_descriptor_to_inter.update(target_official_to_inter)
legacy_descriptor_to_inter.update({
    "net/minecraft/client/gui/Screen": target_yarn_to_inter.get("net/minecraft/client/gui/screen/Screen", "net/minecraft/class_437"),
})
out = ["tiny\t2\t0\tofficial\tintermediary\tnamed"]
owner_i = owner_yarn = None
used = set()
used_classes = set()
for line in target[1:]:
    c = line.split("\t")
    if c[0] == "c":
        owner_i, owner_yarn = (c[2], c[1]) if target_reversed else (c[1], c[2])
        named_class = legacy_class_aliases.get(owner_yarn, yarn_class_to_moj.get(owner_yarn,
                ref_moj_classes.get(owner_i, owner_yarn if owner_yarn in moj_class_names else owner_i)))
        inner_simple = named_class.rsplit("$", 1)[-1] if "$" in named_class else ""
        if "$" in owner_i and inner_simple not in source_identifiers:
            named_class = owner_i
        source_anon = re.search(r"\$(\d+)$", owner_i)
        target_anon = re.search(r"\$(\d+)$", named_class)
        if source_anon and target_anon and source_anon.group(1) != target_anon.group(1):
            named_class = owner_i
        if named_class in used_classes:
            named_class = owner_i
        used_classes.add(named_class)
        out.append("c\t%s\t%s\t%s" % (target_inter_to_official.get(owner_i, owner_i), owner_i, named_class))
    elif c[0] == "" and len(c) >= 5 and c[1] in ("f", "m"):
        kind = c[1]
        if target_reversed:
            desc_i = remap_desc(c[2], legacy_descriptor_to_inter)
            yarn_name, inter_name = c[3], c[4]
            desc_yarn = remap_desc(desc_i, target_classes)
        else:
            desc_i, inter_name, yarn_name = c[2:5]
            desc_yarn = remap_desc(desc_i, target_classes)
        key = (owner_yarn, kind, desc_yarn, yarn_name)
        named = yarn_member_to_moj.get(key, ref_moj_members.get((owner_i, kind, inter_name),
                yarn_name if yarn_name in source_identifiers else inter_name))
        if named not in source_identifiers and named not in ("<init>", "<clinit>"):
            named = inter_name
        signature = (owner_i, kind, desc_i, named)
        if signature in used:
            named = inter_name
            signature = (owner_i, kind, desc_i, named)
        used.add(signature)
        desc_official, official_name = target_member_official.get(
                (owner_i, kind, desc_i, inter_name), (remap_desc(desc_i, target_inter_to_official), inter_name))
        out.append("\t%s\t%s\t%s\t%s\t%s" % (kind, desc_official, official_name, inter_name, named))

with zipfile.ZipFile(output_jar, "w", zipfile.ZIP_DEFLATED) as z:
    z.writestr("mappings/mappings.tiny", "\n".join(out) + "\n")
