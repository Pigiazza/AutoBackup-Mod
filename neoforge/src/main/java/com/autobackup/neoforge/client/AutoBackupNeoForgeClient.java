package com.autobackup.neoforge.client;

import com.autobackup.AutoBackupCore;
import com.autobackup.client.BackupToasts;
import com.autobackup.client.BackupsScreen;
import com.autobackup.client.ScreenHooks;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Lato client NeoForge: keybind, notifica HUD e bottoni nelle schermate vanilla.
 *
 * <p>In NeoForge 21.11 l'annotazione {@code @EventBusSubscriber} non ha piu' l'attributo
 * {@code bus}: registra solo sul bus di gioco. Gli eventi sul mod bus (qui
 * {@link RegisterKeyMappingsEvent}) vanno agganciati nel costruttore {@code @Mod},
 * a cui il loader passa l'{@link IEventBus} del mod.
 */
@Mod(value = AutoBackupCore.MOD_ID, dist = Dist.CLIENT)
public final class AutoBackupNeoForgeClient {

    static final KeyMapping OPEN_BACKUPS_KEY =
            new KeyMapping("key.autobackup.open_backups", -1, KeyMapping.Category.MISC);

    public AutoBackupNeoForgeClient(IEventBus modEventBus) {
        AutoBackupCore.setNotifier(BackupToasts::notifyBackupCreated);
        modEventBus.addListener(AutoBackupNeoForgeClient::onRegisterKeyMappings);
    }

    private static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(OPEN_BACKUPS_KEY);
    }

    /** Eventi sul bus di gioco, lato client. */
    @EventBusSubscriber(modid = AutoBackupCore.MOD_ID, value = Dist.CLIENT)
    public static final class GameBus {

        private GameBus() {
        }

        /** Sostituisce il vecchio mixin: nessun target testuale da aggiornare per versione. */
        @SubscribeEvent
        public static void onScreenInit(ScreenEvent.Init.Post event) {
            ScreenHooks.onScreenInit(event.getScreen(), event::addListener);
        }

        @SubscribeEvent
        public static void onRenderGui(RenderGuiEvent.Post event) {
            BackupToasts.render(event.getGuiGraphics());
        }

        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            Minecraft client = Minecraft.getInstance();
            while (OPEN_BACKUPS_KEY.consumeClick()) {
                if (client.screen == null) {
                    MinecraftServer server = client.getSingleplayerServer();
                    String currentWorld = server != null ? server.getWorldData().getLevelName() : null;
                    client.setScreen(new BackupsScreen(null, currentWorld));
                }
            }
        }
    }
}
