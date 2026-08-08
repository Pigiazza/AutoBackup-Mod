package com.autobackup.client;

import com.autobackup.WorldNameCompat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

import java.util.function.Consumer;

/**
 * Aggiunge i bottoni "Backups" alle schermate vanilla.
 *
 * <p>Prima erano due mixin ({@code GameMenuScreenMixin}, {@code SelectWorldScreenMixin}) con
 * {@code @Inject} su target testuali ({@code "initWidgets"}, {@code "init"}). Quei nomi cambiano
 * da una versione di Minecraft all'altra ed erano il punto piu' fragile del progetto per il
 * supporto multi-versione. Tutti e tre i loader espongono un evento "screen init" equivalente
 * ({@code ScreenEvents.AFTER_INIT} su Fabric, {@code ScreenEvent.Init.Post} su Forge/NeoForge),
 * quindi qui non serve nessun mixin: ogni modulo di piattaforma chiama {@link #onScreenInit}.
 */
public final class ScreenHooks {

    private ScreenHooks() {
    }

    /**
     * @param screen la schermata appena inizializzata
     * @param addWidget come aggiungere un widget a quella schermata (differisce per loader)
     */
    public static void onScreenInit(Screen screen, Consumer<AbstractWidget> addWidget) {
        if (screen instanceof PauseScreen) {
            addWidget.accept(pauseMenuButton(screen));
        } else if (screen instanceof SelectWorldScreen) {
            addWidget.accept(selectWorldButton(screen));
        }
    }

    /**
     * Bottoncino icona nel menu di pausa (ESC), subito a destra di "Salva ed esci al
     * titolo": stesso identico pattern del bottone in "Seleziona mondo" (icona
     * {@code icon/backups}, trovato il vicino di riferimento tra i figli pubblici della
     * schermata invece di coordinate fisse). Prima era un bottone di testo pieno
     * ("Backup") piazzato ad angolo fisso in basso a destra, senza relazione con gli
     * altri bottoni del menu.
     */
    private static AbstractWidget pauseMenuButton(Screen screen) {
        Component label = Texts.translatable("autobackup.title.button");
        AbstractWidget button = IconButtons.create(label, b -> {
                    Minecraft client = Minecraft.getInstance();
                    MinecraftServer server = client.getSingleplayerServer();
                    String currentWorld = server != null ? WorldNameCompat.get(server) : null;
                    ScreenAccess.set(client, new BackupsScreen(screen, currentWorld));
                }, "icon/backups", ICON_BTN_SIZE);

        // "menu.returnToMenu" = "Save and Quit to Title": chiave di traduzione vanilla,
        // confrontata sul testo risolto (getString()) invece che sul Component grezzo,
        // così funziona a qualunque lingua sia impostato il gioco.
        Button quitButton = findButtonByMessage(screen, Texts.translatable("menu.returnToMenu"));
        int margin = 6;
        int x, y;
        if (quitButton != null) {
            x = WidgetGeometry.x(quitButton) + quitButton.getWidth() + margin;
            y = WidgetGeometry.y(quitButton) + (WidgetGeometry.height(quitButton) - ICON_BTN_SIZE) / 2;
        } else {
            // In teoria irraggiungibile (il pulsante c'e' sempre in singleplayer): se la
            // struttura del menu cambiasse in una futura versione, meglio un bottone
            // visibile in un posto ragionevole che uno che sparisce del tutto.
            x = screen.width - ICON_BTN_SIZE - margin;
            y = screen.height - 30;
        }
        x = Math.min(x, screen.width - ICON_BTN_SIZE - margin);
        IconLayout.place(button, ICON_BTN_SIZE, x, y);
        return button;
    }

    /**
     * Lato del bottone: 19, non 20. Stesso motivo del bottone nel menu di pausa:
     * {@code SpriteIconButton} centra lo sprite 15x15 con divisione intera, e un lato
     * pari (20) lascia un margine diverso sopra/sotto e sinistra/destra (3 contro 2),
     * spostando visibilmente l'icona verso il basso-destra. Con lato dispari (19) i
     * margini tornano uguali (2 e 2) su entrambi gli assi.
     */
    private static final int ICON_BTN_SIZE = 19;

    /**
     * Bottoncino quadrato in "Seleziona mondo", subito a destra della barra di ricerca
     * e centrato verticalmente con essa.
     *
     * <p>Il tentativo precedente calcolava la posizione dal bordo destro della lista
     * mondi (per allinearla alla sua barra di scorrimento): il calcolo era sbagliato e
     * spingeva il bottone fuori dallo schermo, tagliato a meta'. Qui si usa solo la
     * barra di ricerca ({@link EditBox}, geometria semplice e affidabile — un singolo
     * campo di testo), trovata tra i figli pubblici della schermata
     * ({@link Screen#children()}) cosi' la posizione resta corretta a qualunque
     * risoluzione. In piu' un blocco esplicito ({@code Math.min}) impedisce comunque
     * al bottone di finire oltre il bordo destro, qualunque cosa succeda.
     *
     * <p>Bottone vanilla standard ({@code SpriteIconButton}), lo stesso usato da tutti
     * gli altri bottoni-icona di questa mod (più, cartella, impostazioni, stella,
     * ripristina, cestino): coerente con il resto, a costo della leggera asimmetria
     * nel contorno di selezione che la sprite vanilla porta con se' a questa
     * dimensione (verificato, ma l'utente preferisce comunque l'aspetto vanilla).
     */
    private static AbstractWidget selectWorldButton(Screen screen) {
        Component label = Texts.translatable("autobackup.title.button");
        AbstractWidget button = IconButtons.create(label,
                        b -> ScreenAccess.set(Minecraft.getInstance(), new BackupsScreen(screen)),
                "icon/backups", ICON_BTN_SIZE);

        EditBox searchBox = findWidget(screen, EditBox.class);
        // Stessa distanza (6px) del bottoncino nel menu di pausa rispetto a "Salva ed
        // esci al titolo", su richiesta esplicita: prima era 26 apposta, perche' con un
        // margine stretto la barra di ricerca a fuoco e il bottone col mouse sopra
        // disegnano ciascuno il proprio bordo bianco (rispettivamente sprite
        // text_field_highlighted e button_highlighted) e a 10px si sfioravano sembrando
        // un'unica riga doppia. Da verificare dal vivo se 6px la fa ripresentare.
        int margin = 6;
        int x, y;
        if (searchBox != null) {
            x = WidgetGeometry.x(searchBox) + searchBox.getWidth() + margin;
            y = WidgetGeometry.y(searchBox) + (WidgetGeometry.height(searchBox) - ICON_BTN_SIZE) / 2;
        } else {
            // In teoria irraggiungibile (SelectWorldScreen ha sempre la barra di ricerca):
            // se la struttura della schermata cambiasse in una futura versione, meglio un
            // bottone visibile in un posto ragionevole che uno che sparisce del tutto.
            x = screen.width - 25;
            y = 22;
        }
        x = Math.min(x, screen.width - ICON_BTN_SIZE - margin);
        IconLayout.place(button, ICON_BTN_SIZE, x, y);
        return button;
    }

    private static <T extends GuiEventListener> T findWidget(Screen screen, Class<T> type) {
        for (GuiEventListener child : screen.children()) {
            if (type.isInstance(child)) return type.cast(child);
        }
        return null;
    }

    private static Button findButtonByMessage(Screen screen, Component message) {
        String target = message.getString();
        for (GuiEventListener child : screen.children()) {
            if (child instanceof Button && WidgetGeometry.messageEquals((Button) child, target)) {
                return (Button) child;
            }
        }
        return null;
    }
}
