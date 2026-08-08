package com.autobackup.backup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import java.io.*;
import java.nio.file.Path;
final class LevelDatCompat {
    private LevelDatCompat() {}
    static void rename(Path worldDir,String newName) throws IOException {
        File file=worldDir.resolve("level.dat").toFile(); CompoundTag root;
        try(InputStream in=new BufferedInputStream(new FileInputStream(file))){root=NbtIo.readCompressed(in);}
        root.getCompound("Data").putString("LevelName",newName);
        try(OutputStream out=new BufferedOutputStream(new FileOutputStream(file))){NbtIo.writeCompressed(root,out);}
    }
}
