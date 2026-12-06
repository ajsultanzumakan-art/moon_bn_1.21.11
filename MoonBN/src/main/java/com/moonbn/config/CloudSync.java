package com.moonbn.config;

import com.moonbn.hw.HwData;
import com.moonbn.script.ScriptEngine;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.stream.Stream;

/**
 * Moon Cloud: синхронизация через папку. Конфиги, профили, скрипты и списки копируются в выбранную папку
 * (например, папку Syncthing, Dropbox или Google Drive) и обратно. Отдельного сервера у Moon BN нет, пароли и аккаунты не копируются.
 */
public final class CloudSync {
    private static final String[] FILES = {"moon_bn.json", "moon_bn_hw.json", "moon_bn_extra.json"};
    private static final String[] DIRS = {"moon_bn_configs", "moon_bn_scripts"};

    private CloudSync() {}

    private static Path config() {
        return FabricLoader.getInstance().getConfigDir();
    }

    private static Path remote(String folder) throws IOException {
        if (folder == null || folder.isBlank()) throw new IOException("Папка не задана");
        Path root = Path.of(folder.trim()).resolve("moon_bn_cloud");
        Files.createDirectories(root);
        return root;
    }

    private static int copyTree(Path from, Path to) throws IOException {
        if (!Files.isDirectory(from)) return 0;
        Files.createDirectories(to);
        int count = 0;
        try (Stream<Path> files = Files.list(from)) {
            for (Path p : (Iterable<Path>) files::iterator) {
                if (!Files.isRegularFile(p) || p.getFileName().toString().startsWith("_")) continue;
                Files.copy(p, to.resolve(p.getFileName().toString()), StandardCopyOption.REPLACE_EXISTING);
                count++;
            }
        }
        return count;
    }

    /** Отправить настройки в папку. Возвращает число файлов. */
    public static int push(String folder) throws IOException {
        Config.save();
        HwData.save();
        ExtraData.save();
        Path root = remote(folder);
        int count = 0;
        for (String f : FILES) {
            Path src = config().resolve(f);
            if (Files.exists(src)) {
                Files.copy(src, root.resolve(f), StandardCopyOption.REPLACE_EXISTING);
                count++;
            }
        }
        for (String d : DIRS) count += copyTree(config().resolve(d), root.resolve(d));
        return count;
    }

    /** Забрать настройки из папки и применить. Возвращает число файлов. */
    public static int pull(String folder) throws IOException {
        Path root = remote(folder);
        int count = 0;
        for (String f : FILES) {
            Path src = root.resolve(f);
            if (Files.exists(src)) {
                Files.copy(src, config().resolve(f), StandardCopyOption.REPLACE_EXISTING);
                count++;
            }
        }
        for (String d : DIRS) count += copyTree(root.resolve(d), config().resolve(d));
        Config.load();
        HwData.load();
        ExtraData.load();
        ScriptEngine.reload();
        return count;
    }
}
