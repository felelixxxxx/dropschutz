package de.vivi.dropschutz.gui;

import de.vivi.dropschutz.LockRenderer;
import de.vivi.dropschutz.ProtectionConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Menü im Teddybär-Look. Klickbare Flächen sind echte (unsichtbar übermalte) Buttons,
 * die Optik zeichnet die Klasse selbst darüber.
 */
public class ProtectionScreen extends Screen {
    // Teddy-Farben
    private static final int CARAMEL = 0xFFC68B59, CARAMEL_D = 0xFFA87043, CREAM = 0xFFF7E8D4, CREAM_D = 0xFFE6D2B5;
    private static final int BROWN = 0xFF4A3328, BROWN_D = 0xFF3A281F, BROWN_L = 0xFF6A4B3A;
    private static final int PINK = 0xFFF2A7B5, HONEY = 0xFFFFC857, HONEY_L = 0xFFFFE2A8, MUTED = 0xFF8A6A55;

    private static final String[] CATS = {"Alle Items", "Werkzeuge", "Waffen", "Rüstung", "Baumaterialien",
            "Nahrung", "Redstone", "Transport", "Tränke", "Sonstige Items"};

    private record Entry(Item item, ItemStack stack, String id, String name, String lname, int cat) {}

    private record Cell(Button btn, Entry entry, int x, int y) {}

    private static List<Entry> ALL;

    private final List<Entry> view = new ArrayList<>();
    private final List<Cell> cells = new ArrayList<>();
    private final List<Button> catBtns = new ArrayList<>();
    private EditBox search;
    private Button btnAll, btnNone, btnReset, btnSettings, upBtn, downBtn, trackBtn, toggleBtn, closeBtn;
    private int cat = 0, scroll = 0, cols = 1, visRows = 1, gx, gy, gw, gh, sbx, searchW, lastMy;
    private int bBw, bBy;
    private Entry selected;
    private int pendingAction = -1; // 0 = alle schützen, 1 = alle freigeben, 2 = zurücksetzen
    private long pendingTime = 0;

    public ProtectionScreen() {
        super(Component.literal("Vivis Drop Schutz"));
    }

    // ---------- Item-Liste ----------
    private static void buildAll() {
        ALL = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR) continue;
            ItemStack st = item.getDefaultInstance();
            String id = BuiltInRegistries.ITEM.getKey(item).toString();
            String name = st.getHoverName().getString();
            ALL.add(new Entry(item, st, id, name, name.toLowerCase(Locale.ROOT), categorize(item, st, id)));
        }
        ALL.sort((a, b) -> a.id.compareTo(b.id));
    }

    private static int categorize(Item item, ItemStack st, String id) {
        String p = id.substring(id.indexOf(':') + 1);
        if (st.has(DataComponents.POTION_CONTENTS) && p.contains("potion")) return 8;
        if (st.has(DataComponents.FOOD)) return 5;
        var eq = st.get(DataComponents.EQUIPPABLE);
        if (eq != null && eq.slot().isArmor()) return 3;
        if (st.is(ItemTags.SWORDS) || p.equals("bow") || p.equals("crossbow") || p.equals("trident")
                || p.equals("mace") || p.endsWith("_axe")) return 2;
        if (st.is(ItemTags.PICKAXES) || st.is(ItemTags.SHOVELS) || st.is(ItemTags.HOES)
                || p.equals("shears") || p.equals("fishing_rod") || p.equals("flint_and_steel")) return 1;
        if (p.contains("minecart") || p.contains("rail") || p.contains("boat") || p.contains("raft")
                || p.equals("saddle") || p.endsWith("_on_a_stick")) return 7;
        if (p.contains("redstone") || p.contains("repeater") || p.contains("comparator") || p.contains("piston")
                || p.equals("observer") || p.equals("hopper") || p.equals("dropper") || p.equals("dispenser")
                || p.equals("lever") || p.endsWith("_button") || p.endsWith("_pressure_plate")
                || p.equals("tripwire_hook") || p.equals("daylight_detector") || p.equals("target")
                || p.equals("tnt") || p.equals("note_block") || p.equals("lightning_rod")) return 6;
        if (item instanceof BlockItem) return 4;
        return 9;
    }

    // ---------- Aufbau ----------
    @Override
    protected void init() {
        if (ALL == null) buildAll();
        cells.clear();
        catBtns.clear();
        selected = null;

        gx = 116;
        gy = 46;
        int gwRaw = Math.max(44, width - gx - 12 - 22);
        cols = Math.max(1, gwRaw / 22);
        gw = cols * 22;
        gh = Math.max(44, height - gy - 40);
        visRows = Math.max(1, gh / 22);
        sbx = gx + gw + 6;

        searchW = Math.max(80, width - gx - 220);
        search = new EditBox(font, gx, 22, searchW, 16, Component.literal("Suche"));
        search.setHint(Component.literal("Suche nach Name oder ID ..."));
        search.setResponder(s -> refilter());
        addRenderableWidget(search);
        setInitialFocus(search);

        btnSettings = addRenderableWidget(Button.builder(Component.empty(), b -> ProtectionConfig.toggleShowIds())
                .bounds(width - 112, 20, 100, 20).build());

        for (int i = 0; i < CATS.length; i++) {
            final int ci = i;
            catBtns.add(addRenderableWidget(Button.builder(Component.empty(), b -> {
                cat = ci;
                refilter();
            }).bounds(10, 46 + i * 22, 96, 20).build()));
        }

        upBtn = addRenderableWidget(Button.builder(Component.empty(), b -> scrollBy(-1))
                .bounds(sbx, gy, 16, 16).build());
        downBtn = addRenderableWidget(Button.builder(Component.empty(), b -> scrollBy(1))
                .bounds(sbx, gy + gh - 16, 16, 16).build());
        trackBtn = addRenderableWidget(Button.builder(Component.empty(), b -> jumpToMouse())
                .bounds(sbx, gy + 18, 16, Math.max(8, gh - 36)).build());

        bBw = Math.min(140, (gw - 8) / 3);
        bBy = height - 28;
        btnAll = addRenderableWidget(Button.builder(Component.empty(), b -> confirm(0))
                .bounds(gx, bBy, bBw, 20).build());
        btnNone = addRenderableWidget(Button.builder(Component.empty(), b -> confirm(1))
                .bounds(gx + bBw + 4, bBy, bBw, 20).build());
        btnReset = addRenderableWidget(Button.builder(Component.empty(), b -> confirm(2))
                .bounds(gx + 2 * (bBw + 4), bBy, bBw, 20).build());

        refilter();
    }

    private void refilter() {
        view.clear();
        String q = search == null ? "" : search.getValue().toLowerCase(Locale.ROOT).trim();
        for (Entry e : ALL) {
            if (cat != 0 && e.cat != cat) continue;
            if (!q.isEmpty() && !e.lname.contains(q) && !e.id.contains(q)) continue;
            view.add(e);
        }
        scroll = 0;
        rebuildGrid();
    }

    private int maxScroll() {
        int rows = (view.size() + cols - 1) / cols;
        return Math.max(0, rows - visRows);
    }

    private void scrollBy(int d) {
        scroll = Math.max(0, Math.min(scroll + d, maxScroll()));
        rebuildGrid();
    }

    private void jumpToMouse() {
        int ty = gy + 18, th = Math.max(8, gh - 36);
        double f = Math.max(0, Math.min(1, (lastMy - ty) / (double) th));
        scroll = Math.max(0, Math.min((int) Math.round(f * maxScroll()), maxScroll()));
        rebuildGrid();
    }

    /** Legt für die sichtbaren Zellen je einen klickbaren Button an. */
    private void rebuildGrid() {
        for (Cell c : cells) removeWidget(c.btn);
        cells.clear();
        if (selected != null) return;
        for (int r = 0; r < visRows; r++) {
            for (int col = 0; col < cols; col++) {
                int idx = (scroll + r) * cols + col;
                if (idx >= view.size()) return;
                Entry e = view.get(idx);
                int x = gx + col * 22, y = gy + r * 22;
                Button b = Button.builder(Component.empty(), btn -> openDialog(e)).bounds(x, y, 20, 20).build();
                addRenderableWidget(b);
                cells.add(new Cell(b, e, x, y));
            }
        }
    }

    private void setMainActive(boolean a) {
        search.active = a;
        btnSettings.active = a;
        btnAll.active = a;
        btnNone.active = a;
        btnReset.active = a;
        upBtn.active = a;
        downBtn.active = a;
        trackBtn.active = a;
        for (Button b : catBtns) b.active = a;
    }

    private int dw() { return 220; }
    private int dh() { return 104; }
    private int dx() { return (width - dw()) / 2; }
    private int dy() { return (height - dh()) / 2; }

    private void openDialog(Entry e) {
        selected = e;
        rebuildGrid(); // entfernt alle Zellen-Buttons
        setMainActive(false);
        toggleBtn = addRenderableWidget(Button.builder(Component.empty(),
                b -> ProtectionConfig.setDrop(selected.id, !ProtectionConfig.isDrop(selected.item)))
                .bounds(dx() + 12, dy() + 44, dw() - 24, 22).build());
        closeBtn = addRenderableWidget(Button.builder(Component.empty(), b -> closeDialog())
                .bounds(dx() + 12, dy() + 74, dw() - 24, 22).build());
    }

    private void closeDialog() {
        removeWidget(toggleBtn);
        removeWidget(closeBtn);
        selected = null;
        setMainActive(true);
        rebuildGrid();
    }

    /** Zweistufige Bestätigung (innerhalb 3 s erneut klicken), gegen versehentliche Änderungen. */
    private void confirm(int action) {
        long now = System.currentTimeMillis();
        if (pendingAction == action && now - pendingTime < 3000) {
            List<String> ids = new ArrayList<>();
            for (Entry e : view) ids.add(e.id);
            if (action == 0) ProtectionConfig.setAll(ids, true);
            else if (action == 1) ProtectionConfig.setAll(ids, false);
            else ProtectionConfig.resetAll();
            pendingAction = -1;
        } else {
            pendingAction = action;
            pendingTime = now;
        }
    }

    // ---------- Zeichnen ----------
    private static void rbox(GuiGraphicsExtractor g, int x, int y, int w, int h, int c) {
        g.fill(x + 1, y, x + w - 1, y + h, c);
        g.fill(x, y + 1, x + w, y + h - 1, c);
    }

    private void ctext(GuiGraphicsExtractor g, String s, int x, int y, int w, int h, int color) {
        g.text(font, s, x + (w - font.width(s)) / 2, y + (h - 8) / 2 + 1, color, false);
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static void bear(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x, y, x + 9, y + 9, CARAMEL_D);
        g.fill(x + 23, y, x + 32, y + 9, CARAMEL_D);
        g.fill(x + 2, y + 2, x + 7, y + 7, PINK);
        g.fill(x + 25, y + 2, x + 30, y + 7, PINK);
        rbox(g, x + 1, y + 5, 30, 28, CARAMEL);
        rbox(g, x + 9, y + 17, 14, 12, CREAM);
        g.fill(x + 13, y + 18, x + 19, y + 22, BROWN_D);
        g.fill(x + 15, y + 22, x + 17, y + 25, BROWN_D);
        g.fill(x + 7, y + 13, x + 11, y + 17, BROWN_D);
        g.fill(x + 21, y + 13, x + 25, y + 17, BROWN_D);
        g.fill(x + 8, y + 14, x + 9, y + 15, CREAM);
        g.fill(x + 22, y + 14, x + 23, y + 15, CREAM);
        g.fill(x + 3, y + 19, x + 8, y + 23, PINK);
        g.fill(x + 24, y + 19, x + 29, y + 23, PINK);
    }

    private static void paw(GuiGraphicsExtractor g, int x, int y, int c) {
        g.fill(x + 4, y + 6, x + 12, y + 13, c);
        g.fill(x + 1, y + 3, x + 4, y + 7, c);
        g.fill(x + 5, y, x + 8, y + 4, c);
        g.fill(x + 9, y, x + 12, y + 4, c);
        g.fill(x + 13, y + 3, x + 16, y + 7, c);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        int mx = g.mouseX(), my = g.mouseY();
        lastMy = my;
        boolean dialog = selected != null;

        // Kopfleiste (Suchfeld bleibt frei)
        g.fill(0, 0, width, 22, BROWN);
        g.fill(0, 22, gx - 2, 44, BROWN);
        g.fill(gx + searchW + 2, 22, width, 44, BROWN);
        g.fill(gx - 2, 38, gx + searchW + 2, 44, BROWN);
        g.fill(0, 44, width, 46, CARAMEL);
        bear(g, 8, 6);
        g.text(font, "Vivis Drop Schutz", 48, 13, CREAM, true);
        g.text(font, "Teddy-Wächter", 48, 26, HONEY, false);
        String cnt = "Geschützt: " + ProtectionConfig.count();
        g.text(font, cnt, width - 120 - font.width(cnt), 27, CREAM, true);
        boolean hs = !dialog && in(mx, my, width - 112, 20, 100, 20);
        rbox(g, width - 112, 20, 100, 20, hs ? HONEY_L : CREAM);
        ctext(g, "IDs: " + (ProtectionConfig.showIds() ? "an" : "aus"), width - 112, 20, 100, 20, BROWN);

        // Seitenleiste
        for (int i = 0; i < CATS.length; i++) {
            int y = 46 + i * 22;
            boolean hov = !dialog && in(mx, my, 10, y, 96, 20);
            int bg = i == cat ? HONEY : hov ? CARAMEL : BROWN_L;
            rbox(g, 10, y, 96, 20, bg);
            ctext(g, CATS[i], 10, y, 96, 20, i == cat ? BROWN : CREAM);
        }
        paw(g, 20, 46 + CATS.length * 22 + 10, CARAMEL);
        paw(g, 56, 46 + CATS.length * 22 + 20, CARAMEL_D);

        // Raster
        rbox(g, gx - 5, gy - 5, gw + 10, gh + 10, BROWN_D);
        Cell hover = null;
        for (Cell c : cells) {
            boolean d = ProtectionConfig.isDrop(c.entry.item);
            boolean hov = !dialog && in(mx, my, c.x, c.y, 20, 20);
            rbox(g, c.x, c.y, 20, 20, d ? HONEY : hov ? HONEY_L : CREAM);
            g.item(c.entry.stack, c.x + 2, c.y + 2);
            if (d) LockRenderer.draw(g, c.x + 2, c.y + 2);
            if (hov) hover = c;
        }
        if (view.isEmpty()) g.text(font, "Keine Items gefunden.", gx + 4, gy + 4, CREAM_D, false);

        // Scrollleiste
        int max = maxScroll();
        rbox(g, sbx, gy, 16, gh, BROWN_D);
        boolean hu = !dialog && in(mx, my, sbx, gy, 16, 16), hd = !dialog && in(mx, my, sbx, gy + gh - 16, 16, 16);
        rbox(g, sbx + 1, gy + 1, 14, 14, hu ? HONEY_L : CARAMEL);
        rbox(g, sbx + 1, gy + gh - 15, 14, 14, hd ? HONEY_L : CARAMEL);
        g.fill(sbx + 6, gy + 5, sbx + 10, gy + 6, BROWN);
        g.fill(sbx + 5, gy + 6, sbx + 11, gy + 7, BROWN);
        g.fill(sbx + 4, gy + 7, sbx + 12, gy + 8, BROWN);
        g.fill(sbx + 4, gy + gh - 8, sbx + 12, gy + gh - 7, BROWN);
        g.fill(sbx + 5, gy + gh - 7, sbx + 11, gy + gh - 6, BROWN);
        g.fill(sbx + 6, gy + gh - 6, sbx + 10, gy + gh - 5, BROWN);
        int ty = gy + 18, th = Math.max(8, gh - 36);
        int rows = (view.size() + cols - 1) / cols;
        int bh = max == 0 ? th : Math.max(14, th * visRows / Math.max(1, rows));
        int by = max == 0 ? ty : ty + (th - bh) * scroll / max;
        rbox(g, sbx + 2, by, 12, bh, max == 0 ? CARAMEL_D : HONEY);

        // untere Buttons
        boolean pend = pendingAction >= 0 && System.currentTimeMillis() - pendingTime < 3000;
        String[] labels = {"Alle schützen", "Alle freigeben", "Einstellungen zurücksetzen"};
        for (int i = 0; i < 3; i++) {
            int x = gx + i * (bBw + 4);
            boolean p = pend && pendingAction == i;
            boolean hov = !dialog && in(mx, my, x, bBy, bBw, 20);
            rbox(g, x, bBy, bBw, 20, p ? PINK : hov ? HONEY_L : CARAMEL);
            String s = p ? "Wirklich? Nochmal klicken" : labels[i];
            if (font.width(s) > bBw - 4) s = p ? "Nochmal klicken" : (i == 2 ? "Zurücksetzen" : s);
            ctext(g, s, x, bBy, bBw, 20, BROWN);
        }

        // Item-Fenster
        if (dialog) {
            g.fill(0, 0, width, height, 0xA0000000);
            int w = dw(), h = dh(), dx = dx(), dy = dy();
            g.fill(dx + 8, dy - 6, dx + 22, dy + 4, CARAMEL_D);
            g.fill(dx + w - 22, dy - 6, dx + w - 8, dy + 4, CARAMEL_D);
            g.fill(dx + 11, dy - 3, dx + 19, dy + 3, PINK);
            g.fill(dx + w - 19, dy - 3, dx + w - 11, dy + 3, PINK);
            rbox(g, dx - 3, dy - 3, w + 6, h + 6, BROWN_D);
            rbox(g, dx, dy, w, h, CREAM);
            g.fill(dx + 12, dy + 10, dx + 34, dy + 32, CREAM_D);
            g.item(selected.stack, dx + 15, dy + 13);
            g.text(font, selected.name, dx + 40, dy + 12, BROWN, false);
            g.text(font, selected.id, dx + 40, dy + 24, MUTED, false);
            boolean on = ProtectionConfig.isDrop(selected.item);
            boolean ht = in(mx, my, dx + 12, dy + 44, w - 24, 22);
            rbox(g, dx + 12, dy + 44, w - 24, 22, on ? (ht ? HONEY_L : HONEY) : (ht ? CREAM : CREAM_D));
            ctext(g, "Drop-Schutz: " + (on ? "AN" : "AUS"), dx + 12, dy + 44, w - 24, 22, BROWN);
            boolean hc = in(mx, my, dx + 12, dy + 74, w - 24, 22);
            rbox(g, dx + 12, dy + 74, w - 24, 22, hc ? 0xFFF8C0CA : PINK);
            ctext(g, "Fertig", dx + 12, dy + 74, w - 24, 22, BROWN);
        } else if (hover != null) {
            drawTip(g, mx, my, hover.entry);
        }
    }

    private void drawTip(GuiGraphicsExtractor g, int mx, int my, Entry e) {
        boolean ids = ProtectionConfig.showIds();
        int w = Math.max(font.width(e.name), ids ? font.width(e.id) : 0) + 10;
        int h = ids ? 28 : 16;
        int x = Math.min(mx + 10, width - w - 2), y = Math.min(my + 10, height - h - 2);
        rbox(g, x - 1, y - 1, w + 2, h + 2, CARAMEL_D);
        rbox(g, x, y, w, h, BROWN);
        g.text(font, e.name, x + 5, y + 4, CREAM, true);
        if (ids) g.text(font, e.id, x + 5, y + 16, CREAM_D, false);
    }

    // ---------- Eingabe ----------
    @Override
    public boolean mouseScrolled(double mx, double my, double hAmount, double vAmount) {
        if (selected == null) scrollBy(-(int) Math.signum(vAmount));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
