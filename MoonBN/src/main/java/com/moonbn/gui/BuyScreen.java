package com.moonbn.gui;

import com.moonbn.hw.HwData;
import com.moonbn.module.impl.HwAutoBuy;
import net.minecraft.client.gui.screen.Screen;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Автопокупка 2.0: несколько списков, фильтры «обязательно» и «исключить», цена и количество. Доступна без входа в мир. */
public class BuyScreen extends PageScreen {
    public BuyScreen(Screen parent) {
        super(parent, "Автопокупка");
    }

    @Override protected String heading() { return "Автопокупка · " + HwData.activeList; }

    @Override protected String hint() { return "предмет: кирка stinger макс 5000 кол 1  |  или значение для кнопок ниже"; }

    @Override
    protected List<Item> items() {
        List<Item> items = new ArrayList<>();
        for (HwData.BuyItem it : HwData.BUY) {
            String sub = "до " + (it.maxPrice > 0 ? it.maxPrice : "любой цены") + " · " + it.count + " шт."
                    + (it.require != null && !it.require.isBlank() ? " · нужно: " + it.require : "")
                    + (it.exclude != null && !it.exclude.isBlank() ? " · без: " + it.exclude : "");
            items.add(new Item(it.name, sub, it.enabled ? 0xFF55FF77 : 0xFF9096A8));
        }
        return items;
    }

    private HwData.BuyItem chosen() {
        return selected >= 0 && selected < HwData.BUY.size() ? HwData.BUY.get(selected) : null;
    }

    @Override
    protected List<String> info() {
        List<String> info = new ArrayList<>();
        info.add("Списки: " + String.join(", ", HwData.listNames()) + " (активный: " + HwData.activeList + ")");
        info.add("Команда рынка: /" + HwData.buyCommand + ". Запуск покупок происходит в игре, на сервере.");
        info.add("«Нужно» и «Без» это слова через пробел, которые должны быть (или не должны быть) в названии и описании предмета.");
        info.add("Цена читается из описания предмета (строка с «цена», «стоимость» или «$»). Если цену прочитать нельзя, предмет пропускается.");
        return info;
    }

    @Override
    protected List<Btn> buttons() {
        List<Btn> b = new ArrayList<>();
        b.add(new Btn("Добавить", () -> {
            if (text().isEmpty()) { fail("Введи предмет, например: кирка stinger макс 5000"); return; }
            String error = HwAutoBuy.addFromTokens(new ArrayList<>(Arrays.asList(text().split("\\s+"))));
            if (error == null) { ok("Добавлено"); input = ""; } else fail(error);
        }));
        b.add(new Btn("Вкл / выкл", () -> {
            HwData.BuyItem it = chosen();
            if (it == null) { fail("Выбери предмет"); return; }
            it.enabled = !it.enabled;
            HwData.save();
        }));
        b.add(new Btn("Макс. цена", () -> {
            HwData.BuyItem it = chosen();
            long v = HwAutoBuy.parseNumber(text());
            if (it == null || v < 0) { fail("Выбери предмет и введи число (5000, 5к, 1.5м)"); return; }
            it.maxPrice = v;
            HwData.save();
            ok("Цена обновлена");
            input = "";
        }));
        b.add(new Btn("Количество", () -> {
            HwData.BuyItem it = chosen();
            long v = HwAutoBuy.parseNumber(text());
            if (it == null || v < 1) { fail("Выбери предмет и введи количество"); return; }
            it.count = (int) Math.min(v, 100000);
            HwData.save();
            ok("Количество обновлено");
            input = "";
        }));
        b.add(new Btn("Нужно", () -> {
            HwData.BuyItem it = chosen();
            if (it == null) { fail("Выбери предмет"); return; }
            it.require = text();
            HwData.save();
            ok(text().isEmpty() ? "Фильтр «нужно» снят" : "Фильтр «нужно» задан");
            input = "";
        }));
        b.add(new Btn("Без", () -> {
            HwData.BuyItem it = chosen();
            if (it == null) { fail("Выбери предмет"); return; }
            it.exclude = text();
            HwData.save();
            ok(text().isEmpty() ? "Фильтр «без» снят" : "Фильтр «без» задан");
            input = "";
        }));
        b.add(new Btn("Удалить", () -> {
            HwData.BuyItem it = chosen();
            if (it == null) { fail("Выбери предмет"); return; }
            HwData.BUY.remove(it);
            HwData.save();
            selected = -1;
        }, true));
        b.add(new Btn("След. список", () -> {
            List<String> names = HwData.listNames();
            int i = (names.indexOf(HwData.activeList) + 1) % names.size();
            HwData.switchList(names.get(i));
            selected = -1;
            ok("Список: " + HwData.activeList);
        }));
        b.add(new Btn("Новый список", () -> {
            String name = text();
            if (name.isEmpty()) { fail("Введи название списка"); return; }
            HwData.switchList(name);
            selected = -1;
            ok("Создан и выбран: " + name);
            input = "";
        }));
        b.add(new Btn("Удалить список", () -> {
            if (HwData.deleteList(HwData.activeList)) { selected = -1; ok("Список удалён"); } else fail("Последний список удалить нельзя");
        }, true));
        b.add(new Btn("Команда рынка", () -> {
            String c = text().startsWith("/") ? text().substring(1) : text();
            if (c.isEmpty()) { fail("Введи команду, например: ah"); return; }
            HwData.buyCommand = c;
            HwData.save();
            ok("Команда: /" + c);
            input = "";
        }));
        b.add(new Btn("Назад", this::back));
        return b;
    }
}
