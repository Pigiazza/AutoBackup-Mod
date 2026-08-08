package com.autobackup.backup;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Compat NBT per level.dat: in questa fascia di versioni {@code CompoundTag.getCompound}
 * restituisce {@code Optional<CompoundTag>} invece del tag diretto.
 */
final class LevelDatCompat {
    private LevelDatCompat() {
    }

    static void rename(Path worldDir, String newName) throws IOException {
        Path levelDat = worldDir.resolve("level.dat");
        CompoundTag root = NbtIo.readCompressed(levelDat, NbtAccounter.unlimitedHeap());
        CompoundTag data = root.getCompound("Data")
                .orElseThrow(() -> new IOException("level.dat non valido: manca il tag \"Data\""));
        data.putString("LevelName", newName);
        NbtIo.writeCompressed(root, levelDat);
    }
}
