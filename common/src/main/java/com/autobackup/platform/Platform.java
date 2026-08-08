package com.autobackup.platform;

import java.nio.file.Path;
import java.util.ServiceLoader;

/**
 * Le uniche due cose che il codice condiviso ha bisogno di chiedere al mod loader.
 * Ogni modulo di piattaforma (fabric/forge/neoforge) ne registra un'implementazione
 * via {@link ServiceLoader} in {@code META-INF/services}.
 *
 * <p>Prima erano chiamate dirette a {@code FabricLoader}: erano le sole righe che
 * impedivano a {@code BackupManager} e {@code BackupSettings} di essere Java puro.
 */
public interface Platform {

    /** La cartella {@code .minecraft} (o la {@code run/} in sviluppo). */
    Path gameDir();

    /** La cartella {@code config/}, dove finisce {@code autobackup.json}. */
    Path configDir();

    static Platform get() {
        return Holder.INSTANCE;
    }

    final class Holder {
        // Il classloader va passato esplicitamente: la variante a un argomento usa il
        // class loader del thread corrente, che sotto Knot (Fabric) o ModLauncher
        // (Forge/NeoForge) non e' detto veda i META-INF/services della mod.
        private static final Platform INSTANCE = find();
        private static Platform find() {
            java.util.Iterator<Platform> it = ServiceLoader.load(Platform.class, Platform.class.getClassLoader()).iterator();
            if (it.hasNext()) return it.next();
            throw new IllegalStateException("Nessuna implementazione di Platform trovata: il modulo di piattaforma non e' stato incluso nel jar, oppure manca META-INF/services.");
        }

        private Holder() {
        }
    }
}
