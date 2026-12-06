package com.moonbn.script;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.moonbn.ChatCommandsBridge;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.impl.HitSound;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import com.moonbn.module.setting.Setting;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Скрипты Moon BN: безопасный язык правил. Файлы *.mbs лежат в config/moon_bn_scripts. Скрипт не может выполнить чужой код,
 * только ограниченный набор действий (сообщение, команда, включить/выключить функцию, изменить настройку, пауза, звук).
 *
 * Заголовок: @name, @description, @category. Правила (по одному в строке, действия через «;»):
 *   on join: say Привет
 *   on chat слово: say gg
 *   every 60s: say /spawn
 *   on key R: toggle killaura
 *   command быстро: enable fpsboost; set fpsboost.profile 4
 * Действия: say ТЕКСТ, msg ТЕКСТ (только тебе), toggle/enable/disable ФУНКЦИЯ, set ФУНКЦИЯ.настройка ЗНАЧЕНИЕ,
 * wait 2s, sound НОМЕР, run .команда. Не больше 4 сообщений на сервер в секунду.
 */
public final class ScriptEngine {
    private enum Trigger { JOIN, CHAT, EVERY, KEY, COMMAND }

    private static final class Rule {
        Trigger trigger;
        String arg = "";
        int key = -1;
        int period;
        int counter;
        boolean keyWas;
        List<String[]> actions = new ArrayList<>();
        int line;
    }

    public static final class Script {
        public String file;
        public String name;
        public String description = "";
        public String category = "Общее";
        public boolean enabled;
        public final List<String> lines = new ArrayList<>();
        public final List<String> errors = new ArrayList<>();
        final List<Rule> rules = new ArrayList<>();
    }

    private static final class Pending {
        long due;
        Script script;
        String[] action;
    }

    public static final List<Script> SCRIPTS = new ArrayList<>();
    private static final List<Pending> QUEUE = new ArrayList<>();
    private static long tickNow;
    private static int sendWindowStart;
    private static int sendsInWindow;
    private static boolean registered;

    private ScriptEngine() {}

    public static Path dir() {
        Path d = FabricLoader.getInstance().getConfigDir().resolve("moon_bn_scripts");
        try {
            Files.createDirectories(d);
        } catch (IOException ignored) {
        }
        return d;
    }

    private static Path stateFile() {
        return dir().resolve("_state.json");
    }

    // ---------- загрузка ----------

    public static void register() {
        if (registered) return;
        registered = true;
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) onChat(message.getString());
        });
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) -> onChat(message.getString()));
        reload();
    }

    /** Перечитывает файлы с диска. При первом запуске создаёт примеры. */
    public static void reload() {
        JsonObject state = new JsonObject();
        try {
            if (Files.exists(stateFile())) state = JsonParser.parseString(Files.readString(stateFile(), StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception ignored) {
        }
        boolean first = !Files.exists(dir().resolve("_examples_done"));
        if (first) {
            try {
                Files.writeString(dir().resolve("_examples_done"), "1");
            } catch (IOException ignored) {
            }
            writeExamples();
            state = new JsonObject();
        }
        SCRIPTS.clear();
        QUEUE.clear();
        try (Stream<Path> files = Files.list(dir())) {
            List<Path> list = new ArrayList<>();
            files.filter(p -> p.getFileName().toString().endsWith(".mbs")).forEach(list::add);
            list.sort((a, b) -> a.getFileName().toString().compareToIgnoreCase(b.getFileName().toString()));
            for (Path p : list) {
                Script s = new Script();
                s.file = p.getFileName().toString();
                s.name = s.file.substring(0, s.file.length() - 4);
                try {
                    s.lines.addAll(Files.readAllLines(p, StandardCharsets.UTF_8));
                } catch (IOException e) {
                    s.errors.add("Не удалось прочитать файл: " + e.getMessage());
                }
                s.enabled = state.has(s.file) && state.get(s.file).getAsBoolean();
                parse(s);
                SCRIPTS.add(s);
            }
        } catch (IOException ignored) {
        }
    }

    private static void saveState() {
        JsonObject o = new JsonObject();
        for (Script s : SCRIPTS) o.addProperty(s.file, s.enabled);
        try {
            Files.writeString(stateFile(), new Gson().toJson(o), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    public static void setEnabled(Script s, boolean value) {
        s.enabled = value;
        saveState();
    }

    // ---------- разбор ----------

    private static void parse(Script s) {
        s.rules.clear();
        for (int i = 0; i < s.lines.size(); i++) {
            String raw = s.lines.get(i).trim();
            if (raw.isEmpty() || raw.startsWith("#")) continue;
            int no = i + 1;
            if (raw.startsWith("@")) {
                int sp = raw.indexOf(' ');
                String key = (sp < 0 ? raw : raw.substring(0, sp)).toLowerCase(Locale.ROOT);
                String val = sp < 0 ? "" : raw.substring(sp + 1).trim();
                switch (key) {
                    case "@name" -> s.name = val;
                    case "@description", "@desc" -> s.description = val;
                    case "@category" -> s.category = val;
                    default -> s.errors.add("Строка " + no + ": неизвестный заголовок " + key);
                }
                continue;
            }
            int colon = raw.indexOf(':');
            if (colon < 0) {
                s.errors.add("Строка " + no + ": нет «:» между условием и действиями");
                continue;
            }
            String head = raw.substring(0, colon).trim();
            String body = raw.substring(colon + 1).trim();
            Rule r = new Rule();
            r.line = no;
            String hl = head.toLowerCase(Locale.ROOT);
            try {
                if (hl.equals("on join")) {
                    r.trigger = Trigger.JOIN;
                } else if (hl.startsWith("on chat")) {
                    r.trigger = Trigger.CHAT;
                    r.arg = head.substring(7).trim().replace("\"", "").toLowerCase(Locale.ROOT);
                    if (r.arg.isEmpty()) throw new IllegalArgumentException("укажи слово: on chat слово");
                } else if (hl.startsWith("every")) {
                    r.trigger = Trigger.EVERY;
                    r.period = (int) (parseSeconds(head.substring(5).trim()) * 20);
                    if (r.period < 20) throw new IllegalArgumentException("интервал не меньше 1s");
                } else if (hl.startsWith("on key")) {
                    r.trigger = Trigger.KEY;
                    String name = head.substring(6).trim().toLowerCase(Locale.ROOT).replace(' ', '_');
                    r.key = InputUtil.fromTranslationKey("key.keyboard." + name).getCode();
                } else if (hl.startsWith("command")) {
                    r.trigger = Trigger.COMMAND;
                    r.arg = head.substring(7).trim().toLowerCase(Locale.ROOT);
                    if (r.arg.isEmpty() || r.arg.contains(" ")) throw new IllegalArgumentException("имя команды одним словом");
                } else {
                    throw new IllegalArgumentException("неизвестное условие «" + head + "»");
                }
            } catch (Exception e) {
                s.errors.add("Строка " + no + ": " + e.getMessage());
                continue;
            }
            boolean ok = true;
            for (String part : body.split(";")) {
                String a = part.trim();
                if (a.isEmpty()) continue;
                int sp = a.indexOf(' ');
                String verb = (sp < 0 ? a : a.substring(0, sp)).toLowerCase(Locale.ROOT);
                String rest = sp < 0 ? "" : a.substring(sp + 1).trim();
                String error = checkAction(verb, rest);
                if (error != null) {
                    s.errors.add("Строка " + no + ": " + error);
                    ok = false;
                    break;
                }
                r.actions.add(new String[]{verb, rest});
            }
            if (ok && !r.actions.isEmpty()) s.rules.add(r);
        }
    }

    private static double parseSeconds(String text) {
        String t = text.toLowerCase(Locale.ROOT).replace("s", "").replace("с", "").trim();
        return Double.parseDouble(t);
    }

    private static String checkAction(String verb, String rest) {
        switch (verb) {
            case "say", "msg", "run" -> {
                return rest.isEmpty() ? "после «" + verb + "» нужен текст" : null;
            }
            case "toggle", "enable", "disable" -> {
                return findFeature(rest) == null ? "нет функции «" + rest + "»" : null;
            }
            case "set" -> {
                String[] p = rest.split("\\s+", 2);
                if (p.length < 2 || !p[0].contains(".")) return "формат: set функция.настройка значение";
                String[] fs = p[0].split("\\.", 2);
                Feature f = findFeature(fs[0]);
                if (f == null) return "нет функции «" + fs[0] + "»";
                for (Setting s : f.getSettings()) if (s.getId().equalsIgnoreCase(fs[1])) return null;
                return "у функции «" + fs[0] + "» нет настройки «" + fs[1] + "»";
            }
            case "wait" -> {
                try {
                    parseSeconds(rest);
                    return null;
                } catch (Exception e) {
                    return "wait 2s: нужно число секунд";
                }
            }
            case "sound" -> {
                try {
                    Integer.parseInt(rest);
                    return null;
                } catch (Exception e) {
                    return "sound НОМЕР (список: .звук список)";
                }
            }
            default -> {
                return "неизвестное действие «" + verb + "»";
            }
        }
    }

    private static Feature findFeature(String text) {
        String t = text.trim().toLowerCase(Locale.ROOT);
        for (Feature f : FeatureManager.all()) {
            if (f.getId().equals(t) || f.getName().toLowerCase(Locale.ROOT).equals(t)) return f;
        }
        return null;
    }

    // ---------- выполнение ----------

    private static void run(Script s, List<String[]> actions, int from, long startAt) {
        long at = startAt;
        for (int i = from; i < actions.size(); i++) {
            String[] a = actions.get(i);
            if (a[0].equals("wait")) {
                at += (long) (parseSeconds(a[1]) * 20);
                continue;
            }
            if (at <= tickNow) {
                perform(s, a);
            } else {
                Pending p = new Pending();
                p.due = at;
                p.script = s;
                p.action = a;
                QUEUE.add(p);
            }
        }
    }

    private static void perform(Script s, String[] a) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        try {
            switch (a[0]) {
                case "say" -> send(s, mc, a[1].replace("{ник}", mc.player.getName().getString()));
                case "msg" -> mc.player.sendMessage(Text.literal("[" + s.name + "] " + a[1]), false);
                case "run" -> {
                    if (!ChatCommandsBridge.run(a[1])) s.errors.add("run: «" + a[1] + "» не команда Moon BN");
                }
                case "toggle" -> {
                    Feature f = findFeature(a[1]);
                    if (f != null) f.toggle();
                }
                case "enable" -> {
                    Feature f = findFeature(a[1]);
                    if (f != null && !f.isEnabled()) f.setEnabled(true);
                }
                case "disable" -> {
                    Feature f = findFeature(a[1]);
                    if (f != null && f.isEnabled()) f.setEnabled(false);
                }
                case "set" -> {
                    String[] p = a[1].split("\\s+", 2);
                    String[] fs = p[0].split("\\.", 2);
                    Feature f = findFeature(fs[0]);
                    if (f == null) return;
                    for (Setting st : f.getSettings()) {
                        if (!st.getId().equalsIgnoreCase(fs[1])) continue;
                        if (st instanceof BooleanSetting b) {
                            String v = p[1].toLowerCase(Locale.ROOT);
                            b.set(v.equals("1") || v.equals("true") || v.equals("on") || v.equals("да"));
                        } else if (st instanceof NumberSetting n) {
                            n.set(Double.parseDouble(p[1].replace(',', '.')));
                        }
                    }
                }
                case "sound" -> HitSound.preview(Integer.parseInt(a[1]), 1.0f, 0.8f);
                default -> {
                }
            }
        } catch (Exception e) {
            if (s.errors.size() < 20) s.errors.add("Выполнение: " + e.getMessage());
        }
    }

    private static void send(Script s, MinecraftClient mc, String text) {
        if (mc.getNetworkHandler() == null) return;
        int now = (int) (tickNow / 20);
        if (now != sendWindowStart) {
            sendWindowStart = now;
            sendsInWindow = 0;
        }
        if (++sendsInWindow > 4) {
            if (s.errors.size() < 20) s.errors.add("Слишком много сообщений в секунду, лишние пропущены");
            return;
        }
        if (text.startsWith("/")) mc.getNetworkHandler().sendChatCommand(text.substring(1));
        else mc.getNetworkHandler().sendChatMessage(text);
    }

    public static void onJoin() {
        for (Script s : SCRIPTS) {
            if (!s.enabled) continue;
            for (Rule r : s.rules) if (r.trigger == Trigger.JOIN) run(s, r.actions, 0, tickNow);
        }
    }

    private static void onChat(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        for (Script s : SCRIPTS) {
            if (!s.enabled) continue;
            for (Rule r : s.rules) {
                if (r.trigger == Trigger.CHAT && lower.contains(r.arg)) run(s, r.actions, 0, tickNow);
            }
        }
    }

    /** Пользовательская команда из скрипта: .имя. Возвращает true, если такая нашлась. */
    public static boolean command(String name) {
        boolean found = false;
        if (depth > 3) return false;
        depth++;
        try {
        for (Script s : SCRIPTS) {
            if (!s.enabled) continue;
            for (Rule r : s.rules) {
                if (r.trigger == Trigger.COMMAND && r.arg.equals(name.toLowerCase(Locale.ROOT))) {
                    run(s, r.actions, 0, tickNow);
                    found = true;
                }
            }
        }
        } finally {
            depth--;
        }
        return found;
    }

    private static int depth;

    public static void tick(MinecraftClient mc) {
        tickNow++;
        if (mc.player == null || mc.world == null) return;

        for (int i = 0; i < QUEUE.size(); i++) {
            Pending p = QUEUE.get(i);
            if (p.due <= tickNow) {
                QUEUE.remove(i--);
                if (p.script.enabled) perform(p.script, p.action);
            }
        }
        boolean typing = mc.currentScreen != null;
        for (Script s : SCRIPTS) {
            if (!s.enabled) continue;
            for (Rule r : s.rules) {
                if (r.trigger == Trigger.EVERY) {
                    if (++r.counter >= r.period) {
                        r.counter = 0;
                        run(s, r.actions, 0, tickNow);
                    }
                } else if (r.trigger == Trigger.KEY && r.key >= 0) {
                    boolean down = !typing && org.lwjgl.glfw.GLFW.glfwGetKey(mc.getWindow().getHandle(), r.key) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
                    if (down && !r.keyWas) run(s, r.actions, 0, tickNow);
                    r.keyWas = down;
                }
            }
        }
    }

    // ---------- файлы ----------

    public static String create(String name, String category, String firstLine) {
        String clean = name.replaceAll("[^\\p{L}\\p{N}_-]", "");
        if (clean.isEmpty()) return "Имя: буквы, цифры, _ и -";
        Path p = dir().resolve(clean + ".mbs");
        if (Files.exists(p)) return "Такой скрипт уже есть";
        StringBuilder sb = new StringBuilder();
        sb.append("@name ").append(clean).append('\n');
        sb.append("@description Мой скрипт\n");
        sb.append("@category ").append(category).append('\n');
        if (firstLine != null && !firstLine.isBlank()) sb.append(firstLine).append('\n');
        try {
            Files.writeString(p, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "Не удалось создать файл: " + e.getMessage();
        }
        reload();
        return null;
    }

    public static String appendLine(Script s, String line) {
        s.lines.add(line);
        return write(s);
    }

    public static String removeLastLine(Script s) {
        if (s.lines.isEmpty()) return "Скрипт пуст";
        s.lines.remove(s.lines.size() - 1);
        return write(s);
    }

    private static String write(Script s) {
        try {
            Files.write(dir().resolve(s.file), s.lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "Не удалось записать: " + e.getMessage();
        }
        boolean was = s.enabled;
        s.errors.clear();
        parse(s);
        s.enabled = was;
        return null;
    }

    public static String delete(Script s) {
        try {
            Files.deleteIfExists(dir().resolve(s.file));
        } catch (IOException e) {
            return "Не удалось удалить: " + e.getMessage();
        }
        reload();
        return null;
    }

    /** Установить готовый скрипт из каталога (Moon Store). */
    public static String install(String fileName, String content) {
        Path p = dir().resolve(fileName);
        if (Files.exists(p)) return "Уже установлен";
        try {
            Files.writeString(p, content, StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "Не удалось записать: " + e.getMessage();
        }
        reload();
        return null;
    }

    private static void writeExamples() {
        install("оптимизация-телефон.mbs", "@name Оптимизация для телефона\n@description При входе включает оптимизацию FPS с самым лёгким профилем\n@category Оптимизация\n"
                + "on join: enable fpsboost; set fpsboost.profile 4\n");
        install("быстрый-переключатель.mbs", "@name Быстрый переключатель\n@description Клавиша R включает и выключает КиллАуру и пишет об этом тебе\n@category Бой\n"
                + "on key r: toggle killaura; msg КиллАура переключена\n");
        install("приветствие.mbs", "@name Приветствие\n@description Через 3 секунды после входа пишет сообщение в чат\n@category Утилиты\n"
                + "on join: wait 3s; say Всем привет!\n");
    }
}
