package com.moonbn.module.impl;

import com.moonbn.config.Config;
import com.moonbn.config.ConfigManager;
import com.moonbn.config.ExtraData;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;

/** Автосохранение настроек и автозагрузка конфига для сервера (привязка в окне «Конфиги 3.0»). */
public class ConfigAuto extends Feature {
    private final BooleanSetting autosave = bool("autosave", "Автосохранение настроек", true);
    private final NumberSetting minutes = number("minutes", "Как часто сохранять (минуты)", 3, 1, 30, 1);
    private final BooleanSetting perServer = bool("perserver", "Загружать конфиг, привязанный к серверу", true);

    private int timer;

    public ConfigAuto() {
        super("configauto", "Auto Config",
                "Автосохранение настроек и автозагрузка конфига при входе на сервер. Привязать конфиг к серверу можно в окне "
                        + "«Конфиги 3.0» (вкладка «Системы»).",
                Category.OPT);
        setEnabledSilently(true);
    }

    public static String currentServer() {
        ServerInfo info = MinecraftClient.getInstance().getCurrentServerEntry();
        return info == null ? "" : info.address.toLowerCase();
    }

    public static void onJoin() {
        if (!(FeatureManager.get("configauto") instanceof ConfigAuto self) || !self.isEnabled() || !self.perServer.get()) return;
        String server = currentServer();
        String cfg = ExtraData.SERVER_CONFIGS.get(server);
        if (server.isEmpty() || cfg == null || !ConfigManager.exists(cfg)) return;
        try {
            ConfigManager.load(cfg);
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null) mc.player.sendMessage(net.minecraft.text.Text.literal("moon_bn > Загружен конфиг «" + cfg + "» для сервера"), false);
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (!autosave.get()) return;
        if (++timer >= minutes.getInt() * 1200) {
            timer = 0;
            Config.save();
        }
    }
}
