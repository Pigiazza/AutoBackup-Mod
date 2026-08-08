package com.autobackup.backup;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Compat NBT per level.dat: in questa fascia di versioni {@code NbtIo.readCompressed}/
 * {@code writeCompressed} prendono un {@code File} (non un {@code Path}) e non hanno
 * il parametro {@code NbtAccounter} (limite di lettura, aggiunto piu' avanti).
 */
final class LevelDatCompat {
    private LevelDatCompat() {
    }

    static void rename(Path worldDir, String newName) throws IOException {
        java.io.File levelDat = worldDir.resolve("level.dat").toFile();
        CompoundTag root = NbtIo.readCompressed(levelDat);
        CompoundTag data = root.getCompound("Data");
        data.putString("LevelName", newName);
        NbtIo.writeCompressed(root, levelDat);
    }
}
