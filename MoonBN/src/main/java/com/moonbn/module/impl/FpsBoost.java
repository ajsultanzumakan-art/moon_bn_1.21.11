package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.SimpleOption;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Оптимизация: меняет настоящие настройки графики игры (дальность, частицы, облака, тени, сущности) по профилю.
 * Прежние значения запоминаются в файле config/moon_bn_fps_backup.properties и возвращаются при выключении,
 * даже если игру закрыли с включённой оптимизацией. Мод не обещает конкретных FPS: выигрыш зависит от устройства.
 */
public class FpsBoost extends Feature {
    /** Значения профиля: дальность, симуляция, частицы (0 все, 1 меньше, 2 минимум), графика (0 быстро, 1 красиво),
     *  облака (0 выкл, 1 быстро, 2 красиво), тени, покачивание, сглаженное освещение, дальность сущностей, смешивание биомов, мипмапы. */
    private record Profile(int view, int sim, int particles, int graphics, int clouds, boolean shadows,
                           boolean bob, boolean ao, double entities, int blend, int mip) {}

    private static final Profile ULTRA = new Profile(3, 3, 2, 0, 0, false, false, false, 0.4, 0, 0);
    private static final Profile EXTREME = new Profile(4, 4, 2, 0, 0, false, false, false, 0.45, 0, 0);
    private static final Profile MAX = new Profile(6, 5, 2, 0, 0, false, false, false, 0.5, 0, 0);
    private static final Profile BALANCE = new Profile(10, 8, 1, 0, 1, false, true, true, 0.75, 1, 2);
    private static final Profile PHONE = new Profile(4, 4, 2, 0, 0, false, false, false, 0.5, 0, 0);
    private static final Profile QUALITY = new Profile(16, 12, 0, 1, 2, true, true, true, 1.0, 3, 4);

    private final NumberSetting profile = number("profile", "Профиль: 1 Ultra, 2 Extreme, 3 Mobile, 4 Balanced, 5 Quality, 6 Custom", 4, 1, 6, 1);
    private final NumberSetting customView = number("customview", "Custom: дальность (чанки)", 8, 3, 16, 1);
    private final NumberSetting customParticles = number("customparticles", "Custom: частицы (0 все, 1 меньше, 2 минимум)", 1, 0, 2, 1);
    private final BooleanSetting customShadows = bool("customshadows", "Custom: тени", false);
    private final BooleanSetting customClouds = bool("customclouds", "Custom: облака", false);
    private final BooleanSetting distance = bool("distance", "Менять дальность прорисовки и симуляции", true);
    private final BooleanSetting effects = bool("effects", "Менять частицы и облака", true);
    private final BooleanSetting graphics = bool("graphics", "Менять качество графики, освещение и тени", true);
    private final BooleanSetting entities = bool("entities", "Менять дальность отрисовки сущностей", true);
    private final BooleanSetting animations = bool("animations", "Менять покачивание камеры и смешивание биомов", true);

    private final BooleanSetting adaptive = bool("adaptive", "Подстраивать дальность прорисовки под FPS", false);
    private final NumberSetting targetFps = number("targetfps", "Желаемый FPS для подстройки", 60, 30, 144, 5);
    private final NumberSetting minView = number("minview", "Не опускать дальность ниже (чанков)", 5, 2, 16, 1);
    private final BooleanSetting lite = bool("lite", "Облегчать визуалы Moon BN (меньше дальность ESP, стрелок и линий)", true);

    private static boolean applied;
    private static int adaptiveView = -1;
    private static double adaptiveEntity = -1;
    private static double avgFps = 60.0;
    private static boolean lowFps;
    private int sampleTick;
    private int sampleCount;
    private double sampleSum;
    private static int appliedProfile;
    private static boolean appliedFlagsDirty;
    private int lastFlags = -1;

    public FpsBoost() {
        super("fpsboost", "FPS Boost",
                "Меняет настройки графики игры по профилю: «Максимальный FPS» режет дальность, частицы, облака и тени, "
                        + "«Баланс» берёт середину, «Качество» поднимает всё. При выключении возвращает твои прежние "
                        + "настройки. Реальный прирост FPS зависит от устройства, мод ничего не обещает.",
                Category.OPT);
    }

    private static Path backupFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("moon_bn_fps_backup.properties");
    }

    private Profile current() {
        return switch (profile.getInt()) {
            case 1 -> ULTRA;
            case 2 -> EXTREME;
            case 3 -> PHONE;
            case 5 -> QUALITY;
            case 6 -> new Profile(customView.getInt(), Math.max(3, customView.getInt() - 1), customParticles.getInt(),
                    0, customClouds.get() ? 1 : 0, customShadows.get(), false, false, 0.75, 1, 2);
            default -> BALANCE;
        };
    }

    private int flags() {
        return (distance.get() ? 1 : 0) | (effects.get() ? 2 : 0) | (graphics.get() ? 4 : 0)
                | (entities.get() ? 8 : 0) | (animations.get() ? 16 : 0);
    }

    // ---------- резервная копия ----------

    private static Properties readBackup() {
        Path path = backupFile();
        if (!Files.exists(path)) return null;
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            Properties p = new Properties();
            p.load(reader);
            return p;
        } catch (IOException e) {
            return null;
        }
    }

    private static void writeBackup(GameOptions o) {
        Properties p = new Properties();
        p.setProperty("view", String.valueOf(o.getViewDistance().getValue()));
        p.setProperty("sim", String.valueOf(o.getSimulationDistance().getValue()));
        p.setProperty("particles", o.getParticles().getValue().name());
        p.setProperty("graphics", "0");
        p.setProperty("clouds", o.getCloudRenderMode().getValue().name());
        p.setProperty("shadows", String.valueOf(o.getEntityShadows().getValue()));
        p.setProperty("bob", String.valueOf(o.getBobView().getValue()));
        p.setProperty("ao", String.valueOf(o.getAo().getValue()));
        p.setProperty("entities", String.valueOf(o.getEntityDistanceScaling().getValue()));
        p.setProperty("blend", String.valueOf(o.getBiomeBlendRadius().getValue()));
        p.setProperty("mip", String.valueOf(o.getMipmapLevels().getValue()));
        try (Writer writer = Files.newBufferedWriter(backupFile(), StandardCharsets.UTF_8)) {
            p.store(writer, "moon_bn: настройки до включения оптимизации");
        } catch (IOException e) {
            System.err.println("[moon_bn] Не удалось сохранить резервную копию настроек графики: " + e);
        }
    }

    // ---------- применение ----------

    private void apply(MinecraftClient mc) {
        GameOptions o = mc.options;
        if (readBackup() == null) writeBackup(o); // прежние настройки запоминаем один раз

        Profile p = current();
        adaptiveView = p.view();
        if (distance.get()) {
            o.getViewDistance().setValue(p.view());
            o.getSimulationDistance().setValue(p.sim());
        }
        if (effects.get()) {
            setByIndex(o.getParticles(), p.particles());   // 0 все, 1 меньше, 2 минимум
            setByIndex(o.getCloudRenderMode(), p.clouds()); // 0 выкл, 1 быстро, 2 красиво
        }
        if (graphics.get()) {
            // режим графики (fast/fancy) в 1.21.11 убран из GameOptions
            o.getEntityShadows().setValue(p.shadows());
            o.getAo().setValue(p.ao());
            o.getMipmapLevels().setValue(p.mip());
        }
        if (entities.get()) o.getEntityDistanceScaling().setValue(p.entities());
        if (animations.get()) {
            o.getBobView().setValue(p.bob());
            o.getBiomeBlendRadius().setValue(p.blend());
        }
        applied = true;
        appliedProfile = profile.getInt();
        lastFlags = flags();
    }

    /** Выбирает значение перечисления по порядковому номеру, не называя сам тип (его пакет менялся между версиями). */
    private static <E extends Enum<E>> void setByIndex(SimpleOption<E> option, int index) {
        E[] all = option.getValue().getDeclaringClass().getEnumConstants();
        option.setValue(all[Math.max(0, Math.min(all.length - 1, index))]);
    }

    private static <E extends Enum<E>> void setByName(SimpleOption<E> option, String name) {
        if (name == null) return;
        for (E e : option.getValue().getDeclaringClass().getEnumConstants()) {
            if (e.name().equals(name)) {
                option.setValue(e);
                return;
            }
        }
    }

    private static void restore(MinecraftClient mc) {
        Properties p = readBackup();
        applied = false;
        if (p == null || mc == null || mc.options == null) return;
        GameOptions o = mc.options;
        try {
            o.getViewDistance().setValue(Integer.parseInt(p.getProperty("view")));
            o.getSimulationDistance().setValue(Integer.parseInt(p.getProperty("sim")));
            setByName(o.getParticles(), p.getProperty("particles"));
            setByName(o.getCloudRenderMode(), p.getProperty("clouds"));
            o.getEntityShadows().setValue(Boolean.parseBoolean(p.getProperty("shadows")));
            o.getBobView().setValue(Boolean.parseBoolean(p.getProperty("bob")));
            o.getAo().setValue(Boolean.parseBoolean(p.getProperty("ao")));
            o.getEntityDistanceScaling().setValue(Double.parseDouble(p.getProperty("entities")));
            o.getBiomeBlendRadius().setValue(Integer.parseInt(p.getProperty("blend")));
            o.getMipmapLevels().setValue(Integer.parseInt(p.getProperty("mip")));
            Files.deleteIfExists(backupFile());
        } catch (Exception e) {
            System.err.println("[moon_bn] Не удалось вернуть настройки графики: " + e);
        }
    }

    @Override
    protected void onEnable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options != null) apply(mc);
    }

    @Override
    protected void onDisable() {
        restore(MinecraftClient.getInstance());
    }

    /** Если оптимизация включена в конфиге, применяем её после запуска; смену профиля подхватываем на лету. */
    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.options == null) return;
        if (!applied || appliedProfile != profile.getInt() || lastFlags != flags()) apply(mc);

        // замер FPS: раз в 10 тиков берём значение, каждые 100 тиков (около 5 секунд) принимаем решение
        if (++sampleTick % 10 == 0) {
            sampleSum += mc.getCurrentFps();
            sampleCount++;
        }
        if (sampleTick % 100 == 0 && sampleCount > 0) {
            avgFps = sampleSum / sampleCount;
            sampleSum = 0;
            sampleCount = 0;
            lowFps = avgFps < targetFps.get() * 0.7;
            if (mc.world != null && mc.currentScreen == null) adjustDistance(mc);
        }
    }

    /** Если FPS ниже желаемого, дальность прорисовки уменьшается на чанк, если запас большой, возвращается обратно. */
    private void adjustDistance(MinecraftClient mc) {
        if (!adaptive.get() || !distance.get()) return;
        int top = current().view();
        int floor = Math.min(minView.getInt(), top);
        if (adaptiveView < 0) adaptiveView = top;
        int now = adaptiveView;
        if (avgFps < targetFps.get() * 0.9 && now > floor) now--;
        else if (avgFps > targetFps.get() * 1.4 && now < top) now++;
        if (now != adaptiveView) {
            adaptiveView = now;
            mc.options.getViewDistance().setValue(now);
        }

        // при просадках дополнительно снижаем дальность отрисовки сущностей
        if (entities.get()) {
            double base = current().entities();
            double min = Math.max(0.2, base * 0.5);
            if (adaptiveEntity < 0) adaptiveEntity = base;
            double e = adaptiveEntity;
            if (lowFps && e > min) e -= 0.05;
            else if (!lowFps && e < base) e += 0.05;
            if (Math.abs(e - adaptiveEntity) > 0.001) {
                adaptiveEntity = e;
                mc.options.getEntityDistanceScaling().setValue(e);
            }
        }
    }

    /** Множитель дальности для ESP, стрелок и линий Moon BN: при включённой оптимизации они считаются реже и ближе. */
    public static double rangeScale() {
        FpsBoost self = Combat.feature("fpsboost", FpsBoost.class);
        if (self == null || !self.isEnabled() || !self.lite.get()) return 1.0;
        double base = switch (self.profile.getInt()) {
            case 1, 2 -> 0.5;
            case 3 -> 0.45;
            case 4 -> 0.8;
            case 5 -> 1.0;
            default -> 0.7;
        };
        return lowFps ? base * 0.7 : base;
    }

    /** Текущий средний FPS (для HUD и мониторинга). */
    public static double fps() {
        return avgFps;
    }

    /** Время кадра в миллисекундах (для HUD и мониторинга). */
    public static double frameTime() {
        return avgFps > 0 ? 1000.0 / avgFps : 0.0;
    }

    /** Включена ли адаптивная подстройка и идёт ли просадка (для других модулей). */
    public static boolean dropping() {
        return lowFps;
    }
}
