package com.moonbn.gui;

import com.moonbn.config.Config;
import com.moonbn.config.ExtraData;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import net.minecraft.client.gui.screen.Screen;

import java.util.ArrayList;
import java.util.List;

/** Быстрые настройки: избранные функции одним списком с переключателями. */
public class QuickScreen extends PageScreen {
    public QuickScreen(Screen parent) {
        super(parent, "Быстрые настройки");
    }

    @Override protected String heading() { return "Быстрые настройки"; }

    @Override protected String hint() { return "поиск по функциям: введи часть названия"; }

    private List<Feature> shown() {
        String q = text().toLowerCase();
        List<Feature> list = new ArrayList<>();
        for (Feature f : FeatureManager.all()) {
            boolean fav = ExtraData.isFavorite(f.getId());
            if (q.isEmpty() ? fav : (f.getName().toLowerCase().contains(q) || f.getId().contains(q))) list.add(f);
        }
        return list;
    }

    @Override
    protected List<Item> items() {
        List<Item> items = new ArrayList<>();
        for (Feature f : shown()) items.add(new Item(f.getName(), f.isEnabled() ? "Включена" : "Выключена", f.isEnabled() ? 0xFF55FF77 : 0));
        return items;
    }

    @Override
    protected List<String> info() {
        List<String> info = new ArrayList<>();
        info.add(text().isEmpty() ? "Здесь избранные функции (звёздочка на карточке в меню). Чтобы найти любую другую, введи часть названия в поле." : "Результаты поиска.");
        List<Feature> list = shown();
        if (selected >= 0 && selected < list.size()) info.add(list.get(selected).getDescription());
        return info;
    }

    @Override
    protected List<Btn> buttons() {
        List<Btn> b = new ArrayList<>();
        b.add(new Btn("Вкл / выкл", () -> {
            List<Feature> list = shown();
            if (selected < 0 || selected >= list.size()) { fail("Выбери функцию"); return; }
            list.get(selected).toggle();
            Config.save();
        }));
        b.add(new Btn("В избранное", () -> {
            List<Feature> list = shown();
            if (selected < 0 || selected >= list.size()) { fail("Выбери функцию"); return; }
            ExtraData.toggleFavorite(list.get(selected).getId());
            ok("Избранное обновлено");
        }));
        b.add(new Btn("Назад", this::back));
        return b;
    }
}
