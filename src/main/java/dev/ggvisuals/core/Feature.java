package dev.ggvisuals.core;

import java.util.ArrayList;
import java.util.List;

/** Declarative description of a feature and its settings. */
public final class Feature {
    public enum Column { VISUALS, TOOLS, HUD, SOUNDS }
    public enum Kind { SLIDER, CHOICE, TEXT, KEY, NOTE }

    public record Setting(Kind kind, String key, String[] label, float min, float max, float def,
                          String defText, String[][] options) {}

    public final String id, name;
    public final Column column;
    public final boolean defaultOn;
    public final List<Setting> settings = new ArrayList<>();

    private Feature(Column column, String id, String name, boolean on) {
        this.column = column; this.id = id; this.name = name; this.defaultOn = on;
    }

    private Feature slider(String key, float min, float max, float def, String... label) {
        settings.add(new Setting(Kind.SLIDER, key, label, min, max, def, "", null));
        return this;
    }
    private Feature choice(String key, String[] label, String[]... options) {
        settings.add(new Setting(Kind.CHOICE, key, label, 0, options.length - 1, 0, "", options));
        return this;
    }
    private Feature text(String key, String def, String... label) {
        settings.add(new Setting(Kind.TEXT, key, label, 0, 0, 0, def, null));
        return this;
    }
    private Feature key(String key, String... label) {
        settings.add(new Setting(Kind.KEY, key, label, 0, 0, Keys.NONE, "", null));
        return this;
    }
    private Feature note(String... label) {
        settings.add(new Setting(Kind.NOTE, "", label, 0, 0, 0, "", null));
        return this;
    }

    private static String[] l(String ua, String ru, String en) { return new String[]{ua, ru, en}; }
    private static Feature of(Column c, String id, String name, boolean on) {
        return new Feature(c, id, name, on);
    }

    public static List<Feature> all() {
        List<Feature> f = new ArrayList<>();
        String[] style = l("Стиль", "Стиль", "Style");
        String[] size = l("Розмір", "Размер", "Size");
        String[] color = l("Колір", "Цвет", "Color");
        String[] vol = l("Гучність", "Громкость", "Volume");

        // VISUALS
        f.add(of(Column.VISUALS, "lume", "Lume", false)
                .note("Нічне бачення: світло в темряві", "Ночное зрение: светло в темноте", "Night vision in darkness"));
        f.add(of(Column.VISUALS, "hitcolor", "HitColor", true)
                .choice("color", color,
                        l("Зелений", "Зелёный", "Green"), l("Синій", "Синий", "Blue"),
                        l("Бірюзовий", "Бирюзовый", "Cyan"), l("Фіолетовий", "Фиолетовый", "Purple"),
                        l("Червоний", "Красный", "Red"), l("Золотий", "Золотой", "Gold"),
                        l("Рожевий", "Розовый", "Pink"), l("Білий", "Белый", "White"),
                        l("Тема", "Тема", "Theme"))
                .slider("alpha", 25, 100, 70, "Яскравість", "Яркость", "Intensity"));
        f.add(of(Column.VISUALS, "targetesp", "TargetESP", true)
                .choice("style", style,
                        l("Дужки", "Скобки", "Brackets"), l("Кільце", "Кольцо", "Ring"),
                        l("Куточки", "Уголки", "Corners"), l("Орбіти", "Орбиты", "Orbits"),
                        l("Ромб", "Ромб", "Diamond"))
                .choice("color", color,
                        l("Червоний", "Красный", "Red"), l("Тема", "Тема", "Theme"),
                        l("Зелений", "Зелёный", "Green"), l("Синій", "Синий", "Blue"),
                        l("Бірюзовий", "Бирюзовый", "Cyan"), l("Фіолетовий", "Фиолетовый", "Purple"),
                        l("Золотий", "Золотой", "Gold"), l("Білий", "Белый", "White"))
                .slider("size", 60, 160, 100, size));
        f.add(of(Column.VISUALS, "jumpcircle", "JumpCircle", false).choice("style", style,
                l("Сяюче подвійне", "Сияющее двойное", "Glow Double"), l("Кільце", "Кольцо", "Ring"),
                l("Пульс", "Пульс", "Pulse"), l("Хвиля", "Волна", "Wave")));
        f.add(of(Column.VISUALS, "arrows", "Arrows", false)
                .slider("radius", 30, 200, 70, "Радіус", "Радиус", "Radius")
                .note("Лише гравці, яких видно", "Только видимые игроки", "Visible players only"));
        f.add(of(Column.VISUALS, "trail", "Trail", false).choice("style", style,
                l("Стрічка+", "Лента+", "Glow Ribbon"), l("Лінія", "Линия", "Line"),
                l("Крапки", "Точки", "Dots"), l("Іскри", "Искры", "Sparkles"),
                l("Спіраль", "Спираль", "Helix"), l("Веселка", "Радуга", "Rainbow"),
                l("Хвиля", "Волна", "Wave"))
                .note("Видно від 3-ї особи", "Видно от 3-го лица", "Best seen in third person"));
        f.add(of(Column.VISUALS, "hitmarker", "HitMarker", true).slider("size", 4, 30, 10, size));
        f.add(of(Column.VISUALS, "crosshair", "Crosshair", false).choice("style", style,
                l("Хрест", "Крест", "Cross"), l("Крапка", "Точка", "Dot"), l("Коло", "Круг", "Circle"),
                l("Кутики", "Уголки", "Angles"))
                .slider("size", 10, 120, 32, size)
                .choice("color", color,
                        l("Тема", "Тема", "Theme"), l("Білий", "Белый", "White"),
                        l("Червоний", "Красный", "Red"), l("Зелений", "Зелёный", "Green"),
                        l("Бірюзовий", "Бирюзовый", "Cyan"), l("Жовтий", "Жёлтый", "Yellow"),
                        l("Рожевий", "Розовый", "Pink"), l("Помаранч.", "Оранж.", "Orange"))
                .note("Стандартний приціл приховано", "Стандартный прицел скрыт", "Vanilla crosshair hidden"));
        f.add(of(Column.VISUALS, "wings", "Wings", false).choice("style", style,
                l("Срібні", "Серебряные", "Silver Angel"),
                l("Вогняні", "Огненные", "Fire Demon"),
                l("Клинки", "Клинки", "Crimson Blades"),
                l("Ендер", "Эндер", "Ender Violet"))
                .slider("size", 50, 150, 90, size)
                .note("Видно від 3-ї особи (F5)", "Видно от 3-го лица (F5)", "Third person only (F5)"));
        f.add(of(Column.VISUALS, "glint", "Glint", true).choice("color", color,
                l("Синій", "Синий", "Blue"), l("Стандарт", "Стандарт", "Standard"),
                l("Червоний", "Красный", "Red"), l("Білий", "Белый", "White"),
                l("Жовтий", "Жёлтый", "Yellow"), l("Зелений", "Зелёный", "Green"))
                .note("Текстури в assets/ggvisuals/textures/glint", "Текстуры в assets/ggvisuals/textures/glint", "All 6 PNGs bundled"))
        ;
        f.add(of(Column.VISUALS, "capes", "Capes", false).choice("style", style,
                l("GG Dark", "GG Dark", "GG Dark"),
                l("GG Crimson", "GG Crimson", "GG Crimson"),
                l("GG Aurora", "GG Aurora", "GG Aurora"))
                .note("3D-плащ із логотипом GG", "3D-плащ с логотипом GG", "3D cape with GG logo"));
        f.add(of(Column.VISUALS, "sky", "Sky", false).choice("style", style,
                l("Захід", "Закат", "Sunset"), l("Сяйво", "Сияние", "Aurora"),
                l("Ніч", "Ночь", "Night"), l("Рожеве", "Розовое", "Rose"),
                l("Бірюза", "Бирюза", "Aqua"), l("Багряний", "Багровый", "Crimson")));
        f.add(of(Column.VISUALS, "stretch", "Stretch", false).choice("preset", l("Формат", "Формат", "Preset"),
                l("Свій", "Свой", "Custom"), l("4:3", "4:3", "4:3"),
                l("5:4", "5:4", "5:4"), l("16:10", "16:10", "16:10"),
                l("21:9", "21:9", "21:9"))
                .slider("value", 60, 160, 125, "Розтяг %", "Растяг %", "Stretch %")
                .note("Повзунок у режимі «Свій»", "Ползунок в режиме «Свой»", "Slider in Custom mode"));
        f.add(of(Column.VISUALS, "hands", "Hands", false)
                .choice("hand", l("Рука", "Рука", "Hand"),
                        l("Обидві", "Обе", "Both"), l("Права", "Правая", "Right"), l("Ліва", "Левая", "Left"))
                .choice("swing", l("Анімація", "Анимация", "Swing"),
                        l("Стандарт", "Стандарт", "Vanilla"), l("Плавний", "Плавный", "Smooth"),
                        l("Слайд", "Слайд", "Slide"), l("Оберт", "Вращение", "Spin"),
                        l("Удар", "Удар", "Punch"), l("Нахил", "Наклон", "Tilt"))
                .slider("x", -150, 150, 0, "X", "X", "X")
                .slider("y", -150, 150, 0, "Y", "Y", "Y")
                .slider("scale", 30, 220, 100, "Масштаб", "Масштаб", "Scale")
                .note("Чари оновлено на синій блиск", "Чары обновлены на синий блеск", "Blue enchant glint built-in"));

        // TOOLS
        f.add(of(Column.TOOLS, "autosprint", "AutoSprint", true).choice("mode", l("Режим", "Режим", "Mode"),
                l("Вперед", "Вперёд", "Forward"), l("Будь-який рух", "Любое движение", "Any movement")));
        f.add(of(Column.TOOLS, "elytraswap", "ElytraSwap", false)
                .key("swap", "Перемкнути", "Переключить", "Swap")
                .note("Повертає попередній слот", "Возвращает прошлый слот", "Restores previous hotbar slot"));
        f.add(of(Column.TOOLS, "clickpearl", "ClickPearl", false)
                .key("throw", "Кинути перл", "Кинуть перл", "Throw pearl")
                .note("Плавне перемикання для античіту", "Плавное переключение для античита", "Delayed legit swap"));
        f.add(of(Column.TOOLS, "bow", "BowOptimizer", false).choice("mode", l("Режим", "Режим", "Mode"),
                l("Повільний", "Медленный", "Slow"), l("Середній", "Средний", "Medium"), l("Швидкий", "Быстрый", "Fast")));
        Feature msg = of(Column.TOOLS, "buttonmsg", "ButtonMessages", false);
        for (int i = 1; i <= 5; i++)
            msg.text("t" + i, "", "Текст " + i, "Текст " + i, "Text " + i)
               .key("k" + i, "Клавіша " + i, "Клавиша " + i, "Key " + i);
        f.add(msg);

        // HUD
        for (String[] h : new String[][]{{"watermark", "WaterMark"}, {"targethud", "TargetHUD"}, {"potions", "Potions"},
                {"cooldowns", "Cooldowns"}, {"keycaps", "KeyCaps"}, {"armorhud", "ArmorHUD"}, {"inventory", "LookInventory"}})
            f.add(of(Column.HUD, h[0], h[1], true));
        f.add(of(Column.HUD, "notifications", "Notifications", true));

        // SOUNDS (HitSounds only, per user request)
        f.add(of(Column.SOUNDS, "hitsound", "HitSounds", true)
                .choice("style", style,
                        l("Дзвін", "Звон", "Bell"), l("Поп", "Поп", "Pop"),
                        l("Бас", "Бас", "Bass"), l("Клік", "Клик", "Click"))
                .slider("vol", 10, 100, 75, vol));
        return f;
    }
}
