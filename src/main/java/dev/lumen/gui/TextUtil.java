package dev.lumen.gui;

import dev.lumen.render.CustomRenderer;

import java.util.ArrayList;
import java.util.List;

public final class TextUtil {
    private TextUtil() {}

    /** Greedy word wrap. Allocates; call only when the text or width changes. */
    public static List<String> wrap(String text, float maxWidth, float size, boolean bold) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isEmpty()) return lines;
        for (String paragraph : text.split("\n")) {
            String[] words = paragraph.split(" ");
            StringBuilder line = new StringBuilder();
            for (String word : words) {
                String candidate = line.length() == 0 ? word : line + " " + word;
                if (CustomRenderer.width(candidate, size, bold) <= maxWidth || line.length() == 0) {
                    line.setLength(0);
                    line.append(candidate);
                } else {
                    lines.add(line.toString());
                    line.setLength(0);
                    line.append(word);
                }
            }
            if (line.length() > 0) lines.add(line.toString());
        }
        return lines;
    }

    /** Shortens text with an ellipsis to fit. Allocates; cache the result. */
    public static String ellipsize(String text, float maxWidth, float size, boolean bold) {
        if (CustomRenderer.width(text, size, bold) <= maxWidth) return text;
        String ell = "…";
        int lo = 0, hi = text.length();
        while (lo < hi) {
            int mid = (lo + hi + 1) / 2;
            if (CustomRenderer.width(text.substring(0, mid) + ell, size, bold) <= maxWidth) lo = mid;
            else hi = mid - 1;
        }
        return text.substring(0, lo).trim() + ell;
    }
}
