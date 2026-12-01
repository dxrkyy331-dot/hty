package dev.lumen.render;

import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.HashMap;

/**
 * Custom typography through Minecraft's own TTF font provider (assets/lumen/font/*.json), so glyphs are rasterised
 * by vanilla with oversampling and render crisply at any GUI scale. Styled {@link Text} objects are cached per string
 * so nothing is allocated for labels that are drawn every frame.
 */
public final class FontManager {
    private FontManager() {}

    public enum Family {
        INTER("Inter", "inter", 0f),
        MONTSERRAT("Montserrat", "montserrat", 0f),
        DM_SANS("DM Sans", "dmsans", 0f),
        MINECRAFT("Minecraft", null, 0f);

        public final String displayName;
        final Style regular;
        final Style bold;
        final float yOffset;

        Family(String displayName, String id, float yOffset) {
            this.displayName = displayName;
            this.yOffset = yOffset;
            if (id == null) {
                this.regular = Style.EMPTY;
                this.bold = Style.EMPTY;
            } else {
                this.regular = Style.EMPTY.withFont(Identifier.of("lumen", id));
                this.bold = Style.EMPTY.withFont(Identifier.of("lumen", id + "_bold"));
            }
        }

        public static Family byName(String name) {
            for (Family f : values()) if (f.displayName.equalsIgnoreCase(name)) return f;
            return INTER;
        }
    }

    private static final int CACHE_LIMIT = 1024;
    @SuppressWarnings("unchecked")
    private static final HashMap<String, Text>[] CACHES = new HashMap[Family.values().length * 2];

    static {
        for (int i = 0; i < CACHES.length; i++) CACHES[i] = new HashMap<>(256);
    }

    private static Family family = Family.INTER;
    /** Temporary override (HUD elements may pick their own font). */
    private static Family override;

    public static void setFamily(Family f) { family = f == null ? Family.INTER : f; }

    public static Family family() { return family; }

    public static void setOverride(Family f) { override = f; }

    public static Family active() { return override != null ? override : family; }

    public static float yOffset() { return active().yOffset; }

    public static Text text(String s, boolean bold) {
        Family f = active();
        HashMap<String, Text> cache = CACHES[f.ordinal() * 2 + (bold ? 1 : 0)];
        Text t = cache.get(s);
        if (t == null) {
            if (cache.size() >= CACHE_LIMIT) cache.clear();
            MutableText m = Text.literal(s);
            t = f == Family.MINECRAFT ? m : m.setStyle(bold ? f.bold : f.regular);
            cache.put(s, t);
        }
        return t;
    }

    public static void clearCaches() {
        for (HashMap<String, Text> c : CACHES) c.clear();
    }
}
