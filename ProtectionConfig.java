package de.vivi.dropschutz;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/** Speichert Schutz-Einstellungen anhand der Item-ID (config/vivis_dropschutz.json). */
public final class ProtectionConfig {
    public static class Entry {
        public boolean drop;
        public boolean interact;
    }

    private static class Data {
        boolean showIds = true;
        Map<String, Entry> items = new TreeMap<>();
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("vivis_dropschutz.json");
    private static Data data = new Data();
    private static Map<Item, Entry> cache; // Item -> Einstellung, lazy aufgebaut

    private ProtectionConfig() {}

    public static void load() {
        if (!Files.exists(FILE)) return;
        try (Reader r = Files.newBufferedReader(FILE)) {
            Data d = GSON.fromJson(r, Data.class);
            if (d != null && d.items != null) data = d;
        } catch (Exception e) {
            System.err.println("[Vivis Drop Schutz] Konfiguration konnte nicht gelesen werden: " + e);
        }
        cache = null;
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer w = Files.newBufferedWriter(FILE)) {
                GSON.toJson(data, w);
            }
        } catch (IOException e) {
            System.err.println("[Vivis Drop Schutz] Konfiguration konnte nicht gespeichert werden: " + e);
        }
    }

    private static Map<Item, Entry> cache() {
        if (cache == null) {
            cache = new HashMap<>();
            for (Map.Entry<String, Entry> e : data.items.entrySet()) {
                Identifier id = Identifier.tryParse(e.getKey());
                // Nicht (mehr) vorhandene IDs bleiben in der Datei, schützen aber keine anderen Items.
                if (id != null && BuiltInRegistries.ITEM.containsKey(id)) {
                    cache.put(BuiltInRegistries.ITEM.getValue(id), e.getValue());
                }
            }
        }
        return cache;
    }

    public static boolean isDropProtected(ItemStack s) {
        if (s.isEmpty()) return false;
        Entry e = cache().get(s.getItem());
        return e != null && e.drop;
    }

    public static boolean isInteractProtected(ItemStack s) {
        if (s.isEmpty()) return false;
        Entry e = cache().get(s.getItem());
        return e != null && e.interact;
    }

    public static boolean isDrop(Item i) { Entry e = cache().get(i); return e != null && e.drop; }
    public static boolean isInteract(Item i) { Entry e = cache().get(i); return e != null && e.interact; }

    public static void setDrop(String id, boolean on) {
        data.items.computeIfAbsent(id, k -> new Entry()).drop = on;
        changed(id);
    }

    public static void setInteract(String id, boolean on) {
        data.items.computeIfAbsent(id, k -> new Entry()).interact = on;
        changed(id);
    }

    private static void changed(String id) {
        Entry e = data.items.get(id);
        if (e != null && !e.drop && !e.interact) data.items.remove(id);
        cache = null;
        save();
    }

    public static void setAll(Collection<String> ids, boolean on) {
        for (String id : ids) {
            Entry e = data.items.computeIfAbsent(id, k -> new Entry());
            e.drop = on;
            e.interact = on;
            if (!on) data.items.remove(id);
        }
        cache = null;
        save();
    }

    public static void resetAll() {
        data.items.clear();
        cache = null;
        save();
    }

    public static int count() { return cache().size(); }
    public static boolean showIds() { return data.showIds; }
    public static void toggleShowIds() { data.showIds = !data.showIds; save(); }
}
