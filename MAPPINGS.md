# Yarn → Mojmap: tabella verificata

Non a memoria: ogni riga è stata confermata compilando contro il jar MC rimappato
(`neoforge-21.11.45-minecraft-merged-mojang`, MC 1.21.11) o leggendone il bytecode con `javap`.

Serve perché il progetto multiloader condivide **un solo sorgente** tra Fabric/Forge/NeoForge,
e l'unico set di mappature comune a tutti e tre è Mojmap.

## Classi

| Yarn | Mojmap |
|---|---|
| `client.MinecraftClient` | `client.Minecraft` |
| `client.gui.DrawContext` | `client.gui.GuiGraphics` |
| `client.gui.ScreenRect` | `client.gui.navigation.ScreenRectangle` |
| `client.gui.screen.Screen` | `client.gui.screens.Screen` |
| `client.gui.screen.ConfirmScreen` | `client.gui.screens.ConfirmScreen` |
| `client.gui.screen.GameMenuScreen` | `client.gui.screens.PauseScreen` |
| `client.gui.screen.world.SelectWorldScreen` | `client.gui.screens.worldselection.SelectWorldScreen` |
| `client.gui.tab.Tab` | `client.gui.components.tabs.Tab` |
| `client.gui.tab.TabManager` | `client.gui.components.tabs.TabManager` |
| `client.gui.tab.GridScreenTab` | `client.gui.components.tabs.GridLayoutTab` |
| `client.gui.widget.TabNavigationWidget` | `client.gui.components.tabs.TabNavigationBar` |
| `client.gui.widget.ButtonWidget` | `client.gui.components.Button` |
| `client.gui.widget.CyclingButtonWidget` | `client.gui.components.CycleButton` |
| `client.gui.widget.TextIconButtonWidget` | `client.gui.components.SpriteIconButton` |
| `client.gui.widget.TextWidget` | `client.gui.components.StringWidget` |
| `client.gui.widget.GridWidget` | `client.gui.layouts.GridLayout` |
| `client.option.KeyBinding` | `client.KeyMapping` |
| `screen.ScreenTexts` | `network.chat.CommonComponents` |
| `text.Text` | `network.chat.Component` |
| `util.Identifier` | **`resources.Identifier`** (vedi nota) |

## Metodi e campi

| Yarn | Mojmap |
|---|---|
| `addDrawableChild(w)` | `addRenderableWidget(w)` |
| `remove(w)` | `removeWidget(w)` |
| `this.client` | `this.minecraft` |
| `this.textRenderer` | `this.font` |
| `client.currentScreen` | `minecraft.screen` |
| `clearAndInit()` | `rebuildWidgets()` |
| `refreshWidgetPositions()` | `repositionElements()` |
| `close()` | `onClose()` |
| `Text.translatable/literal` | `Component.translatable/literal` |
| `ScreenTexts.DONE` | `CommonComponents.GUI_DONE` |
| `context.drawCenteredTextWithShadow` | `g.drawCenteredString` |
| `context.drawTextWithShadow` | `g.drawString` |
| `textRenderer.getWidth(t)` | `font.width(t)` |
| `textRenderer.fontHeight` | `font.lineHeight` |
| `server.getSaveProperties().getLevelName()` | `server.getWorldData().getLevelName()` |
| `KeyBinding.wasPressed()` | `KeyMapping.consumeClick()` |
| `ButtonWidget.builder(..).position(x,y)` | `Button.builder(..)`**`.pos(x,y)`** |
| `CyclingButtonWidget..build(x,y,w,h,txt,cb)` | `CycleButton..`**`create(x,y,w,h,txt,cb)`** |
| `TabNavigationWidget.builder(..).tabs(..)` | `TabNavigationBar.builder(..)`**`.addTabs(..)`** |
| `TextIconButtonWidget..texture(id,w,h)` | `SpriteIconButton..`**`.sprite(id,w,h)`** |
| `GridScreenTab.grid` | `GridLayoutTab.layout` |
| `grid.createAdder(n)` | `layout.createRowHelper(n)` |
| `adder.add(w, span)` | `rowHelper.addChild(w, span)` |

## Trappole trovate dal vivo

1. **`ResourceLocation` non esiste più in 1.21.11.** Mojang l'ha rinominata **`Identifier`**
   (`net.minecraft.resources.Identifier`), adottando il nome che prima era solo di Yarn.
   Il nome cambia lungo la matrice di versioni: sulle versioni più vecchie è
   `net.minecraft.resources.ResourceLocation`. È uno dei punti che Stonecutter deve gestire.
2. `Button.Builder` usa `pos()`, **non** `position()` (che è il nome Yarn).
3. `CycleButton.Builder` termina con `create()`, **non** `build()`.
4. Architectury Loom seleziona il loader con la property **`loom.platform`**
   (`fabric`/`forge`/`neoforge`) nel `gradle.properties` del sottoprogetto — senza quella,
   la configurazione `neoForge`/`forge` non esiste e il build fallisce in valutazione.
5. Il setup NeoForge va in **`Java heap space`** con meno di ~4G: serve
   `org.gradle.jvmargs=-Xmx6G` (il vecchio `-Xmx2G` single-loader non basta più).
