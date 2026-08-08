#!/usr/bin/env python3
"""Matrice versione-MC -> versioni dei loader, dai maven-metadata scaricati.

Fase 1 = fascia moderna (1.20.1 -> 26.2), dove il naming degli artefatti e' regolare:
  - fabric-api: "0.141.6+1.21.11"           (suffisso = versione MC esatta)
  - neoforge:   "21.11.45" per MC 1.21.11   (X.Y.patch, dove MC = 1.X.Y)
  - forge:      "1.21.11-61.1.14"           (prefisso = versione MC esatta)

La fascia legacy (<=1.19.4) e' esclusa apposta: li' Fabric API usa "0.x.y+build.NNN"
senza alcun marcatore di versione MC, quindi la mappatura non e' deducibile dal
maven-metadata e va risolta da un'altra fonte.
"""
import re
import json

MODERN = [
    "26.2", "26.1.2", "26.1.1", "26.1",
    "1.21.11", "1.21.10", "1.21.9", "1.21.8", "1.21.7", "1.21.6",
    "1.21.5", "1.21.4", "1.21.3", "1.21.2", "1.21.1", "1.21",
    "1.20.6", "1.20.5", "1.20.4", "1.20.3", "1.20.2", "1.20.1", "1.20",
]


def versions(path):
    return re.findall(r"<version>([^<]+)</version>", open(path).read())


def numeric_key(v):
    return ([int(n) for n in re.findall(r"\d+", v)], v)


def newest(cands, stable_only=True):
    """Preferisce le release stabili; ripiega sulle beta solo se non c'e' altro."""
    if not cands:
        return None
    if stable_only:
        stable = [c for c in cands if not re.search(r"beta|alpha|rc|pre", c, re.I)]
        if stable:
            cands = stable
    return sorted(cands, key=numeric_key)[-1]


def mc_parts(mc):
    """Prefisso della versione NeoForge corrispondente a una versione MC.

    NeoForge droppa il "1." e aggiunge un numero di patch proprio:
      MC 1.21.11 -> 21.11.<patch>   |  MC 1.21   -> 21.0.<patch>
      MC 26.1.2  -> 26.1.2.<patch>  |  MC 26.1   -> 26.1.0.<patch>
    Il padding a zero e' obbligatorio: senza, il prefisso "26.1." matcherebbe
    anche 26.1.1 e 26.1.2, e "21." matcherebbe 21.11 quando si cerca 1.21.
    """
    nums = mc.split(".")
    if mc.startswith("1."):
        major = int(nums[1])
        minor = int(nums[2]) if len(nums) > 2 else 0
        return f"{major}.{minor}."
    # nuovo schema (26.x): la versione MC va portata a tre componenti
    while len(nums) < 3:
        nums.append("0")
    return ".".join(nums) + "."


def fabric_api_for(mc, all_versions):
    return newest([v for v in all_versions if v.endswith("+" + mc)])


def neoforge_for(mc, all_versions):
    prefix = mc_parts(mc)
    return newest([v for v in all_versions if v.startswith(prefix)])


def forge_for(mc, all_versions):
    return newest([v for v in all_versions if v.startswith(mc + "-")])


fabric_api = versions("fabricapi.xml")
neoforge = versions("neoforge.xml")
forge = versions("forge.xml")

def java_for(mc):
    """Versione di Java richiesta dal client Minecraft.

    Compilare con un release superiore produce class file che quella versione di
    Minecraft non riesce a caricare, quindi non e' un dettaglio cosmetico:
      1.20.5 e successive -> 21
      1.18   .. 1.20.4    -> 17
      1.17.x              -> 16
      fino a 1.16.5       -> 8
    """
    if not mc.startswith("1."):
        return 25                      # Minecraft 26.1+ richiede Java 25
    parts = [int(n) for n in mc.split(".")[1:]]
    major = parts[0]
    minor = parts[1] if len(parts) > 1 else 0
    if major > 20 or (major == 20 and minor >= 5):
        return 21
    if major >= 18:
        return 17
    if major == 17:
        return 16
    return 8


rows = [{
    "mc": mc,
    "java": java_for(mc),
    "fabric_api": fabric_api_for(mc, fabric_api),
    "neoforge": neoforge_for(mc, neoforge),
    "forge": forge_for(mc, forge),
} for mc in MODERN]

json.dump(rows, open("matrix.json", "w"), indent=2)

hdr = f"{'MC':<9} {'JAVA':<5} {'FABRIC-API':<22} {'NEOFORGE':<16} {'FORGE'}"
print(hdr)
print("-" * len(hdr))
for r in rows:
    print(f"{r['mc']:<9} {r['java']:<5} {str(r['fabric_api'] or '-'):<22} "
          f"{str(r['neoforge'] or '-'):<16} {r['forge'] or '-'}")

n_f = sum(1 for r in rows if r["fabric_api"])
n_n = sum(1 for r in rows if r["neoforge"])
n_g = sum(1 for r in rows if r["forge"])
print(f"\nversioni in fascia moderna: {len(rows)}")
print(f"buildabili -> fabric {n_f}, neoforge {n_n}, forge {n_g}")
print(f"totale jar attesi (quilt = copia del jar fabric): {n_f * 2 + n_n + n_g}")
