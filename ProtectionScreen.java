package de.vivi.dropschutz.gui;

import de.vivi.dropschutz.LockRenderer;
import de.vivi.dropschutz.ProtectionConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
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

public class ProtectionScreen extends Screen {
    private static final String[] CATS = {"Alle Items", "Werkzeuge", "Waffen", "Rüstung", "Baumaterialien",
            "Nahrung", "Redstone", "Transport", "Tränke", "Sonstige Items"};

    private record Entry(Item item, ItemStack stack, String id, String name, String lname, int cat) {}

    private static List<Entry> ALL;

    private final List<Entry> view = new ArrayList<>();
    private EditBox search;
    private Button btnAll, btnNone, btnReset, btnSettings;
    private int cat = 0, scroll = 0, cols = 1, visRows = 1, gx, gy, gw, gh;
    private Entry selected;
    private int pendingAction = -1; // 0 = alle schützen, 1 = alle freigeben, 2 = zurücksetzen
    private long pendingTime = 0;

    public ProtectionScreen() {
        super(Component.literal("Vivis Drop Schutz"));
    }

    // ---------- Aufbau der Item-Liste ----------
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

    // ---------- Init ----------
    @Override
    protected void init() {
        if (ALL == null) buildAll();
        gx = 116; gy = 46;
        gw = Math.max(44, width - gx - 12);
        gh = Math.max(44, height - gy - 40);
        cols = Math.max(1, gw / 22);
        visRows = Math.max(1, gh / 22);

        search = new EditBox(font, gx, 22, Math.max(80, width - gx - 220), 16, Component.literal("Suche"));
        search.setHint(Component.literal("Suche nach Name oder ID ..."));
        search.setResponder(s -> refilter());
        addRenderableWidget(search);
        setInitialFocus(search);

        btnSettings = addRenderableWidget(Button.builder(settingsLabel(), b -> {
            ProtectionConfig.toggleShowIds();
            b.setMessage(settingsLabel());
        }).bounds(width - 112, 20, 100, 20).build());

        int bw = Math.min(140, (gw - 8) / 3), by = height - 28;
        btnAll = addRenderableWidget(Button.builder(Component.literal("Alle schützen"), b -> confirm(0))
                .bounds(gx, by, bw, 20).build());
        btnNone = addRenderableWidget(Button.builder(Component.literal("Alle freigeben"), b -> confirm(1))
                .bounds(gx + bw + 4, by, bw, 20).build());
        btnReset = addRenderableWidget(Button.builder(Component.literal("Einstellungen zurücksetzen"), b -> confirm(2))
                .bounds(gx + 2 * (bw + 4), by, bw, 20).build());
        refilter();
    }

    private Component settingsLabel() {
        return Component.literal("IDs: " + (ProtectionConfig.showIds() ? "an" : "aus"));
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

    // ---------- Rendering ----------
    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        super.extractRenderState(g, mx, my, delta);
        boolean dialog = selected != null;

        boolean pend = pendingAction >= 0 && System.currentTimeMillis() - pendingTime < 3000;
        btnAll.setMessage(Component.literal(pend && pendingAction == 0 ? "Wirklich? Nochmal klicken" : "Alle schützen"));
        btnNone.setMessage(Component.literal(pend && pendingAction == 1 ? "Wirklich? Nochmal klicken" : "Alle freigeben"));
        btnReset.setMessage(Component.literal(pend && pendingAction == 2 ? "Wirklich? Nochmal klicken" : "Einstellungen zurücksetzen"));

        g.text(font, "Vivis Drop Schutz", 12, 12, 0xFFFFD25A, true);
        String cnt = "Geschützt: " + ProtectionConfig.count();
        g.text(font, cnt, width - 118 - font.width(cnt), 26, 0xFFB8C0CC, true);

        // Seitenleiste
        for (int i = 0; i < CATS.length; i++) {
            int y = 46 + i * 22;
            boolean hov = !dialog && inside(mx, my, 10, y, 96, 20);
            g.fill(10, y, 106, y + 20, i == cat ? 0xFF3A4A66 : hov ? 0xFF2A3040 : 0xFF1C2028);
            if (i == cat) g.fill(10, y, 12, y + 20, 0xFFFFD25A);
            g.text(font, CATS[i], 18, y + 6, i == cat ? 0xFFFFFFFF : 0xFFB8C0CC, false);
        }

        // Raster
        g.fill(gx - 4, gy - 4, gx + gw + 4, gy + gh + 4, 0xFF14171C);
        int rows = (view.size() + cols - 1) / cols;
        int maxScroll = Math.max(0, rows - visRows);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        Entry hover = null;
        outer:
        for (int r = 0; r < visRows; r++) {
            for (int col = 0; col < cols; col++) {
                int idx = (scroll + r) * cols + col;
                if (idx >= view.size()) break outer;
                Entry e = view.get(idx);
                int x = gx + col * 22, y = gy + r * 22;
                boolean d = ProtectionConfig.isDrop(e.item), in = ProtectionConfig.isInteract(e.item);
                boolean hov = !dialog && inside(mx, my, x, y, 20, 20);
                g.fill(x, y, x + 20, y + 20, hov ? 0xFF404A5C : (d || in) ? 0xFF2B3D2E : 0xFF232830);
                g.item(e.stack, x + 2, y + 2);
                LockRenderer.draw(g, x + 2, y + 2, d, in);
                if (hov) hover = e;
            }
        }
        if (maxScroll > 0) {
            int bh = Math.max(12, gh * visRows / rows);
            int by = gy + (gh - bh) * scroll / maxScroll;
            g.fill(gx + gw + 1, by, gx + gw + 3, by + bh, 0xFF6B778C);
        }
        if (view.isEmpty()) g.text(font, "Keine Items gefunden.", gx + 4, gy + 4, 0xFF8890A0, false);

        // Item-Fenster
        if (dialog) {
            int w = 210, h = 100, dx = (width - w) / 2, dy = (height - h) / 2;
            g.fill(dx - 1, dy - 1, dx + w + 1, dy + h + 1, 0xFFFFD25A);
            g.fill(dx, dy, dx + w, dy + h, 0xFF1A1E26);
            g.item(selected.stack, dx + 12, dy + 12);
            g.text(font, selected.name, dx + 34, dy + 10, 0xFFFFFFFF, true);
            g.text(font, selected.id, dx + 34, dy + 22, 0xFF8890A0, false);
            toggle(g, mx, my, dx + 12, dy + 50, w - 24, "Drop-Schutz", ProtectionConfig.isDrop(selected.item));
            toggle(g, mx, my, dx + 12, dy + 72, w - 24, "Interaktionsschutz", ProtectionConfig.isInteract(selected.item));
        } else if (hover != null) {
            drawTip(g, mx, my, hover);
        }
    }

    /** Eigener Tooltip (Name, optional ID) - unabhängig von der Vanilla-Tooltip-API. */
    private void drawTip(GuiGraphicsExtractor g, int mx, int my, Entry e) {
        boolean ids = ProtectionConfig.showIds();
        int w = Math.max(font.width(e.name), ids ? font.width(e.id) : 0) + 8;
        int h = ids ? 28 : 16;
        int x = Math.min(mx + 10, width - w - 2), y = Math.min(my + 10, height - h - 2);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF5A4B8C);
        g.fill(x, y, x + w, y + h, 0xF0100010);
        g.text(font, e.name, x + 4, y + 4, 0xFFFFFFFF, true);
        if (ids) g.text(font, e.id, x + 4, y + 16, 0xFF8890A0, false);
    }

    private void toggle(GuiGraphicsExtractor g, int mx, int my, int x, int y, int w, String label, boolean on) {
        boolean hov = inside(mx, my, x, y, w, 18);
        g.fill(x, y, x + w, y + 18, hov ? 0xFF2E3544 : 0xFF232830);
        g.text(font, label, x + 6, y + 5, 0xFFE0E4EC, false);
        String s = on ? "AN" : "AUS";
        g.fill(x + w - 36, y + 2, x + w - 2, y + 16, on ? 0xFF2E8B4A : 0xFF4A4F5A);
        g.text(font, s, x + w - 19 - font.width(s) / 2, y + 5, 0xFFFFFFFF, false);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ---------- Eingabe ----------
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        double mx = event.x(), my = event.y();
        if (selected != null) {
            int w = 210, h = 100, dx = (width - w) / 2, dy = (height - h) / 2;
            if (!inside(mx, my, dx, dy, w, h)) selected = null;
            else if (event.button() == 0) {
                if (inside(mx, my, dx + 12, dy + 50, w - 24, 18))
                    ProtectionConfig.setDrop(selected.id, !ProtectionConfig.isDrop(selected.item));
                else if (inside(mx, my, dx + 12, dy + 72, w - 24, 18))
                    ProtectionConfig.setInteract(selected.id, !ProtectionConfig.isInteract(selected.item));
            }
            return true;
        }
        if (super.mouseClicked(event, doubled)) return true;
        if (event.button() != 0) return false;

        for (int i = 0; i < CATS.length; i++) {
            if (inside(mx, my, 10, 46 + i * 22, 96, 20)) {
                cat = i;
                refilter();
                return true;
            }
        }
        int col = (int) ((mx - gx) / 22), row = (int) ((my - gy) / 22);
        if (mx >= gx && my >= gy && col < cols && row < visRows
                && inside(mx, my, gx + col * 22, gy + row * 22, 20, 20)) {
            int idx = (scroll + row) * cols + col;
            if (idx < view.size()) {
                selected = view.get(idx);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hAmount, double vAmount) {
        if (selected == null) scroll -= (int) Math.signum(vAmount);
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
