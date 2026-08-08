package com.autobackup.backup;

import com.autobackup.platform.Platform;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Motore di backup reale: crea/elenca/ripristina/elimina backup dei mondi come file zip
 * sotto {@code <gameDir>/backups/<mondo>/backup_<numero>_<timestamp>[_man][_fav].zip}.
 *
 * <p>Sia lo stato "preferito" ({@code _fav}) sia l'origine manuale ({@code _man}) sono
 * codificati nel nome del file, così non serve un file di metadati separato da tenere
 * sincronizzato. I file vecchi senza suffissi restano leggibili: vengono letti come
 * backup automatici e non preferiti.
 */
public final class BackupManager {
    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final Pattern FILE_PATTERN = Pattern.compile("backup_(\\d+)_(\\d{14})(_man)?(_fav)?\\.zip");

    private BackupManager() {
    }

    /**
     * @param manual creato dal giocatore col bottone "+" invece che dallo scheduler.
     *               Può essere escluso dalla pulizia automatica, vedi
     *               {@link #enforceMaxBackups(String, int, boolean)}.
     */
    public static final class BackupInfo {
        private final String worldName; private final int number; private final LocalDateTime createdAt;
        private final boolean manual; private final boolean favorite; private final Path zipFile;
        public BackupInfo(String worldName,int number,LocalDateTime createdAt,boolean manual,boolean favorite,Path zipFile){this.worldName=worldName;this.number=number;this.createdAt=createdAt;this.manual=manual;this.favorite=favorite;this.zipFile=zipFile;}
        public String worldName(){return worldName;} public int number(){return number;}
        public LocalDateTime createdAt(){return createdAt;} public boolean manual(){return manual;}
        public boolean favorite(){return favorite;} public Path zipFile(){return zipFile;}
    }

    private static String fileName(int number, LocalDateTime createdAt, boolean manual, boolean favorite) {
        return "backup_" + number + "_" + createdAt.format(FILE_TIME)
                + (manual ? "_man" : "") + (favorite ? "_fav" : "") + ".zip";
    }

    public static Path savesDir() {
        return Platform.get().gameDir().resolve("saves");
    }

    public static Path backupsDir() {
        return Platform.get().gameDir().resolve("backups");
    }

    private static Path worldBackupsDir(String worldName) {
        return backupsDir().resolve(sanitize(worldName));
    }

    public static List<String> listWorlds() {
        Path savesDir = savesDir();
        if (!Files.isDirectory(savesDir)) return Collections.emptyList();
        try (Stream<Path> stream = Files.list(savesDir)) {
            return stream.filter(Files::isDirectory)
                    .map(p -> p.getFileName().toString())
                    .sorted()
                    .collect(Collectors.toList());
        } catch (IOException e) {
            return Collections.emptyList();
        }
    }

    /** Preferiti prima, poi per numero decrescente (più recenti in cima) all'interno di ciascun gruppo. */
    public static List<BackupInfo> listBackups(String worldName) {
        Path dir = worldBackupsDir(worldName);
        if (!Files.isDirectory(dir)) return Collections.emptyList();
        try (Stream<Path> stream = Files.list(dir)) {
            return stream.map(p -> parse(worldName, p))
                    .filter(Objects::nonNull)
                    .sorted(Comparator.comparing(BackupInfo::favorite).reversed()
                            .thenComparing(Comparator.comparingInt(BackupInfo::number).reversed()))
                    .collect(Collectors.toList());
        } catch (IOException e) {
            return Collections.emptyList();
        }
    }

    private static BackupInfo parse(String worldName, Path path) {
        Matcher m = FILE_PATTERN.matcher(path.getFileName().toString());
        if (!m.matches()) return null;
        int number = Integer.parseInt(m.group(1));
        LocalDateTime time = LocalDateTime.parse(m.group(2), FILE_TIME);
        boolean manual = m.group(3) != null;
        boolean favorite = m.group(4) != null;
        return new BackupInfo(worldName, number, time, manual, favorite, path);
    }

    public static int nextNumber(String worldName) {
        return listBackups(worldName).stream().mapToInt(BackupInfo::number).max().orElse(0) + 1;
    }

    /** Dimensione del file zip in formato leggibile (es. "26,4 MB"), o "?" se non leggibile. */
    public static String formatSize(BackupInfo backup) {
        try {
            long bytes = Files.size(backup.zipFile());
            if (bytes < 1024) return bytes + " B";
            if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
            if (bytes < 1024L * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024));
            return String.format("%.2f GB", bytes / (1024.0 * 1024 * 1024));
        } catch (IOException e) {
            return "?";
        }
    }

    /** Somma delle dimensioni di tutti i backup di un mondo, formattata come {@link #formatSize}. */
    public static String formatTotalSize(String worldName) {
        long totalBytes = 0;
        for (BackupInfo backup : listBackups(worldName)) {
            try {
                totalBytes += Files.size(backup.zipFile());
            } catch (IOException ignored) {
                // file non leggibile in questo istante: ignorato nel totale
            }
        }
        if (totalBytes < 1024 * 1024) return String.format("%.1f KB", totalBytes / 1024.0);
        if (totalBytes < 1024L * 1024 * 1024) return String.format("%.1f MB", totalBytes / (1024.0 * 1024));
        return String.format("%.2f GB", totalBytes / (1024.0 * 1024 * 1024));
    }

    /**
     * Crea un nuovo backup zippando la cartella del mondo così com'è ora. Operazione
     * bloccante: da chiamare fuori dal render thread per mondi grandi.
     *
     * @param manual true se lo ha chiesto il giocatore, false se viene dallo scheduler
     */
    public static BackupInfo createBackup(String worldName, boolean manual) throws IOException {
        Path source = savesDir().resolve(worldName);
        if (!Files.isDirectory(source)) {
            throw new IOException("Mondo non trovato: " + worldName);
        }
        int number = nextNumber(worldName);
        LocalDateTime now = LocalDateTime.now();
        Path dir = worldBackupsDir(worldName);
        Files.createDirectories(dir);
        Path zipFile = dir.resolve(fileName(number, now, manual, false));
        try {
            zipDirectory(source, zipFile);
        } catch (IOException e) {
            Files.deleteIfExists(zipFile);
            throw e;
        }
        return new BackupInfo(worldName, number, now, manual, false, zipFile);
    }

    /** I backup preferiti non si eliminano: va prima tolto il preferito. */
    public static void deleteBackup(BackupInfo backup) throws IOException {
        if (backup.favorite()) {
            throw new IOException("Questo backup è tra i preferiti: rimuovilo dai preferiti prima di eliminarlo.");
        }
        Files.deleteIfExists(backup.zipFile());
    }

    public static BackupInfo setFavorite(BackupInfo backup, boolean favorite) throws IOException {
        if (backup.favorite() == favorite) return backup;
        Path newPath = backup.zipFile().resolveSibling(
                fileName(backup.number(), backup.createdAt(), backup.manual(), favorite));
        Files.move(backup.zipFile(), newPath, StandardCopyOption.REPLACE_EXISTING);
        return new BackupInfo(backup.worldName(), backup.number(), backup.createdAt(),
                backup.manual(), favorite, newPath);
    }

    /**
     * Elimina i backup più vecchi oltre il limite indicato.
     *
     * <p>I preferiti non contano nel limite e non vengono mai toccati. Se
     * {@code keepManual} è true valgono le stesse regole per i backup creati a mano
     * dal giocatore: l'idea è che un backup chiesto esplicitamente non debba sparire
     * da solo perché lo scheduler nel frattempo ne ha prodotti altri.
     */
    public static void enforceMaxBackups(String worldName, int max, boolean keepManual) {
        List<BackupInfo> backups = listBackups(worldName).stream()
                .filter(b -> !b.favorite())
                .filter(b -> !(keepManual && b.manual()))
                .collect(Collectors.toList());
        if (max <= 0 || backups.size() <= max) return;
        for (BackupInfo old : backups.subList(max, backups.size())) {
            try {
                deleteBackup(old);
            } catch (IOException ignored) {
                // eliminazione del backup in eccesso non riuscita: verrà ritentata al prossimo giro
            }
        }
    }

    /**
     * Ripristina un backup come nuovo mondo separato, senza toccare l'originale: cartella
     * e nome visualizzato sono entrambi "<mondo> BACKUP (#<numero>)", e l'icona diventa
     * quella della mod invece di quella (se presente) del mondo originale.
     */
    public static Path restoreAsNewWorld(BackupInfo backup) throws IOException {
        String newName = backup.worldName() + " BACKUP (#" + backup.number() + ")";
        Path target = savesDir().resolve(newName);
        if (Files.exists(target)) {
            throw new IOException("Esiste già una cartella \"" + target.getFileName() + "\"");
        }
        Files.createDirectories(target);
        unzip(backup.zipFile(), target);
        // Sovrascrive Data.LevelName in level.dat: e' quello che Minecraft mostra in
        // "Seleziona mondo". Delegato a LevelDatCompat perche' la firma di
        // CompoundTag.getCompound() cambia da una fascia di versioni all'altra.
        LevelDatCompat.rename(target, newName);
        copyModIcon(target);
        return target;
    }

    /**
     * Sostituisce l'icona del mondo (icon.png) con quella della mod, cosi' un mondo
     * ripristinato si riconosce subito in "Seleziona mondo". Non blocca il ripristino se
     * fallisce: il mondo resta comunque utilizzabile, solo senza l'icona personalizzata.
     */
    private static void copyModIcon(Path worldDir) {
        try (InputStream in = BackupManager.class.getResourceAsStream("/autobackup_data/world_icon.png")) {
            if (in != null) {
                Files.copy(in, worldDir.resolve("icon.png"), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            // icona non copiata: ignorato, non e' essenziale al ripristino
        }
    }

    /**
     * {@code session.lock} resta bloccato per tutta la durata in cui il mondo è aperto
     * (è così che Minecraft impedisce di aprire lo stesso mondo due volte): non va
     * incluso nel backup, e non serve comunque per il ripristino.
     */
    private static boolean isSkippedFile(Path path) {
        return path.getFileName().toString().equals("session.lock");
    }

    private static void zipDirectory(Path source, Path zipFile) throws IOException {
        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zipFile));
             Stream<Path> stream = Files.walk(source)) {
            for (Path path : (Iterable<Path>) stream::iterator) {
                if (Files.isDirectory(path) || isSkippedFile(path)) continue;
                String entryName = source.relativize(path).toString().replace('\\', '/');
                try {
                    zos.putNextEntry(new ZipEntry(entryName));
                    Files.copy(path, zos);
                    zos.closeEntry();
                } catch (IOException e) {
                    // file momentaneamente bloccato (es. mentre il mondo è aperto e in scrittura): salta e continua
                }
            }
        }
    }

    private static void unzip(Path zipFile, Path targetDir) throws IOException {
        try (ZipInputStream zis = new ZipInputStream(Files.newInputStream(zipFile))) {
            Path normalizedTarget = targetDir.normalize();
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                Path dest = normalizedTarget.resolve(entry.getName()).normalize();
                if (!dest.startsWith(normalizedTarget)) {
                    continue; // protezione zip-slip: salta voci che uscirebbero dalla cartella di destinazione
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(dest);
                } else {
                    Files.createDirectories(dest.getParent());
                    Files.copy(zis, dest, StandardCopyOption.REPLACE_EXISTING);
                }
                zis.closeEntry();
            }
        }
    }

    private static String sanitize(String name) {
        return name.replaceAll("[\\\\/:*?\"<>|]", "_");
    }
}
