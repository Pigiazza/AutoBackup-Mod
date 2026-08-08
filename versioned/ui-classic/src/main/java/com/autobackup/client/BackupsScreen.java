package com.autobackup.client;

import com.autobackup.AutoBackupCore;
import com.autobackup.backup.BackupManager;
import com.autobackup.backup.BackupManager.BackupInfo;
import com.autobackup.config.BackupSettings;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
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
 *
 * <p><b>Variante "classic" (versioned/ui-classic):</b> {@code ScrollableLayout} non esiste
 * ancora in questa fascia di versioni di Minecraft (introdotta con la 1.21.6), quindi qui
 * si torna a {@link GridLayoutTab} con paginazione manuale della lista backup (righe fisse
 * per pagina, frecce "&lt;"/"&gt;"), esattamente come faceva questo file prima del refactor
 * a scroll nativo per la 1.21.11. E' un intero secondo file invece di un pezzo isolato
 * perche' {@code ScrollableLayout} e' intrecciato in tutta la classe {@code WorldTab}
 * (costruzione, layout, scroll del mouse), non isolabile in una classe compat piccola.
 */
public class BackupsScreen extends Screen {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final int TAB_HEIGHT = 24;
    private static final int PAGER_HEIGHT = 16;
    private static final int MIN_TAB_WIDTH = 130;
    private static final int FOOTER_HEIGHT = 36;
    /** Altezza di una riga di backup (widget 20px + spaziatura riga 6px). */
    private static final int ROW_HEIGHT = 26;
    /**
     * Lato dei bottoni quadrati a sola icona. Non è 20: {@code SpriteIconButton}
     * centra lo sprite con {@code dimensione/2 - spriteDimensione/2} in interi, e con
     * dimensione pari (20) e sprite dispari (15) i due margini risultanti sono diversi
     * (3 e 2), spostando l'icona verso il basso e verso destra. Con lato dispari (19,
     * anch'esso dispari come 15) la differenza è pari e si divide a metà su entrambi
     * gli assi.
     */
    private static final int ICON_BTN_SIZE = 19;

    private final Screen parent;
    private final List<String> worlds;
    private final Set<String> busyWorlds = new HashSet<>();
    /** Prima riga visibile per mondo, quando i suoi backup superano le righe disponibili. */
    private final Map<String, Integer> backupPageStartByWorld = new HashMap<>();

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
        super(Texts.translatable("autobackup.backups.title"));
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

        int maxRows = maxVisibleRows();

        if (!worlds.isEmpty()) {
            int pageEnd = paged ? Math.min(tabPageStart + tabsPerPage, worlds.size()) : worlds.size();
            List<String> pageWorlds = paged ? worlds.subList(tabPageStart, pageEnd) : worlds;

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
                // Ai bordi estremi della riga delle tab, non sotto: le tab dei mondi non
                // riempiono mai tutta la larghezza dello schermo (si fermano a un multiplo
                // di MIN_TAB_WIDTH), quindi ai due lati c'e' sempre spazio libero dove far
                // stare una freccia senza sovrapporsi ai nomi dei mondi.
                int arrowWidth = 18, margin = 4;
                int py = (TAB_HEIGHT - PAGER_HEIGHT) / 2;
                this.addRenderableWidget(Button.builder(Texts.literal("<"), b -> pageBy(-tabsPerPage))
                        .pos(margin, py).size(arrowWidth, PAGER_HEIGHT).build());
                this.addRenderableWidget(Button.builder(Texts.literal(">"), b -> pageBy(tabsPerPage))
                        .pos(this.width - margin - arrowWidth, py).size(arrowWidth, PAGER_HEIGHT).build());
            }
        }

        int iconSize = ICON_BTN_SIZE, doneWidth = 70, gap = 4;
        int totalBottom = iconSize * 3 + doneWidth + gap * 3;
        int bx = this.width / 2 - totalBottom / 2;
        int by = this.height - 28;

        this.addRenderableWidget(iconButton("icon/plus", "autobackup.backups.create", bx, by, b -> {
            Tab current = tabManager.getCurrentTab();
            if (current instanceof WorldTab worldTab) {
                createBackup(worldTab.worldName);
            }
        }));
        bx += iconSize + gap;

        this.addRenderableWidget(iconButton("icon/folder", "autobackup.backups.open_folder", bx, by,
                b -> openBackupsFolder()));
        bx += iconSize + gap;

        this.addRenderableWidget(iconButton("icon/settings", "autobackup.backups.settings", bx, by,
                b -> this.minecraft.setScreen(new BackupSettingsScreen(this))));
        bx += iconSize + gap;

        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose())
                .pos(bx, by).size(doneWidth, 20).build());

        this.repositionElements();
    }

    /**
     * Bottoncino quadrato con sola icona.
     *
     * <p>Il tooltip non e' un extra: senza la scritta, il tooltip e' l'unico modo
     * per sapere cosa fa il bottone. Usa la stessa chiave di traduzione che prima
     * era l'etichetta, quindi non servono nuove stringhe.
     */
    private AbstractWidget iconButton(String icon, String translationKey, int x, int y,
                                        Button.OnPress onPress) {
        Component label = Texts.translatable(translationKey);
        AbstractWidget button = IconButtons.create(label, onPress, icon, ICON_BTN_SIZE);
        IconLayout.place(button, ICON_BTN_SIZE, x, y);
        return button;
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

    /** Quante righe di backup entrano nell'area di contenuto della tab, lasciando spazio a un'eventuale paginazione. */
    private int maxVisibleRows() {
        int top = TAB_HEIGHT + (paged ? PAGER_HEIGHT : 0);
        int contentHeight = this.height - top - FOOTER_HEIGHT;
        return Math.max(1, contentHeight / ROW_HEIGHT - 1);
    }

    private void pageBy(int delta) {
        if (worlds.isEmpty()) return;
        int tabsPerPage = tabsPerPage();
        int maxStart = Math.max(0, worlds.size() - tabsPerPage);
        this.tabPageStart = Math.max(0, Math.min(maxStart, tabPageStart + delta));
        this.selectedWorld = worlds.get(tabPageStart);
        this.rebuildWidgets();
    }

    private void pageBackupsBy(String worldName, int delta, int totalCount, int maxRows) {
        int maxStart = Math.max(0, totalCount - maxRows);
        int current = backupPageStartByWorld.getOrDefault(worldName, 0);
        backupPageStartByWorld.put(worldName, Math.max(0, Math.min(maxStart, current + delta)));
        this.selectedWorld = worldName;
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

    private void createBackup(String worldName) {
        if (!busyWorlds.add(worldName)) return;
        this.selectedWorld = worldName;
        this.rebuildWidgets();
        runAsync(worldName, () -> {
            BackupSettings settings = BackupSettings.get();
            BackupInfo info = BackupManager.createBackup(worldName, true);
            BackupManager.enforceMaxBackups(worldName, settings.maxBackups, settings.keepManualBackups);
            return info;
        }, "Backup manuale di \"" + worldName + "\" creato");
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
                Texts.translatable("autobackup.backups.delete_confirm.title"),
                Texts.translatable("autobackup.backups.delete_confirm.message", backup.number(), worldName)));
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

    /**
     * Niente {@code java.awt.Desktop}: su macOS è incompatibile con {@code -XstartOnFirstThread}
     * (richiesto da LWJGL/GLFW per il rendering) e il click non fa nulla, senza nemmeno
     * un'eccezione da loggare — verificato dal vivo. Un comando nativo in un processo
     * separato evita del tutto il conflitto di thread con AWT/Cocoa.
     */
    private void openBackupsFolder() {
        try {
            Path dir = BackupManager.backupsDir();
            Files.createDirectories(dir);
            String os = System.getProperty("os.name", "").toLowerCase();
            String command = os.contains("mac") ? "open" : os.contains("win") ? "explorer.exe" : "xdg-open";
            new ProcessBuilder(command, dir.toString()).start();
        } catch (IOException e) {
            AutoBackupCore.LOGGER.warn("Impossibile aprire la cartella dei backup", e);
        }
    }

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        if (worlds.isEmpty()) {
            context.drawCenteredString(this.font,
                    Texts.translatable("autobackup.backups.no_worlds"), this.width / 2, this.height / 2, 0xA0A0A0);
        } else if (paged) {
            int tabsPerPage = tabsPerPage();
            int page = tabPageStart / tabsPerPage + 1;
            int pageCount = (worlds.size() + tabsPerPage - 1) / tabsPerPage;
            context.drawCenteredString(this.font,
                    Texts.translatable("autobackup.backups.page", page, pageCount),
                    this.width / 2, TAB_HEIGHT + 4, 0xFFFFFF);
        }
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) this.minecraft.setScreen(parent);
    }

    /**
     * Una tab per mondo: dentro c'è la lista dei suoi backup numerati, in stile griglia
     * vanilla. Le righe sono fisse (max {@code maxRows} visibili): se sono di più si
     * paginano con i bottoni "&lt;"/"&gt;" o con la rotellina del mouse, invece che con lo
     * scroll nativo ({@code ScrollableLayout} non esiste in questa fascia di versioni).
     */
    private class WorldTab extends GridLayoutTab {
        private final String worldName;

        WorldTab(String worldName, int maxRows) {
            super(Texts.literal(worldName));
            this.worldName = worldName;

            GridLayout.RowHelper adder = this.layout.columnSpacing(6).rowSpacing(6).createRowHelper(4);

            if (busyWorlds.contains(worldName)) {
                adder.addChild(new BusyIndicator(font, Texts.translatable("autobackup.backups.working")), 4);
                return;
            }

            List<BackupInfo> backups = BackupManager.listBackups(worldName);
            if (backups.isEmpty()) {
                adder.addChild(new StringWidget(Texts.translatable("autobackup.backups.empty"), font), 4);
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
                Component favoriteLabel = Texts.translatable(favoriteKey);
                AbstractWidget favoriteButton = IconButtons.create(favoriteLabel,
                                b -> toggleFavorite(worldName, entry), favoriteIcon, ICON_BTN_SIZE);
                adder.addChild(favoriteButton);

                StringWidget entryText = new StringWidget(Texts.translatable("autobackup.backups.entry",
                        entry.number(), entry.createdAt().format(TIME_FORMAT), BackupManager.formatSize(entry)), font);
                entryText.setHeight(20);
                adder.addChild(entryText);

                Component restoreLabel = Texts.translatable("autobackup.backups.restore");
                AbstractWidget restoreButton = IconButtons.create(restoreLabel,
                                b -> restoreBackup(worldName, entry), "icon/restore", ICON_BTN_SIZE);
                adder.addChild(restoreButton);

                Component deleteLabel = Texts.translatable("autobackup.backups.delete");
                AbstractWidget deleteButton = IconButtons.create(deleteLabel,
                                b -> deleteBackup(worldName, entry), "icon/trash", ICON_BTN_SIZE);
                deleteButton.active = !entry.favorite();
                adder.addChild(deleteButton);
            }

            if (needsPaging) {
                int pageCount = (backups.size() + maxRows - 1) / maxRows;
                int page = start / maxRows + 1;
                adder.addChild(Button.builder(Texts.literal("<"),
                                b -> pageBackupsBy(worldName, -maxRows, backups.size(), maxRows))
                        .size(60, 20).build());
                adder.addChild(new StringWidget(Texts.translatable("autobackup.backups.page", page, pageCount), font), 2);
                adder.addChild(Button.builder(Texts.literal(">"),
                                b -> pageBackupsBy(worldName, maxRows, backups.size(), maxRows))
                        .size(60, 20).build());
            }
        }
    }

    /**
     * Puntini animati stile "Connessione al server" del multiplayer, al posto di un
     * testo statico "Operazione in corso...": un frame diverso ogni 300ms in base
     * all'orologio di sistema, cosi' si vede a colpo d'occhio che sta succedendo
     * qualcosa invece di sembrare bloccato.
     */
    private static final class BusyIndicator extends net.minecraft.client.gui.components.AbstractWidget {
        private static final String[] FRAMES = {"0oo", "o0o", "oo0"};
        private static final long FRAME_MS = 300;

        private final net.minecraft.client.gui.Font font;

        BusyIndicator(net.minecraft.client.gui.Font font, Component message) {
            super(0, 0, 60, 20, message);
            this.font = font;
        }

        @Override
        protected void renderWidget(GuiGraphics context, int mouseX, int mouseY, float delta) {
            String frame = FRAMES[(int) ((System.currentTimeMillis() / FRAME_MS) % FRAMES.length)];
            context.drawCenteredString(font, frame, getX() + getWidth() / 2,
                    getY() + (getHeight() - font.lineHeight) / 2, 0xFFFFFF);
        }

        @Override
        protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput output) {
            output.add(net.minecraft.client.gui.narration.NarratedElementType.TITLE, getMessage());
        }
    }
}
