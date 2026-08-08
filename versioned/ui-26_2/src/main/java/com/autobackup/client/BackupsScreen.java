package com.autobackup.client;

import com.autobackup.AutoBackupCore;
import com.autobackup.backup.BackupManager;
import com.autobackup.backup.BackupManager.BackupInfo;
import com.autobackup.config.BackupSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.components.tabs.MenuTabBar;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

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
    /** Spazio tra il bordo inferiore delle tab e la prima riga di backup: senza, si toccano. */
    private static final int TOP_GAP = 8;
    /**
     * Spaziatura tra il contenuto e la barra di scorrimento passata a
     * {@link ScrollableLayout}: col valore di default (6, troppo stretto) la barra
     * finiva incollata alle icone cestino/ripristina.
     */
    private static final int SCROLLBAR_GAP = 20;
    /**
     * Altezza di una riga di backup (widget 20px + spaziatura riga 6px), usata per
     * "agganciare" lo scroll: senza, la rotellina muove lo scroll di una quantita' di
     * pixel fissa che non e' multipla dell'altezza di riga, e si finisce per vedere
     * l'ultima riga visibile tagliata a meta'.
     */
    private static final int ROW_STEP = 26;
    /**
     * Lato dei bottoni quadrati a sola icona. Non è 20: {@code SpriteIconButton}
     * centra lo sprite con {@code dimensione/2 - spriteDimensione/2} in interi, e con
     * dimensione pari (20) e sprite dispari (15) i due margini risultanti sono diversi
     * (3 e 2), spostando l'icona verso il basso e verso destra. Con lato dispari (19,
     * anch'esso dispari come 15) la differenza è pari e si divide a metà su entrambi
     * gli assi. Verificato leggendo il bytecode di {@code CenteredIcon.renderContents},
     * non a occhio.
     */
    private static final int ICON_BTN_SIZE = 19;

    private final Screen parent;
    private final List<String> worlds;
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

        if (!worlds.isEmpty()) {
            int pageEnd = paged ? Math.min(tabPageStart + tabsPerPage, worlds.size()) : worlds.size();
            List<String> pageWorlds = paged ? worlds.subList(tabPageStart, pageEnd) : worlds;

            List<Tab> tabs = new ArrayList<>();
            int selectIndex = 0;
            for (int i = 0; i < pageWorlds.size(); i++) {
                String world = pageWorlds.get(i);
                tabs.add(new WorldTab(world));
                if (world.equals(selectedWorld)) selectIndex = i;
            }
            this.tabNavigation = MenuTabBar.builder(tabManager, this.width)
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
                b -> ScreenAccess.set(this.minecraft, new BackupSettingsScreen(this))));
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
    private SpriteIconButton iconButton(String icon, String translationKey, int x, int y,
                                        Button.OnPress onPress) {
        Component label = Texts.translatable(translationKey);
        SpriteIconButton button = SpriteIconButton.builder(label, onPress, true)
                .width(ICON_BTN_SIZE)
                .sprite(Ids.of("autobackup", icon), 15, 15)
                .build();
        IconLayout.place(button, ICON_BTN_SIZE, x, y);
        button.setTooltip(Tooltip.create(label));
        return button;
    }

    @Override
    protected void repositionElements() {
        if (this.tabNavigation != null) {
            this.tabNavigation.setRectangle(this.width, TAB_HEIGHT, 0, 0);
            this.tabNavigation.arrangeElements(this.width);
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
        // Si intercetta lo scroll qui, prima che raggiunga il widget scorrevole vanilla:
        // quello di suo si muove di una quantita' di pixel fissa non legata all'altezza
        // di riga (26px), e si finisce per vedere l'ultima riga tagliata a meta'. Qui si
        // scorre sempre di un multiplo esatto di ROW_STEP, cosi' si vede sempre una riga
        // intera o nessuna, mai una a meta'.
        if (tabManager.getCurrentTab() instanceof WorldTab worldTab && worldTab.scrollArea != null) {
            double current = worldTab.scrollArea.scrollAmount();
            double step = verticalAmount < 0 ? ROW_STEP : -ROW_STEP;
            double snapped = Math.round((current + step) / (double) ROW_STEP) * (double) ROW_STEP;
            worldTab.scrollArea.setScrollAmount(snapped);
            return true;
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
        ScreenAccess.set(this.minecraft, new ConfirmScreen(confirmed -> {
                    if (confirmed) {
                        try {
                            BackupManager.deleteBackup(backup);
                        } catch (IOException e) {
                            AutoBackupCore.LOGGER.warn("Eliminazione backup fallita", e);
                        }
                    }
                    ScreenAccess.set(this.minecraft, this);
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
                        if (ScreenAccess.get(this.minecraft) == this) {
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
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);
        if (worlds.isEmpty()) {
            context.centeredText(this.font,
                    Texts.translatable("autobackup.backups.no_worlds"), this.width / 2, this.height / 2, 0xA0A0A0);
        } else if (paged) {
            int tabsPerPage = tabsPerPage();
            int page = tabPageStart / tabsPerPage + 1;
            int pageCount = (worlds.size() + tabsPerPage - 1) / tabsPerPage;
            context.centeredText(this.font,
                    Texts.translatable("autobackup.backups.page", page, pageCount),
                    this.width / 2, TAB_HEIGHT + 4, 0xFFFFFF);
        }
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) ScreenAccess.set(this.minecraft, parent);
    }

    /**
     * Una tab per mondo: dentro c'è la lista dei suoi backup numerati, in stile griglia
     * vanilla. Niente più paginazione fatta a mano: tutti i backup vengono aggiunti alla
     * griglia, e {@link ScrollableLayout} (lo stesso involucro usato da schermate vanilla
     * per liste che possono superare l'altezza disponibile) la rende scorrevole con la
     * rotellina quando non entra tutta nell'area della tab. Prima, quando i backup erano
     * tanti, il calcolo a mano di quante righe entrassero andava facilmente fuori sincrono
     * con lo spazio vero disponibile: le icone si distanziavano in modo incoerente e la
     * lista arrivava a coprire i bottoni in fondo alla schermata. Non implementa più
     * {@code GridLayoutTab} perché quella classe espone solo una {@link GridLayout} nuda,
     * senza scroll: qui serve avvolgerla, quindi si implementa {@link Tab} direttamente.
     */
    private class WorldTab implements Tab {
        private final String worldName;
        private final ScrollableLayout scrollable;
        /**
         * Riferimento al widget scorrevole vero e proprio (il {@code Container} interno di
         * {@link ScrollableLayout}, non accessibile per nome perche' package-private in
         * Mojang, ma referenziabile tramite il suo supertipo pubblico), usato da
         * {@link #mouseScrolled} per agganciare lo scroll alle righe.
         */
        private AbstractScrollArea scrollArea;

        WorldTab(String worldName) {
            this.worldName = worldName;

            GridLayout grid = new GridLayout().columnSpacing(6).rowSpacing(6);
            GridLayout.RowHelper adder = grid.createRowHelper(4);

            if (busyWorlds.contains(worldName)) {
                // Stessi puntini animati della schermata "Connessione al server" del
                // multiplayer, non un testo statico: fa capire a colpo d'occhio che sta
                // succedendo qualcosa, invece che sembrare bloccato.
                adder.addChild(new BusyIndicator(font, Texts.translatable("autobackup.backups.working")),
                        4, adder.newCellSettings().alignHorizontallyCenter());
                this.scrollable = new ScrollableLayout(Minecraft.getInstance(), grid, SCROLLBAR_GAP);
                captureScrollArea();
                return;
            }

            List<BackupInfo> backups = BackupManager.listBackups(worldName);
            if (backups.isEmpty()) {
                adder.addChild(new StringWidget(Texts.translatable("autobackup.backups.empty"), font), 4,
                        adder.newCellSettings().alignHorizontallyCenter());
                this.scrollable = new ScrollableLayout(Minecraft.getInstance(), grid, SCROLLBAR_GAP);
                captureScrollArea();
                return;
            }

            for (BackupInfo entry : backups) {
                String favoriteIcon = entry.favorite() ? "icon/star_filled" : "icon/star_outline";
                String favoriteKey = entry.favorite() ? "autobackup.backups.unfavorite" : "autobackup.backups.favorite";
                Component favoriteLabel = Texts.translatable(favoriteKey);
                SpriteIconButton favoriteButton = SpriteIconButton.builder(favoriteLabel,
                                b -> toggleFavorite(worldName, entry), true)
                        .size(ICON_BTN_SIZE, ICON_BTN_SIZE)
                        .sprite(Ids.of("autobackup", favoriteIcon), 15, 15)
                        .build();
                favoriteButton.setTooltip(Tooltip.create(favoriteLabel));
                adder.addChild(favoriteButton);

                StringWidget entryText = new StringWidget(Texts.translatable("autobackup.backups.entry",
                        entry.number(), entry.createdAt().format(TIME_FORMAT), BackupManager.formatSize(entry)), font);
                entryText.setHeight(20);
                adder.addChild(entryText);

                Component restoreLabel = Texts.translatable("autobackup.backups.restore");
                SpriteIconButton restoreButton = SpriteIconButton.builder(restoreLabel,
                                b -> restoreBackup(worldName, entry), true)
                        .size(ICON_BTN_SIZE, ICON_BTN_SIZE)
                        .sprite(Ids.of("autobackup", "icon/restore"), 15, 15)
                        .build();
                restoreButton.setTooltip(Tooltip.create(restoreLabel));
                adder.addChild(restoreButton);

                Component deleteLabel = Texts.translatable("autobackup.backups.delete");
                SpriteIconButton deleteButton = SpriteIconButton.builder(deleteLabel,
                                b -> deleteBackup(worldName, entry), true)
                        .size(ICON_BTN_SIZE, ICON_BTN_SIZE)
                        .sprite(Ids.of("autobackup", "icon/trash"), 15, 15)
                        .build();
                deleteButton.active = !entry.favorite();
                deleteButton.setTooltip(Tooltip.create(deleteLabel));
                adder.addChild(deleteButton);
            }

            this.scrollable = new ScrollableLayout(Minecraft.getInstance(), grid, SCROLLBAR_GAP);
            captureScrollArea();
        }

        private void captureScrollArea() {
            scrollable.visitWidgets(w -> {
                if (w instanceof AbstractScrollArea sa) this.scrollArea = sa;
            });
        }

        @Override
        public Component getTabTitle() {
            return Texts.literal(worldName);
        }

        @Override
        public Component getTabExtraNarration() {
            return getTabTitle();
        }

        @Override
        public void visitChildren(Consumer<AbstractWidget> consumer) {
            scrollable.visitWidgets(consumer);
        }

        @Override
        public void doLayout(ScreenRectangle area) {
            // Niente setMinWidth(area.width()): la griglia non si allarga per riempire
            // quella larghezza, resta della sua dimensione naturale (contenuto + barra di
            // scorrimento) e finisce piazzata a sinistra, con un vuoto enorme a destra —
            // esattamente il problema segnalato. Si lascia la larghezza naturale e si
            // centra il blocco nell'area della tab dopo aver saputo quanto e' largo.
            scrollable.setMaxHeight(area.height() - TOP_GAP);
            scrollable.arrangeElements();
            scrollable.setX(area.left() + (area.width() - scrollable.getWidth()) / 2);
            // +TOP_GAP: senza, la prima riga tocca subito il bordo inferiore delle tab,
            // troppo attaccata.
            scrollable.setY(area.top() + TOP_GAP);
        }

        @Override
        public net.minecraft.client.gui.layouts.Layout getLayout() {
            return scrollable;
        }
    }

    /**
     * Puntini animati stile "Connessione al server" del multiplayer, al posto di un
     * testo statico "Operazione in corso...": un frame diverso ogni 300ms in base
     * all'orologio di sistema, cosi' si vede a colpo d'occhio che sta succedendo
     * qualcosa invece di sembrare bloccato.
     */
    private static final class BusyIndicator extends AbstractWidget {
        private static final String[] FRAMES = {"0oo", "o0o", "oo0"};
        private static final long FRAME_MS = 300;

        private final Font font;

        BusyIndicator(Font font, Component message) {
            super(0, 0, 60, 20, message);
            this.font = font;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
            String frame = FRAMES[(int) ((System.currentTimeMillis() / FRAME_MS) % FRAMES.length)];
            context.centeredText(font, frame, getX() + getWidth() / 2,
                    getY() + (getHeight() - font.lineHeight) / 2, 0xFFFFFF);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            output.add(NarratedElementType.TITLE, getMessage());
        }
    }
}
