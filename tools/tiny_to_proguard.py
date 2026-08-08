#!/usr/bin/env python3
"""Convert this project's official/intermediary/named Tiny mappings to ProGuard."""
import re
import sys
import zipfile

source, output = sys.argv[1:3]
with zipfile.ZipFile(source) as archive:
    lines = archive.read("mappings/mappings.tiny").decode().splitlines()

classes = {}
for line in lines[1:]:
    columns = line.split("\t")
    if columns[0] == "c":
        classes[columns[1]] = columns[3]

primitive = {"V": "void", "Z": "boolean", "B": "byte", "C": "char", "S": "short",
             "I": "int", "J": "long", "F": "float", "D": "double"}

def java_type(descriptor, offset=0):
    arrays = 0
    while descriptor[offset] == "[":
        arrays += 1
        offset += 1
    if descriptor[offset] == "L":
        end = descriptor.index(";", offset)
        value = classes.get(descriptor[offset + 1:end], descriptor[offset + 1:end]).replace("/", ".")
        offset = end + 1
    else:
        value = primitive[descriptor[offset]]
        offset += 1
    return value + "[]" * arrays, offset

result = []
owner = None
for line in lines[1:]:
    columns = line.split("\t")
    if columns[0] == "c":
        owner = columns[1]
        result.append(f"{columns[3].replace('/', '.')} -> {columns[1].replace('/', '.')}:" )
    elif columns[0] == "" and len(columns) >= 6 and columns[1] in ("f", "m"):
        kind, descriptor, official, named = columns[1], columns[2], columns[3], columns[5]
        if kind == "f":
            field_type, _ = java_type(descriptor)
            result.append(f"    {field_type} {named} -> {official}")
        elif named not in ("<init>", "<clinit>"):
            close = descriptor.index(")")
            args = []
            offset = 1
            while offset < close:
                value, offset = java_type(descriptor, offset)
                args.append(value)
            returns, _ = java_type(descriptor, close + 1)
            result.append(f"    {returns} {named}({','.join(args)}) -> {official}")

with open(output, "w", encoding="utf-8") as target:
    target.write("\n".join(result) + "\n")
