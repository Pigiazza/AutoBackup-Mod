# AutoBackup — contesto per Claude Code

Leggi questo file per intero prima di toccare codice: contiene decisioni prese, cose già verificate dal vivo, cose NON ancora verificate, e i punti dove ho già sbagliato una volta (per non rifarlo).

## Cos'è

Mod Fabric per Minecraft **1.21.11** che fa il backup automatico dei mondi del giocatore, gestibile da più punti del gioco. Sviluppata in sessione live con l'utente (screenshot + feedback continuo), non solo "scritta e sperata funzionante" — quasi tutto qui sotto è stato testato avviando davvero il client.

- Loader: Fabric Loader 0.19.3, Loom 1.17.14, Yarn `1.21.11+build.6`, Fabric API `0.141.4+1.21.11`, Java 21.
- Stesso template di due mod sorelle dell'utente (RiderHorror, Velocital) in `../` — utile come riferimento per pattern già provati in questa esatta combinazione di versioni.
- L'utente parla italiano, è diretto/informale, si aspetta che le cose vengano **testate davvero**, non solo compilate. Quando qualcosa non torna lo dice chiaramente (anche in maiuscolo). Non prendertela, semplicemente correggi e rilancia.

## Come si builda/testa (IMPORTANTE, leggi prima di lanciare comandi)

- `JAVA_HOME` di sistema punta a un JDK rotto. Usa sempre:
  ```
  JAVA_HOME="C:\Program Files\Java\jdk-21" ./gradlew compileJava --offline -q
  ```
- Per lanciare il client di sviluppo:
  ```
  JAVA_HOME="C:\Program Files\Java\jdk-21" ./gradlew runClient --offline
  ```
  Lancialo in background, e prima cancella `run/logs/latest.log` così puoi grep-are solo l'ultimo avvio.
- **Non c'è accesso a mouse/tastiera del gioco** in questa configurazione (niente computer-use). Per verificare che una schermata non crashi senza poterci cliccare, si usa il trucco del **self-test temporaneo**: un `ClientTickEvents.END_CLIENT_TICK` in `AutoBackupClient` che, dopo N tick sulla title screen, apre la schermata da testare in un try/catch e logga `[SELFTEST] ... aperta senza eccezioni` oppure l'eccezione. **Va sempre rimosso a fine sessione/dopo la verifica**, non deve restare nel codice finale.
- Prima di ogni `runClient`, controlla ed eventualmente killa il processo Java precedente (identificalo con `Get-CimInstance Win32_Process -Filter "Name = 'java.exe'" | Where-Object { $_.CommandLine -like '*AutoBackup*loom-cache*' }` in PowerShell — **occhio**, sulla macchina Windows dell'utente girano anche altri Java non correlati, es. un server Minecraft "squidservers": non toccarli).
- Per ispezionare le mappature Yarn/bytecode vanilla (nomi metodi, firme), i jar sono in `~/.gradle/caches/fabric-loom/1.21.11/` e le mappature in `~/.gradle/caches/fabric-loom/1.21.11/net.fabricmc.yarn.1_21_11.1.21.11+build.6-v2/mappings.jar`. Le sorgenti di Fabric API (utili per capire se un evento spara davvero in un dato contesto) sono scaricabili come `-sources.jar` da `~/.gradle/caches/modules-2/files-2.1/net.fabricmc.fabric-api/...`.

## Lezioni imparate (non ripetere questi errori)

1. **`TitleScreen.init()` non è quello che pensi.** All'inizio un mixin puntava a `addNormalWidgets` (che crea solo Singleplayer/Multiplayer/Realms) pensando fosse lì che si creava il bottone Accessibility — sbagliato, ha fatto crashare il gioco al boot. Il bottone Accessibility/Language si crea dentro `init()` stesso. **Verifica sempre con le mappature ufficiali Mojang (`layered_hash_2198/mojang/client.txt`) o disassemblando il bytecode (`javap -p -c -v`) prima di scrivere un `@Redirect`/`@Inject` su un target string-based**, non fidarti della prima ipotesi plausibile.
2. **`HudRenderCallback` non spara mai nei menu/title screen**, solo in game con un mondo caricato (confermato empiricamente con un self-test). Per notifiche visibili anche nei menu, serve un percorso alternativo (es. chiamare il render direttamente dentro `Screen.render()` della schermata interessata).
3. **`keyPressed` in questa versione prende un `KeyInput` singolo**, non `(int keyCode, int scanCode, int modifiers)` come nelle versioni più vecchie. `input.key()` per il codice tasto.
4. **Gson preserva i default Java** per le chiavi mancanti in un json vecchio (verificato con un test empirico standalone) — non serve preoccuparsi di migrazioni quando si aggiunge un nuovo campo a `BackupSettings`.
5. **`session.lock` va sempre escluso dallo zip di backup** — Windows lo blocca mentre il mondo è aperto, e senza l'esclusione l'intero backup falliva silenziosamente.
6. **Non dare per scontato lo stile di un widget vanilla senza guardare come si comporta in game.** La stella dei preferiti e la posizione del bottone in "Seleziona mondo" sono stati rifatti più volte perché "sembrava dovesse funzionare" ma dal vivo era storto/sovrapposto/brutto. Quando possibile chiedi (o aspetta) uno screenshot reale prima di dichiarare fatto qualcosa di visivo.
7. **Non aggiungere elementi UI ridondanti.** Un tentativo di aggiungere "rinomina mondo" ha creato un bottone enorme che duplicava il titolo della tab già visibile — l'utente l'ha bocciato subito ("COS'EEEE"). La funzione è stata rimossa su richiesta esplicita, non reintrodurla senza che sia richiesta di nuovo.
8. **Icone pixel-art**: tutte le icone custom sono texture 15×15 in `assets/autobackup/textures/gui/sprites/icon/`, generate via script Python (Pillow) — non c'è modo di leggere pixel-per-pixel un'immagine incollata dall'utente in chat, quindi le repliche "identiche" richieste sono approssimazioni a occhio. Se serve precisione reale, chiedi il file immagine originale invece dello screenshot.

## Stato attuale delle funzionalità

Tutto sotto è **implementato e compila**. Quanto segnato "✅ testato dal vivo" è stato effettivamente cliccato/visto dall'utente in game; quanto segnato "⚠️ non testato interattivamente" ha solo passato self-test automatici (nessuna eccezione all'apertura) ma non è stato visto/usato a schermo.

- ✅ Bottone "Backups" nella title screen al posto dell'icona Accessibility Settings (icona floppy disk custom colorata).
- ✅ `BackupsScreen`: tab vanilla per mondo, lista backup con numero/data/dimensione, Ripristina, Elimina (icona cestino), preferiti (stella).
- ✅ Motore backup reale (`BackupManager`): crea/elenca/elimina/ripristina zip veri, verificato con un mondo vero (region file, player data inclusi).
- ✅ Scheduler automatico (`ServerTickEvents.END_SERVER_TICK`) — verificato ripetutamente in un mondo vero.
- ✅ Backup all'uscita dal mondo (`ServerLifecycleEvents.SERVER_STOPPING`, sincrono apposta).
- ✅ Bottone icona nella schermata "Seleziona mondo" (accanto alla barra di ricerca, ancorato al bordo destro dello schermo per non sovrapporsi mai, anche in fullscreen).
- ⚠️ Bottone nel menu di pausa (ESC) mentre si gioca — implementato con lo stesso pattern già provato in RiderHorror (`GameMenuScreenMixin`, inject su `initWidgets` TAIL), ma non riconfermato con uno screenshot recente in QUESTA sessione. Prima cosa da ricontrollare se qualcosa non va lì.
- ✅ Scorciatoia da tastiera configurabile per aprire i Backup in game (Opzioni → Comandi → Varie).
- ✅ Notifica testuale (non un toast vanilla — l'utente ha esplicitamente chiesto una scritta semplice invece del toast `SystemToast` che avevo messo inizialmente) in alto a sinistra quando un backup viene creato, con sfondo scuro semi-trasparente per leggibilità.
- ✅ Impostazioni (`BackupSettingsScreen`): backup automatico on/off, intervallo, backup massimi da conservare, backup all'uscita on/off, notifica on/off, reset ai default. Persistite in `config/autobackup.json`.
- ❌ **Rinomina mondo**: implementata e poi **rimossa su richiesta esplicita dell'utente**. Non reintrodurla senza che venga richiesta di nuovo.

## Cosa NON è ancora fatto

- Icona della mod per `fabric.mod.json` (64×64) — non ancora creata. C'è un prompt già pronto per generarla con un tool esterno (chiesto dall'utente, vedi cronologia) oppure si può disegnare a mano nello stesso stile pixel-art delle altre icone.
- Pubblicazione su Modrinth — README.md già scritto con tutte le feature; esiste anche una bozza di descrizione Modrinth-style (markdown con tabella impostazioni, sezioni, requisiti) discussa in chat ma non ancora salvata in un file del repo — se serve, chiedi all'utente se vuole che la scriva in un `MODRINTH.md` o simile.
- La lista `worlds` in `BackupsScreen` è fissata alla costruzione della schermata: un mondo appena creato da "Ripristina" non compare come nuova tab finché non si riapre la schermata da capo.
- Nessuna conferma prima di "Ripristina" (considerato non distruttivo: crea sempre una cartella nuova, non tocca l'originale).

## File chiave

- `src/main/java/com/autobackup/backup/BackupManager.java` — motore backup (zip/unzip/preferiti/pulizia).
- `src/main/java/com/autobackup/config/BackupSettings.java` — impostazioni persistite, campi `volatile`.
- `src/main/java/com/autobackup/AutoBackupMod.java` — entrypoint comune, scheduler automatico, backup all'uscita.
- `src/main/java/com/autobackup/client/BackupsScreen.java` — la UI principale (tab per mondo, lista backup).
- `src/main/java/com/autobackup/client/BackupSettingsScreen.java` — UI impostazioni.
- `src/main/java/com/autobackup/client/BackupToasts.java` — notifica in alto a sinistra.
- `src/main/java/com/autobackup/client/mixin/` — `GameMenuScreenMixin`, `SelectWorldScreenMixin` (niente `TitleScreenMixin`: rimosso, l'icona in title screen ora è quella vanilla originale — **occhio**, se leggi vecchi riferimenti a un bottone "quadrato nel menu principale" sono superati, è stato tolto su richiesta).
