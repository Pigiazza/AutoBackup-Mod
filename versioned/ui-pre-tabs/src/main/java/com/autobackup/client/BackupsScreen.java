package com.autobackup.client;

import com.autobackup.AutoBackupCore;
import com.autobackup.backup.BackupManager;
import com.autobackup.backup.BackupManager.BackupInfo;
import com.autobackup.config.BackupSettings;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Replica manuale della stessa UI per le versioni precedenti alle tab vanilla. */
public class BackupsScreen extends Screen {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final int ICON = 19;
    private final Screen parent;
    private final List<String> worlds;
    private final Set<String> busyWorlds = new HashSet<>();
    private String selectedWorld;
    private int worldStart;
    private int backupStart;

    public BackupsScreen(Screen parent) { this(parent, null); }
    public BackupsScreen(Screen parent, String preferred) {
        super(Texts.translatable("autobackup.backups.title"));
        this.parent = parent;
        this.worlds = BackupManager.listWorlds();
        this.selectedWorld = preferred != null && worlds.contains(preferred) ? preferred
                : worlds.isEmpty() ? null : worlds.get(0);
    }

    @Override protected void init() {
        int perPage = Math.max(1, width / 130);
        if (selectedWorld != null) {
            int selected = worlds.indexOf(selectedWorld);
            worldStart = Math.max(0, Math.min(worldStart, Math.max(0, worlds.size() - perPage)));
            if (selected < worldStart || selected >= worldStart + perPage) worldStart = (selected / perPage) * perPage;
        }
        int end = Math.min(worlds.size(), worldStart + perPage);
        int tabWidth = worlds.isEmpty() ? 130 : Math.min(160, width / Math.max(1, end - worldStart));
        int tabX = (width - tabWidth * Math.max(1, end - worldStart)) / 2;
        for (int i = worldStart; i < end; i++) {
            String world = worlds.get(i);
            Button tab = Buttons.create(Texts.literal(world), b -> { selectedWorld = world; backupStart = 0; refreshCompat(); },
                    tabX + (i - worldStart) * tabWidth, 2, tabWidth, 20);
            tab.active = !world.equals(selectedWorld);
            addRenderableWidget(tab);
        }
        if (worlds.size() > perPage) {
            addRenderableWidget(Buttons.create(Texts.literal("<"), b -> pageWorlds(-perPage), 4, 2, 18, 20));
            addRenderableWidget(Buttons.create(Texts.literal(">"), b -> pageWorlds(perPage), width - 22, 2, 18, 20));
        }

        if (selectedWorld != null) addBackupRows(selectedWorld);
        int doneWidth = 70, gap = 4, total = ICON * 3 + doneWidth + gap * 3;
        int x = width / 2 - total / 2, y = height - 28;
        addRenderableWidget(icon("icon/plus", "autobackup.backups.create", x, y, b -> createBackup(selectedWorld))); x += ICON + gap;
        addRenderableWidget(icon("icon/folder", "autobackup.backups.open_folder", x, y, b -> openBackupsFolder())); x += ICON + gap;
        addRenderableWidget(icon("icon/settings", "autobackup.backups.settings", x, y,
                b -> minecraft.setScreen(new BackupSettingsScreen(this)))); x += ICON + gap;
        addRenderableWidget(Buttons.create(CommonComponents.GUI_DONE, b -> onClose(), x, y, doneWidth, 20));
    }

    private void addBackupRows(String world) {
        List<BackupInfo> backups = BackupManager.listBackups(world);
        int maxRows = Math.max(1, (height - 72) / 26);
        backupStart = Math.max(0, Math.min(backupStart, Math.max(0, backups.size() - maxRows)));
        int end = Math.min(backups.size(), backupStart + maxRows);
        int rowWidth = Math.min(430, width - 20), x = width / 2 - rowWidth / 2, y = 32;
        for (BackupInfo entry : backups.subList(backupStart, end)) {
            AbstractWidget star = icon(entry.favorite() ? "icon/star_filled" : "icon/star_outline",
                    entry.favorite() ? "autobackup.backups.unfavorite" : "autobackup.backups.favorite",
                    x, y, b -> toggleFavorite(world, entry));
            addRenderableWidget(star);
            addRenderableWidget(Buttons.create(Texts.translatable("autobackup.backups.entry", entry.number(),
                            entry.createdAt().format(TIME_FORMAT), BackupManager.formatSize(entry)), b -> {},
                    x + 25, y, rowWidth - 75, 20)).active = false;
            addRenderableWidget(icon("icon/restore", "autobackup.backups.restore", x + rowWidth - 44, y,
                    b -> restoreBackup(world, entry)));
            AbstractWidget trash = icon("icon/trash", "autobackup.backups.delete", x + rowWidth - 19, y,
                    b -> deleteBackup(world, entry));
            trash.active = !entry.favorite(); addRenderableWidget(trash);
            y += 26;
        }
        if (backups.size() > maxRows) {
            addRenderableWidget(Buttons.create(Texts.literal("<"), b -> pageBackups(-maxRows, backups.size(), maxRows),
                    width / 2 - 64, height - 52, 60, 20));
            addRenderableWidget(Buttons.create(Texts.literal(">"), b -> pageBackups(maxRows, backups.size(), maxRows),
                    width / 2 + 4, height - 52, 60, 20));
        }
    }

    private AbstractWidget icon(String path, String key, int x, int y, Button.OnPress press) {
        AbstractWidget button = IconButtons.create(Texts.translatable(key), press, path, ICON);
        IconLayout.place(button, ICON, x, y); return button;
    }
    private void refreshCompat() { clearWidgets(); init(); }
    private void pageWorlds(int delta) { worldStart = Math.max(0, Math.min(worlds.size() - 1, worldStart + delta)); selectedWorld = worlds.get(worldStart); refreshCompat(); }
    private void pageBackups(int delta, int count, int rows) { backupStart = Math.max(0, Math.min(Math.max(0, count - rows), backupStart + delta)); refreshCompat(); }

    private void createBackup(String world) { if (world == null || !busyWorlds.add(world)) return; refreshCompat(); runAsync(world, () -> { BackupInfo i=BackupManager.createBackup(world,true); BackupManager.enforceMaxBackups(world, BackupSettings.get().maxBackups, BackupSettings.get().keepManualBackups); return i; }); }
    private void restoreBackup(String world, BackupInfo info) { if (!busyWorlds.add(world)) return; refreshCompat(); runAsync(world, () -> BackupManager.restoreAsNewWorld(info)); }
    private void toggleFavorite(String world, BackupInfo info) { try { BackupManager.setFavorite(info,!info.favorite()); } catch(IOException e){ AutoBackupCore.LOGGER.warn("Preferito",e); } refreshCompat(); }
    private void deleteBackup(String world, BackupInfo info) { minecraft.setScreen(new ConfirmScreen(ok -> { if(ok) try { BackupManager.deleteBackup(info); } catch(IOException e){ AutoBackupCore.LOGGER.warn("Eliminazione",e); } minecraft.setScreen(this); refreshCompat(); }, Texts.translatable("autobackup.backups.delete_confirm.title"), Texts.translatable("autobackup.backups.delete_confirm.message",info.number(),world))); }
    private interface IoTask<T>{T run() throws IOException;}
    private <T> void runAsync(String world, IoTask<T> task){Thread t=new Thread(() -> {try{task.run();}catch(IOException e){AutoBackupCore.LOGGER.warn("Operazione backup",e);}finally{minecraft.execute(() -> {busyWorlds.remove(world);if(minecraft.screen==this)refreshCompat();});}},"autobackup-ui-task");t.setDaemon(true);t.start();}
    private void openBackupsFolder(){try{Path d=BackupManager.backupsDir();Files.createDirectories(d);String os=System.getProperty("os.name","").toLowerCase();new ProcessBuilder(os.contains("mac")?"open":os.contains("win")?"explorer.exe":"xdg-open",d.toString()).start();}catch(IOException e){AutoBackupCore.LOGGER.warn("Cartella backup",e);}}

    @Override public void render(PoseStack pose,int mouseX,int mouseY,float delta){super.render(pose,mouseX,mouseY,delta);if(worlds.isEmpty())drawCenteredString(pose,font,Texts.translatable("autobackup.backups.no_worlds"),width/2,height/2,0xA0A0A0);}
    @Override public void onClose(){if(minecraft!=null)minecraft.setScreen(parent);}
}
