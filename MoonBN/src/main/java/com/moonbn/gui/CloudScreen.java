package com.moonbn.gui;

import com.moonbn.config.CloudSync;
import com.moonbn.config.ExtraData;
import net.minecraft.client.gui.screen.Screen;

import java.util.ArrayList;
import java.util.List;

/** Moon Cloud: отправка и получение настроек через папку синхронизации. */
public class CloudScreen extends PageScreen {
    public CloudScreen(Screen parent) {
        super(parent, "Moon Cloud");
    }

    @Override protected String heading() { return "Moon Cloud"; }

    @Override protected String hint() { return "путь к папке синхронизации, например /storage/emulated/0/Sync"; }

    @Override
    protected List<Item> items() {
        List<Item> items = new ArrayList<>();
        items.add(new Item("Папка: " + (ExtraData.cloudDir.isEmpty() ? "не задана" : ExtraData.cloudDir), "Введи путь в поле и нажми «Задать папку»", 0));
        items.add(new Item("Что копируется", "Настройки, ХВ-данные, списки, конфиги, профили и скрипты. Аккаунты не копируются", 0));
        return items;
    }

    @Override
    protected List<String> info() {
        List<String> info = new ArrayList<>();
        info.add("Moon Cloud работает через папку: выбери папку, которую уже синхронизирует Syncthing, Dropbox или Google Drive, и на втором устройстве выбери ту же.");
        info.add("Отправить: копирует твои файлы в подпапку moon_bn_cloud. Получить: забирает их оттуда и сразу применяет.");
        info.add("Собственного сервера у Moon BN нет, поэтому сам по себе интернет-облако не создаётся.");
        return info;
    }

    @Override
    protected List<Btn> buttons() {
        List<Btn> b = new ArrayList<>();
        b.add(new Btn("Задать папку", () -> {
            if (text().isEmpty()) { fail("Введи путь"); return; }
            ExtraData.cloudDir = text();
            ExtraData.save();
            ok("Папка задана");
            input = "";
        }));
        b.add(new Btn("Отправить", () -> {
            try {
                ok("Отправлено файлов: " + CloudSync.push(ExtraData.cloudDir));
            } catch (Exception e) { fail(e.getMessage()); }
        }));
        b.add(new Btn("Получить", () -> {
            try {
                ok("Получено файлов: " + CloudSync.pull(ExtraData.cloudDir));
            } catch (Exception e) { fail(e.getMessage()); }
        }));
        b.add(new Btn("Назад", this::back));
        return b;
    }
}
