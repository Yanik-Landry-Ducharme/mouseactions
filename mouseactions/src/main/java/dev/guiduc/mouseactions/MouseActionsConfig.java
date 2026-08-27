package dev.guiduc.mouseactions;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Simple JSON config, written to {@code config/mouseactions.json}.
 * Mirrors the toggles Mouse Tweaks exposes. Edit the file and restart the game
 * (or rejoin a world) to apply changes.
 */
public class MouseActionsConfig {

    /** Master switch for every tweak. */
    public boolean enabled = true;

    /** Right-drag over slots to place one item per pass (repeatable on the same slot). */
    public boolean rmbTweak = true;

    /**
     * Left-drag while holding an item.
     *  - no modifier: gather all matching items onto the cursor.
     *  - with Shift : quick-move (shift-click) every matching stack instead.
     */
    public boolean lmbTweakWithItem = true;

    /** Shift + left-drag with an empty cursor: quick-move every stack you touch. */
    public boolean lmbTweakWithoutItem = true;

    /** Scroll the wheel over a slot to move items between the two inventories. */
    public boolean wheelTweak = true;

    /**
     * 0 = scroll down pushes items OUT of the hovered slot, scroll up pulls
     *     matching items IN to it (Mouse Tweaks default).
     * 1 = inverted.
     */
    public int wheelScrollDirection = 0;

    /** false = one item per scroll notch (Mouse Tweaks default). true = a whole stack per notch. */
    public boolean wheelStackMode = false;

    /** When pulling/searching the other inventory: 0 = top-to-bottom, 1 = bottom-to-top. */
    public int wheelSearchOrder = 0;

    // --- loading / saving -------------------------------------------------

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH =
            FabricLoader.getInstance().getConfigDir().resolve("mouseactions.json");

    private static MouseActionsConfig INSTANCE = new MouseActionsConfig();

    public static MouseActionsConfig get() {
        return INSTANCE;
    }

    public static void load() {
        try {
            if (Files.exists(PATH)) {
                try (Reader r = Files.newBufferedReader(PATH)) {
                    MouseActionsConfig cfg = GSON.fromJson(r, MouseActionsConfig.class);
                    if (cfg != null) {
                        INSTANCE = cfg;
                    }
                }
            }
            save(); // create the file on first run / add any newly-introduced fields
        } catch (Exception e) {
            MouseActionsClient.LOGGER.warn("[Mouse Actions] Could not read config, using defaults", e);
            INSTANCE = new MouseActionsConfig();
        }
    }

    public static void save() {
        try {
            Files.createDirectories(PATH.getParent());
            try (Writer w = Files.newBufferedWriter(PATH)) {
                GSON.toJson(INSTANCE, w);
            }
        } catch (Exception e) {
            MouseActionsClient.LOGGER.warn("[Mouse Actions] Could not write config", e);
        }
    }
}
