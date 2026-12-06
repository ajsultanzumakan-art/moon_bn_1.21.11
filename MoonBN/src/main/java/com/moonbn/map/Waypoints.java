package com.moonbn.map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Метки на карте. Хранятся отдельно для каждого сервера и измерения: config/moon_bn_waypoints.json. */
public final class Waypoints {
    public static final class Waypoint {
        public final String server;
        public final String dimension;
        public final String name;
        public final int x, y, z;

        public Waypoint(String server, String dimension, String name, int x, int y, int z) {
            this.server = server;
            this.dimension = dimension;
            this.name = name;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final List<Waypoint> ALL = new ArrayList<>();

    private Waypoints() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("moon_bn_waypoints.json");
    }

    public static String currentServer() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.getCurrentServerEntry() != null ? mc.getCurrentServerEntry().address : "singleplayer";
    }

    public static String currentDimension() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.world != null ? mc.world.getRegistryKey().getValue().toString() : "";
    }

    /** Метки текущего сервера и измерения. */
    public static List<Waypoint> here() {
        String server = currentServer();
        String dimension = currentDimension();
        List<Waypoint> result = new ArrayList<>();
        for (Waypoint w : ALL) {
            if (w.server.equals(server) && w.dimension.equals(dimension)) result.add(w);
        }
        return result;
    }

    public static Waypoint add(String name, int x, int y, int z) {
        if (name == null || name.isBlank()) name = "Метка " + (here().size() + 1);
        Waypoint w = new Waypoint(currentServer(), currentDimension(), name, x, y, z);
        ALL.add(w);
        save();
        return w;
    }

    public static boolean removeByName(String name) {
        for (Waypoint w : here()) {
            if (w.name.equalsIgnoreCase(name)) {
                ALL.remove(w);
                save();
                return true;
            }
        }
        return false;
    }

    /** Удаляет метку рядом с точкой (по горизонтали). Возвращает true, если что-то удалено. */
    public static boolean removeNear(int x, int z, int radius) {
        for (Waypoint w : here()) {
            int dx = w.x - x;
            int dz = w.z - z;
            if (dx * dx + dz * dz <= radius * radius) {
                ALL.remove(w);
                save();
                return true;
            }
        }
        return false;
    }

    public static void clearHere() {
        ALL.removeAll(here());
        save();
    }

    public static void load() {
        ALL.clear();
        Path path = file();
        if (!Files.exists(path)) return;
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            JsonArray array = JsonParser.parseReader(reader).getAsJsonArray();
            for (JsonElement element : array) {
                JsonObject o = element.getAsJsonObject();
                ALL.add(new Waypoint(o.get("server").getAsString(), o.get("dimension").getAsString(),
                        o.get("name").getAsString(), o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("z").getAsInt()));
            }
        } catch (Exception e) {
            System.err.println("[moon_bn] Не удалось прочитать метки: " + e);
        }
    }

    public static void save() {
        JsonArray array = new JsonArray();
        for (Waypoint w : ALL) {
            JsonObject o = new JsonObject();
            o.addProperty("server", w.server);
            o.addProperty("dimension", w.dimension);
            o.addProperty("name", w.name);
            o.addProperty("x", w.x);
            o.addProperty("y", w.y);
            o.addProperty("z", w.z);
            array.add(o);
        }
        try {
            Files.writeString(file(), GSON.toJson(array), StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("[moon_bn] Не удалось сохранить метки: " + e);
        }
    }
}
