package com.autobackup.client;

import com.autobackup.AutoBackupCore;
import com.autobackup.backup.BackupManager;
import com.autobackup.backup.BackupManager.BackupInfo;
import com.autobackup.config.BackupSettings;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.tabs.GridLayoutTab;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Files;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Schermata "Backups": una tab vanilla per ogni mondo (stessa {@link TabNavigationBar}
 * usata dalla schermata di creazione mondo), sotto la lista dei backup reali del mondo
 * selezionato, numerati, con data/ora e azioni Ripristina/Elimina. I dati vengono
 * letti/scritti da {@link BackupManager}.
 */
public class BackupsScreen extends Screen {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final int TAB_HEIGHT = 24;
    private static final int PAGER_HEIGHT = 16;
    private static final int MIN_TAB_WIDTH = 130;
    private static final int FOOTER_HEIGHT = 36;

    private final Screen parent;
    private final List<String> worlds;
    private final Map<String, Integer> backupPageStartByWorld = new HashMap<>();
    private final Set<String> busyWorlds = new HashSet<>();

    private final TabManager tabManager = new TabManager(this::addRenderableWidget, this::removeWidget);
    private TabNavigationBar tabNavigation;
    private String selectedWorld;
    private int tabPageStart = 0;
    private boolean paged = false;
    private boolean firstInit = true;

    public BackupsScreen(Screen parent) {
        this(parent, null);
    }

    /** @param preferredWorld selezionata all'apertura se presente tra i mondi trovati (es. il mondo in cui si sta giocando). */
    public BackupsScreen(Screen parent, String preferredWorld) {
        super(Component.translatable("autobackup.backups.title"));
        this.parent = parent;
        this.worlds = BackupManager.listWorlds();
        if (preferredWorld != null && worlds.contains(preferredWorld)) {
            this.selectedWorld = preferredWorld;
        } else {
            this.selectedWorld = worlds.isEmpty() ? null : worlds.get(0);
        }
    }

    @Override
    protected void init() {
        int tabsPerPage = tabsPerPage();
        this.paged = worlds.size() > tabsPerPage;
        int maxStart = Math.max(0, worlds.size() - tabsPerPage);
        if (firstInit && selectedWorld != null) {
            int index = worlds.indexOf(selectedWorld);
            if (index >= 0) this.tabPageStart = (index / tabsPerPage) * tabsPerPage;
        }
        firstInit = false;
        this.tabPageStart = Math.max(0, Math.min(tabPageStart, maxStart));

        if (!worlds.isEmpty()) {
            int pageEnd = paged ? Math.min(tabPageStart + tabsPerPage, worlds.size()) : worlds.size();
            List<String> pageWorlds = paged ? worlds.subList(tabPageStart, pageEnd) : worlds;
            int maxRows = maxVisibleRows();

            List<Tab> tabs = new ArrayList<>();
            int selectIndex = 0;
            for (int i = 0; i < pageWorlds.size(); i++) {
                String world = pageWorlds.get(i);
                tabs.add(new WorldTab(world, maxRows));
                if (world.equals(selectedWorld)) selectIndex = i;
            }
            this.tabNavigation = TabNavigationBar.builder(tabManager, this.width)
                    .addTabs(tabs.toArray(new Tab[0]))
                    .build();
            this.addRenderableWidget(tabNavigation);
            tabNavigation.selectTab(selectIndex, false);
            this.selectedWorld = pageWorlds.get(selectIndex);

            if (paged) {
                int centerX = this.width / 2;
                int py = TAB_HEIGHT + 1;
                this.addRenderableWidget(Button.builder(Component.literal("<"), b -> pageBy(-tabsPerPage))
                        .pos(centerX - 90, py).size(18, PAGER_HEIGHT).build());
                this.addRenderableWidget(Button.builder(Component.literal(">"), b -> pageBy(tabsPerPage))
                        .pos(centerX + 72, py).size(18, PAGER_HEIGHT).build());
            }
        }

        int bw1 = 140, bw2 = 100, bw3 = 100, bw4 = 70, gap = 4;
        int totalBottom = bw1 + bw2 + bw3 + bw4 + gap * 3;
        int bx = this.width / 2 - totalBottom / 2;
        int by = this.height - 28;

        this.addRenderableWidget(Button.builder(Component.translatable("autobackup.backups.create"), b -> {
                    Tab current = tabManager.getCurrentTab();
                    if (current instanceof WorldTab worldTab) {
                        createBackup(worldTab.worldName);
                    }
                })
                .pos(bx, by).size(bw1, 20).build());
        bx += bw1 + gap;

        this.addRenderableWidget(Button.builder(Component.translatable("autobackup.backups.open_folder"),
                        b -> openBackupsFolder())
                .pos(bx, by).size(bw2, 20).build());
        bx += bw2 + gap;

        this.addRenderableWidget(Button.builder(Component.translatable("autobackup.backups.settings"),
                        b -> this.minecraft.setScreen(new BackupSettingsScreen(this)))
                .pos(bx, by).size(bw3, 20).build());
        bx += bw3 + gap;

        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose())
                .pos(bx, by).size(bw4, 20).build());

        this.repositionElements();
    }

    @Override
    protected void repositionElements() {
        if (this.tabNavigation != null) {
            this.tabNavigation.setWidth(this.width);
            this.tabNavigation.arrangeElements();
            int top = TAB_HEIGHT + (this.paged ? PAGER_HEIGHT : 0);
            this.tabManager.setTabArea(new ScreenRectangle(0, top, this.width, this.height - top - FOOTER_HEIGHT));
        }
    }

    private int tabsPerPage() {
        return Math.max(1, this.width / MIN_TAB_WIDTH);
    }

    private void pageBy(int delta) {
        if (worlds.isEmpty()) return;
        int tabsPerPage = tabsPerPage();
        int maxStart = Math.max(0, worlds.size() - tabsPerPage);
        this.tabPageStart = Math.max(0, Math.min(maxStart, tabPageStart + delta));
        this.selectedWorld = worlds.get(tabPageStart);
        this.rebuildWidgets();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (paged && mouseY < TAB_HEIGHT + PAGER_HEIGHT) {
            pageBy(verticalAmount < 0 ? 1 : -1);
            return true;
        }
        if (tabManager.getCurrentTab() instanceof WorldTab worldTab) {
            List<BackupInfo> backups = BackupManager.listBackups(worldTab.worldName);
            int maxRows = maxVisibleRows();
            if (backups.size() > maxRows) {
                pageBackupsBy(worldTab.worldName, verticalAmount < 0 ? 1 : -1, backups.size(), maxRows);
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    /** Quante righe di backup entrano nell'area di contenuto della tab, lasciando spazio a un'eventuale paginazione. */
    private int maxVisibleRows() {
        int top = TAB_HEIGHT + (paged ? PAGER_HEIGHT : 0);
        int contentHeight = this.height - top - FOOTER_HEIGHT;
        int rowHeight = 26;
        return Math.max(1, contentHeight / rowHeight - 1);
    }

    private void pageBackupsBy(String worldName, int delta, int totalCount, int maxRows) {
        int maxStart = Math.max(0, totalCount - maxRows);
        int current = backupPageStartByWorld.getOrDefault(worldName, 0);
        backupPageStartByWorld.put(worldName, Math.max(0, Math.min(maxStart, current + delta)));
        this.selectedWorld = worldName;
        this.rebuildWidgets();
    }

    private void createBackup(String worldName) {
        if (!busyWorlds.add(worldName)) return;
        this.selectedWorld = worldName;
        this.rebuildWidgets();
        runAsync(worldName, () -> {
            BackupInfo info = BackupManager.createBackup(worldName);
            BackupManager.enforceMaxBackups(worldName, BackupSettings.get().maxBackups);
            BackupToasts.notifyBackupCreated(worldName, info.number());
            return info;
        }, "Backup di \"" + worldName + "\" creato");
    }

    private void deleteBackup(String worldName, BackupInfo backup) {
        this.selectedWorld = worldName;
        this.minecraft.setScreen(new ConfirmScreen(confirmed -> {
                    if (confirmed) {
                        try {
                            BackupManager.deleteBackup(backup);
                        } catch (IOException e) {
                            AutoBackupCore.LOGGER.warn("Eliminazione backup fallita", e);
                        }
                    }
                    this.minecraft.setScreen(this);
                    this.rebuildWidgets();
                },
                Component.translatable("autobackup.backups.delete_confirm.title"),
                Component.translatable("autobackup.backups.delete_confirm.message", backup.number(), worldName)));
    }

    private void toggleFavorite(String worldName, BackupInfo backup) {
        try {
            BackupManager.setFavorite(backup, !backup.favorite());
        } catch (IOException e) {
            AutoBackupCore.LOGGER.warn("Impossibile cambiare lo stato preferito del backup", e);
        }
        this.selectedWorld = worldName;
        this.rebuildWidgets();
    }

    private void restoreBackup(String worldName, BackupInfo backup) {
        if (!busyWorlds.add(worldName)) return;
        this.selectedWorld = worldName;
        this.rebuildWidgets();
        runAsync(worldName, () -> BackupManager.restoreAsNewWorld(backup),
                "Backup #" + backup.number() + " di \"" + worldName + "\" ripristinato come nuovo mondo");
    }

    private interface IoTask<T> {
        T run() throws IOException;
    }

    private <T> void runAsync(String worldName, IoTask<T> task, String successMessage) {
        Thread thread = new Thread(() -> {
            try {
                task.run();
                AutoBackupCore.LOGGER.info(successMessage);
            } catch (IOException e) {
                AutoBackupCore.LOGGER.warn("Operazione di backup fallita per \"{}\"", worldName, e);
            } finally {
                if (this.minecraft != null) {
                    this.minecraft.execute(() -> {
                        busyWorlds.remove(worldName);
                        if (this.minecraft.screen == this) {
                            this.rebuildWidgets();
                        }
                    });
                }
            }
        }, "autobackup-ui-task");
        thread.setDaemon(true);
        thread.start();
    }

    private void openBackupsFolder() {
        try {
            Files.createDirectories(BackupManager.backupsDir());
            Desktop.getDesktop().open(BackupManager.backupsDir().toFile());
        } catch (IOException | UnsupportedOperationException e) {
            // apertura cartella non disponibile su questo sistema: ignorato
        }
    }

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        BackupToasts.render(context);
        if (worlds.isEmpty()) {
            context.drawCenteredString(this.font,
                    Component.translatable("autobackup.backups.no_worlds"), this.width / 2, this.height / 2, 0xA0A0A0);
        } else if (paged) {
            int tabsPerPage = tabsPerPage();
            int page = tabPageStart / tabsPerPage + 1;
            int pageCount = (worlds.size() + tabsPerPage - 1) / tabsPerPage;
            context.drawCenteredString(this.font,
                    Component.translatable("autobackup.backups.page", page, pageCount),
                    this.width / 2, TAB_HEIGHT + 4, 0xFFFFFF);
        }
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) this.minecraft.setScreen(parent);
    }

    /**
     * Una tab per mondo: dentro c'è la lista dei suoi backup numerati, in stile griglia vanilla.
     * Le righe sono fisse (max {@code maxRows} visibili): se sono di più si paginano con
     * i bottoni "&lt;"/"&gt;" o con la rotellina del mouse, invece di sovrapporsi al resto.
     */
    private class WorldTab extends GridLayoutTab {
        private final String worldName;

        WorldTab(String worldName, int maxRows) {
            super(Component.literal(worldName));
            this.worldName = worldName;

            GridLayout.RowHelper adder = this.layout.columnSpacing(6).rowSpacing(6).createRowHelper(4);

            if (busyWorlds.contains(worldName)) {
                adder.addChild(new StringWidget(Component.translatable("autobackup.backups.working"), font), 4);
                return;
            }

            List<BackupInfo> backups = BackupManager.listBackups(worldName);
            if (backups.isEmpty()) {
                adder.addChild(new StringWidget(Component.translatable("autobackup.backups.empty"), font), 4);
                return;
            }

            boolean needsPaging = backups.size() > maxRows;
            int maxStart = Math.max(0, backups.size() - maxRows);
            int start = needsPaging ? Math.max(0, Math.min(maxStart, backupPageStartByWorld.getOrDefault(worldName, 0))) : 0;
            int end = needsPaging ? Math.min(start + maxRows, backups.size()) : backups.size();
            backupPageStartByWorld.put(worldName, start);

            for (BackupInfo entry : List.copyOf(backups.subList(start, end))) {
                String favoriteIcon = entry.favorite() ? "icon/star_filled" : "icon/star_outline";
                String favoriteKey = entry.favorite() ? "autobackup.backups.unfavorite" : "autobackup.backups.favorite";
                adder.addChild(SpriteIconButton.builder(Component.translatable(favoriteKey),
                                b -> toggleFavorite(worldName, entry), true)
                        .width(20)
                        .sprite(Identifier.fromNamespaceAndPath("autobackup", favoriteIcon), 15, 15)
                        .build());

                StringWidget entryText = new StringWidget(Component.translatable("autobackup.backups.entry",
                        entry.number(), entry.createdAt().format(TIME_FORMAT), BackupManager.formatSize(entry)), font);
                entryText.setHeight(20);
                adder.addChild(entryText);

                adder.addChild(Button.builder(Component.translatable("autobackup.backups.restore"),
                                b -> restoreBackup(worldName, entry))
                        .size(80, 20).build());

                SpriteIconButton deleteButton = SpriteIconButton.builder(Component.translatable("autobackup.backups.delete"),
                                b -> deleteBackup(worldName, entry), true)
                        .width(20)
                        .sprite(Identifier.fromNamespaceAndPath("autobackup", "icon/trash"), 15, 15)
                        .build();
                deleteButton.active = !entry.favorite();
                adder.addChild(deleteButton);
            }

            if (needsPaging) {
                int pageCount = (backups.size() + maxRows - 1) / maxRows;
                int page = start / maxRows + 1;
                adder.addChild(Button.builder(Component.literal("<"),
                                b -> pageBackupsBy(worldName, -maxRows, backups.size(), maxRows))
                        .size(60, 20).build());
                adder.addChild(new StringWidget(Component.translatable("autobackup.backups.page", page, pageCount), font), 2);
                adder.addChild(Button.builder(Component.literal(">"),
                                b -> pageBackupsBy(worldName, maxRows, backups.size(), maxRows))
                        .size(60, 20).build());
            }
        }
    }
}
