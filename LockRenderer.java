package de.vivi.dropschutz;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Zeichnet das Schloss-Symbol unten rechts im 16x16-Slot (rein visuell). */
public final class LockRenderer {
    private static final int GOLD = 0xFFFFC83C;   // Drop-Schutz
    private static final int CYAN = 0xFF46D2FF;   // Interaktionsschutz

    private LockRenderer() {}

    public static void draw(GuiGraphicsExtractor g, int x, int y, boolean drop, boolean interact) {
        if (!drop && !interact) return;
        g.fill(x + 9, y + 9, x + 17, y + 17, 0xB0000000);
        g.fill(x + 11, y + 10, x + 15, y + 11, 0xFFE0E0E0);
        g.fill(x + 11, y + 10, x + 12, y + 13, 0xFFE0E0E0);
        g.fill(x + 14, y + 10, x + 15, y + 13, 0xFFE0E0E0);
        if (drop && interact) {
            g.fill(x + 10, y + 13, x + 13, y + 16, GOLD);
            g.fill(x + 13, y + 13, x + 16, y + 16, CYAN);
        } else {
            g.fill(x + 10, y + 13, x + 16, y + 16, drop ? GOLD : CYAN);
        }
        g.fill(x + 12, y + 14, x + 13, y + 15, 0xFF000000);
    }
}
