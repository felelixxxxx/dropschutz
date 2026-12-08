package de.vivi.dropschutz;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Zeichnet das Schloss-Symbol oben rechts im 16x16-Slot (rein visuell), damit die Stack-Anzahl sichtbar bleibt. */
public final class LockRenderer {
    private static final int GOLD = 0xFFFFC83C;

    private LockRenderer() {}

    public static void draw(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x + 9, y, x + 17, y + 8, 0xB0000000);                 // dezenter Hintergrund
        g.fill(x + 11, y + 1, x + 15, y + 2, 0xFFE0E0E0);            // Bügel oben
        g.fill(x + 11, y + 1, x + 12, y + 4, 0xFFE0E0E0);            // Bügel links
        g.fill(x + 14, y + 1, x + 15, y + 4, 0xFFE0E0E0);            // Bügel rechts
        g.fill(x + 10, y + 4, x + 16, y + 7, GOLD);                  // Körper
        g.fill(x + 12, y + 5, x + 13, y + 6, 0xFF000000);            // Schlüsselloch
    }
}
