# Auto Backup

Mod Fabric per Minecraft 1.21.11 che fa il backup automatico dei tuoi mondi e ti lascia gestirli da un bottone dedicato nel menu principale.

## Cosa fa

- **Accesso ai Backup da tre punti**: bottone nel menu principale (al posto dell'icona Accessibility Settings), bottone nella schermata "Seleziona mondo", e bottone nel menu di pausa (ESC) mentre giochi — più una scorciatoia da tastiera configurabile (Opzioni → Comandi) per aprirli da qualunque punto in game.
- **Una scheda per ogni mondo** trovato nella cartella `saves`, con la lista dei suoi backup: numero, data/ora, dimensione. Aperti dal menu di pausa o dalla scorciatoia, si apre già sulla scheda del mondo in cui stai giocando.
- **Backup manuale**: bottone "Crea backup ora" nella schermata Backups — funziona anche mentre sei dentro il mondo.
- **Backup automatico**: se attivo, controlla periodicamente mentre giochi e crea un backup da solo secondo l'intervallo impostato, salva il mondo prima di zippare, e rispetta il numero massimo di backup da conservare.
- **Backup all'uscita dal mondo**: un ultimo backup automatico (sincrono, per non rischiare uno zip a metà se il gioco si chiude) quando esci da un mondo, disattivabile separatamente.
- **Preferiti**: segna un backup con la stella per proteggerlo dall'eliminazione automatica e manuale — i preferiti non vengono mai toccati dalla pulizia automatica e il bottone Elimina è disabilitato finché resta preferito.
- **Ripristino non distruttivo**: "Ripristina" su un backup crea un mondo *nuovo* ("`<mondo> backup <numero>`"), senza mai sovrascrivere l'originale.
- **Notifica**: quando viene creato un backup (manuale o automatico) compare una scritta in alto a sinistra, disattivabile dalle impostazioni.
- **Impostazioni** (menu Backups → Impostazioni, salvate in `config/autobackup.json`): backup automatico on/off, intervallo, numero massimo di backup da conservare, backup all'uscita on/off, notifica on/off, più un bottone per ripristinare i valori predefiniti.

## Dove vengono salvati i backup

`<cartella del gioco>/backups/<nome mondo>/backup_<numero>_<timestamp>.zip`

Il bottone "Apri cartella" nella schermata Backups apre direttamente questa cartella in Esplora File.

## Requisiti

- Fabric Loader 0.19.0+
- Fabric API
- Java 21+
- Minecraft 1.21.11

## Stato del progetto

In sviluppo attivo. Le funzionalità sopra sono implementate e testate (compilazione, avvio, creazione/ripristino/eliminazione backup reali, scheduler automatico verificati con un mondo vero). Non ancora pubblicata.

## Licenza

MIT
