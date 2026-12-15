package gg.pulsar;
import gg.pulsar.mixin.HoverAccess;

import com.google.gson.*;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.network.chat.Component;
import com.mojang.serialization.JsonOps;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import java.nio.file.*;
import java.util.*;
import java.io.*;
import org.slf4j.LoggerFactory;

public class Database implements ClientModInitializer {
    static final Map<String,Entry> entries = new TreeMap<>();
    static class Entry {
        String info = "";
        ItemStack icon = ItemStack.EMPTY;
        List<ItemStack> grid = List.of();
        boolean live, custom;
        int limit;
        String guide = "", video = "";
        ItemStack symbol = ItemStack.EMPTY;
        List<ItemStack> archive = List.of();

        ItemStack display() { return icon.isEmpty() ? symbol : icon; }
    }
    private static final Path cache = FabricLoader.getInstance().getConfigDir().resolve("hoplite-database.json");
    private static final JsonObject saved = new JsonObject();
    private boolean loaded;
    private int tick;

    private List<String> lines(String file) {
        try (var reader = new BufferedReader(new InputStreamReader(Database.class.getResourceAsStream("/"+file), java.nio.charset.StandardCharsets.UTF_8))) {
            return reader.lines().toList();
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    private ItemStack stack(String id) {
        return id.equals("-") ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(id)));
    }

    private List<ItemStack> recipe(String ids) {
        return Arrays.stream(ids.split(" ")).map(this::stack).toList();
    }

    public void onInitializeClient() {
        var key = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.hoplite_database.open",72,KeyMapping.Category.MISC));
        for (String row : lines("guides.txt")) {
            var fields = row.split("[|]");
            Entry e = new Entry();
            e.symbol = stack(fields[1]);
            e.guide = fields[2];
            entries.put(fields[0], e);
        }
        for (String row : lines("recipes.txt")) {
            var fields = row.split("[|]");
            var e = entries.get(fields[0]);
            e.info = fields[1];
            e.limit = 1;
            e.archive = recipe(fields[2]);
        }
        for (String row : lines("crafts.txt")) {
            var fields = row.split("[|]");
            Entry e = new Entry();
            e.custom = true;
            e.symbol = stack(fields[1]);
            e.limit = Integer.parseInt(fields[2]);
            e.guide = fields[3];
            if (!fields[4].equals("-")) e.archive = recipe(fields[4]);
            entries.put(fields[0], e);
        }
        for (String row : lines("videos.txt")) {
            var fields = row.split("[|]");
            entries.get(fields[0]).video = fields[1];
        }
        ScreenEvents.AFTER_INIT.register((client,screen,width,height) -> {
            if (!(screen instanceof AbstractContainerScreen<?> container) || !(container.getMenu() instanceof ChestMenu menu)) return;
            ScreenKeyboardEvents.allowKeyPress(screen).register((view,event) -> {
                if (event.key()!=72 || !event.hasShiftDown() || !onHoplite(client)) return true;
                var slot = ((HoverAccess)container).hopliteDatabaseHovered();
                if (slot==null || !slot.hasItem() || slot.index>=menu.getRowCount()*9) return true;
                var output = slot.getItem().copy();
                String name = output.getHoverName().getString().trim();
                if (name.isBlank()) return true;
                scan(client,menu,output);
                client.gui.setOverlayMessage(Component.literal(entries.containsKey(name) ? "Captured "+name : "Capture failed"),false);
                return false;
            });
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level == null) return;
            if (!loaded) {
                loaded = true;
                load(client);
            }
            while (key.consumeClick()) if (client.screen == null) client.setScreen(new Browser());
            if (++tick % 10 != 0 || !onHoplite(client)) return;
            if (client.screen instanceof AbstractContainerScreen<?> screen && screen.getMenu() instanceof ChestMenu menu) {
                String title = screen.getTitle().getString().toLowerCase(Locale.ROOT);
                if (title.contains("recipe") || title.contains("craft") || title.contains("legendar") ||
                    entries.keySet().stream().anyMatch(n -> title.contains(n.toLowerCase(Locale.ROOT)))) {
                    scan(client,menu,null);
                }
            }
        });
    }

    private void load(Minecraft client) {
        if (!Files.exists(cache)) return;
        try {
            var ops = client.level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
            var data = JsonParser.parseString(Files.readString(cache)).getAsJsonObject();
            for (var pair : data.entrySet()) {
                var items = ItemStack.OPTIONAL_CODEC.listOf().parse(ops,pair.getValue()).result();
                if (items.isEmpty() || items.get().isEmpty()) continue;
                apply(pair.getKey(),items.get());
                saved.add(pair.getKey(),pair.getValue());
            }
        } catch (Exception e) { LoggerFactory.getLogger("Hoplite Database").warn("Cannot read cache",e); }
    }

    private void apply(String name,List<ItemStack> items) {
        Entry entry = entries.computeIfAbsent(name,k -> {
            Entry extra = new Entry();
            extra.custom = true;
            return extra;
        });
        entry.icon = items.getFirst();
        if (items.size()>1) {
            entry.grid = items.subList(1,items.size());
            entry.live = true;
        }
    }

    static String clean(String s) {
        return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]","");
    }

    private boolean onHoplite(Minecraft client) {
        if (client.getCurrentServer()==null) return false;
        String host = client.getCurrentServer().ip.toLowerCase(Locale.ROOT).split(":")[0];
        return host.equals("hoplite.gg") || host.endsWith(".hoplite.gg");
    }

    private void scan(Minecraft client,ChestMenu menu,ItemStack manual) {
        var slots = menu.slots.stream().limit(menu.getRowCount()*9).map(s -> s.getItem().copy()).toList();
        Map<String,ItemStack> matches = new HashMap<>();
        if (manual!=null) {
            String label = manual.getHoverName().getString().trim();
            String name = entries.keySet().stream().filter(n -> clean(n).equals(clean(label))).findFirst().orElse(label);
            matches.put(name, manual);
        }
        else for (var stack : slots) {
            if (stack.isEmpty()) continue;
            String label = clean(stack.getHoverName().getString());
            for (String name : entries.keySet()) if (label.equals(clean(name))) matches.put(name,stack);
        }
        boolean changed = false;
        var ops = client.level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        for (var pair : matches.entrySet()) {
            String name = pair.getKey();
            var items = new ArrayList<ItemStack>();
            items.add(pair.getValue());
            if (manual!=null || matches.size()==1 && slots.stream().filter(s -> !s.isEmpty()).count()>1) items.addAll(slots);
            else if (entries.get(name).live) continue;
            var encoded = ItemStack.OPTIONAL_CODEC.listOf().encodeStart(ops,items).result();
            if (encoded.isEmpty() || encoded.get().equals(saved.get(name))) continue;
            apply(name,items);
            saved.add(name,encoded.get());
            changed = true;
        }
        if (changed) try {
            var tmp = cache.resolveSibling("hoplite-database.tmp");
            Files.writeString(tmp,saved.toString());
            Files.move(tmp,cache,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) { LoggerFactory.getLogger("Hoplite Database").warn("Cannot save cache",e); }
    }
}
