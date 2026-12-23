package com.noctolisium.noctostarsiege.elaya.item;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

/**
 * Аутентичные названия (multi-segment RGB HEX) и полные тултипы/приписки артефактов
 * из оригинального ElayaPlus 1.2.3 (без изменения игровой логики).
 */
public final class ElayaTooltips {
    private ElayaTooltips() {
    }

    private static MutableComponent seg(String text, int rgb, boolean bold, boolean italic) {
        return Component.literal(text).withStyle(Style.EMPTY.withColor(rgb).withBold(bold).withItalic(italic));
    }

    private static Component line(String text, int rgb, boolean italic) {
        return Component.literal(text).withStyle(Style.EMPTY.withColor(rgb).withItalic(italic));
    }

    private static Component blank() {
        return Component.empty();
    }

    public static Component customName(String id) {
        return switch (id) {
            case "arilo_sovereign" -> seg("✦ ", 0x48F5EC, false, false)
                    .append(seg("Первородный Венец ", 0xFFD858, true, false))
                    .append(seg("Арилы", 0xFF6A1A, true, false))
                    .append(seg(" ✦", 0x48F5EC, false, false));

            case "arilo_spark_echo" -> seg("✦ ", 0x48F5EC, false, false)
                    .append(seg("Искра Арилы: ", 0x2CE8DF, true, false))
                    .append(seg("Эхо", 0xB9FFFA, true, false))
                    .append(seg(" ✦", 0x48F5EC, false, false));

            case "arilo_spark_storm" -> seg("✦ ", 0x48F5EC, false, false)
                    .append(seg("Искра Арилы: ", 0xFFC618, true, false))
                    .append(seg("Гроза", 0x60D5FF, true, false))
                    .append(seg(" ✦", 0x48F5EC, false, false));

            case "arilo_spark_tide" -> seg("✦ ", 0x48F5EC, false, false)
                    .append(seg("Искра Арилы: ", 0x1BA6FF, true, false))
                    .append(seg("Прилив", 0xD6FAFF, true, false))
                    .append(seg(" ✦", 0x48F5EC, false, false));

            case "celestial_cube" -> seg("✦ ", 0x68E8FF, false, false)
                    .append(seg("Куб ", 0xFFFBE8, true, false))
                    .append(seg("Небесных Граней", 0xFFD858, true, false))
                    .append(seg(" ✦", 0x68E8FF, false, false));

            case "crimson_scythe" -> seg("✦ ", 0xFF4838, false, false)
                    .append(seg("Коса ", 0xC81830, true, false))
                    .append(seg("Багрового Пламени", 0xFF6A1A, true, false))
                    .append(seg(" ✦", 0xFF4838, false, false));

            case "eclipse_lantern" -> seg("✦ ", 0x48F5EC, false, false)
                    .append(seg("Фонарь ", 0x2CE8DF, true, false))
                    .append(seg("Затмения", 0xFFC618, true, false))
                    .append(seg(" ✦", 0xFF6A00, false, false));

            case "ink_brush" -> seg("✦ ", 0x48F5EC, false, false)
                    .append(seg("Кисть ", 0x2CE8DF, true, false))
                    .append(seg("Арилы", 0xFFC618, true, false))
                    .append(seg(" ✦", 0xFF6A00, false, false));

            case "lightning_spear" -> seg("✦ ", 0x48F5EC, false, false)
                    .append(seg("Копьё ", 0x60D5FF, true, false))
                    .append(seg("Молнии", 0xFFD858, true, false))
                    .append(seg(" ✦", 0x48F5EC, false, false));

            case "mole_drill_hammer" -> seg("⚙ ", 0xE8B018, false, false)
                    .append(seg("Бур-Молот ", 0xC8D2DC, true, false))
                    .append(seg("«Крот-V»", 0xF2801C, true, false))
                    .append(seg(" ⚙", 0xE8B018, false, false));

            case "sculk_greatsword" -> seg("✦ ", 0x48F5EC, false, false)
                    .append(seg("Клеймор ", 0x1CC4C2, true, false))
                    .append(seg("Глубинного Эха", 0xB9FFFA, true, false))
                    .append(seg(" ✦", 0x48F5EC, false, false));

            case "seraph_wing_mantle" -> seg("✦ ", 0x48F5EC, false, false)
                    .append(seg("Крылья ", 0x62E0E0, true, false))
                    .append(seg("Звёздного Вихря", 0xFFD440, true, false))
                    .append(seg(" ✦", 0x48F5EC, false, false));

            case "sift_resonator" -> seg("\ue029 ", 0xFFFFFF, false, false)
                    .append(seg("Резонатор ", 0x48F5EC, true, false))
                    .append(seg("Сифта", 0xFFD41E, true, false))
                    .append(seg(" \ue029", 0xFFFFFF, false, false));

            case "tidal_heart" -> seg("✦ ", 0x5CE1E6, false, false)
                    .append(seg("Сердце ", 0x5CE1E6, true, false))
                    .append(seg("Прилива", 0xB9FFFA, true, false))
                    .append(seg(" ✦", 0x5CE1E6, false, false));

            case "wayfarer_astrolabe" -> seg("✦ ", 0x48F5EC, false, false)
                    .append(seg("Астролябия ", 0xE2B448, true, false))
                    .append(seg("Странника", 0xB888FF, true, false))
                    .append(seg(" ✦", 0x48F5EC, false, false));

            case "yarilo_ember", "arila_spark_flame" -> seg("✦ ", 0x48F5EC, false, false)
                    .append(seg("Искра Арилы: ", 0xFFC618, true, false))
                    .append(seg("Пламя", 0xFF6A00, true, false))
                    .append(seg(" ✦", 0x48F5EC, false, false));

            default -> Component.literal(id);
        };
    }

    public static ItemLore lore(String id) {
        List<Component> lines = switch (id) {
            case "arilo_sovereign" -> List.of(
                    line("Слияние Четырёх Искр: Пламя, Эхо, Гроза и Прилив.", 0xB9FFFA, true),
                    blank(),
                    line("В руке (Легендарная реликвия):", 0xFFD858, false),
                    line(" • 12 урона, +1.5 бл. дальности, +20% скорости", 0xFFF8D6, false),
                    line(" • +2 сердца, +30% антиотбр., плавание и кислород", 0xB9FFFA, false),
                    line("ПКМ (КД 14с) — Катаклизм Четырёх Искр:", 0xFF6A1A, false),
                    line(" • Луч 4 стихий на 18 бл. (12 урона + Печать Арилы)", 0xFFE0B2, false),
                    line(" • Через 1.1с: молния + 18 урона сквозь броню всем целям", 0xFFD858, false),
                    line(" • Лечит владельца (+3 сердца, Щит III, Скорость II)", 0x68F2DE, false),
                    line("Shift + ПКМ (КД 20с) — Вознесение Арилы:", 0x48F5EC, false),
                    line(" • Стягивает врагов в 12 бл. в вихрь (Сила II, Сопр. II, Реген II)", 0xD6FAFF, false),
                    line(" • Через 1.3с: удар молнии + 16 урона сквозь броню", 0xFFD858, false),
                    blank(),
                    line("Высшая Реликвия ElayaPlus", 0xFFC618, false)
            );

            case "arilo_spark_echo" -> List.of(
                    line("Вторая из Четырёх Искр. Слышит пульс самой тишины.", 0x8CAEB4, true),
                    blank(),
                    line("Пассивно (в левой руке):", 0x48F5EC, false),
                    line(" • +15% скорости, +1 бл. дальности, +20% антиотбр.", 0xB9FFFA, false),
                    line("ПКМ (КД 10с) — Эхо-Импульс:", 0x1CC4C2, false),
                    line(" • Подсветка врагов в 28 бл. + 9 урона сквозь броню в 8 бл.", 0xD4FFFD, false),
                    line("Shift + ПКМ (КД 12с) — Теневой Шаг:", 0x5AF6EE, false),
                    line(" • Рывок сквозь тень на 10 бл. + Невидимость (4с)", 0xB9FFFA, false),
                    blank(),
                    line("Часть Слияния на Алтаре Арилы (2/4)", 0xFFC618, false)
            );

            case "arilo_spark_storm" -> List.of(
                    line("Третья из Четырёх Искр. Хранит первый раскат неба.", 0x8CAEB4, true),
                    blank(),
                    line("Пассивно — Статика и Громоотвод:", 0xFFD858, false),
                    line(" • Движение, прыжки и высота копят Статику (0–100%)", 0xFFF8D6, false),
                    line(" • Полный иммунитет к падению и молниям (+рывок от разрядов)", 0xFFF8D6, false),
                    line("Shift в воздухе — Воздушный шаг (до 2 раз):", 0x68E8FF, false),
                    line(" • Вихревой двойной прыжок (на 100% Статики 1-й бесплатен)", 0xD6F7FF, false),
                    line("ПКМ (3 заряда) — Копьё молнии / Грозовой фронт:", 0xB888FF, false),
                    line(" • Мгновенный разряд до 20 бл. (под ноги — взрывной подброс)", 0xE8D8FF, false),
                    line(" • При 100% Статики: штормовой каскад и цепь по промокшим", 0xE8D8FF, false),
                    line("Атака в падении — Разряд с неба:", 0x60D5FF, false),
                    line(" • Срывает Статику в цепную молнию на 5 врагов", 0xD6F7FF, false)
            );

            case "arilo_spark_tide" -> List.of(
                    line("Четвёртая из Четырёх Искр. Дыхание глубокого океана.", 0x7AB8CC, true),
                    blank(),
                    line("Пассивно (в левой руке):", 0x48F5EC, false),
                    line(" • +1 сердце, быстрое плавание и запас кислорода", 0xB9FFFA, false),
                    line("ПКМ (КД 10с) — Приливный Всплеск:", 0x1BA6FF, false),
                    line(" • Волна воды (8 урона), тушит огонь и лечит (+1 сердце)", 0xD6FAFF, false),
                    line("Shift + ПКМ (КД 12с) — Пузырь Защиты:", 0x68F2DE, false),
                    line(" • Щит I (8с) + поднимает врагов в 7 бл. в воздух", 0xB9FFFA, false),
                    blank(),
                    line("Часть Слияния на Алтаре Арилы (4/4)", 0xFFC618, false)
            );

            case "celestial_cube" -> List.of(
                    line("Осколок звёздного свода, повелевающий пространством.", 0x8CAEB4, true),
                    blank(),
                    line("ПКМ (КД 14с) — Суд Небесных Граней:", 0xFFD858, false),
                    line(" • Затягивает врагов в 3D-клетку куба (9 бл.)", 0xFFFBE8, false),
                    line(" • Через 1.2с казнит разломом (16 урона сквозь броню)", 0xFFE89E, false),
                    line("Shift + ПКМ (КД 18с) — Обращение Пространства:", 0x68E8FF, false),
                    line(" • 1-е нажатие: ставит Якорь на 6с + взлёт в небо", 0xD6F7FF, false),
                    line(" • 2-е нажатие: откат к Якорю, +3 сердца и взрыв", 0xB888FF, false),
                    line("   на 10 урона в точке ухода + снятие дебаффов", 0xB888FF, false),
                    blank(),
                    line("Реликвия ElayaPlus • Без пассивных статов", 0x5A7A82, false)
            );

            case "crimson_scythe" -> List.of(
                    line("Выкована из багрового пепла и неугасимого жара.", 0xB07880, true),
                    blank(),
                    line("ПКМ (КД 14с) — Багровая Жатва:", 0xFF4838, false),
                    line(" • Выпускает огненный серп на 12 бл. (8 урона + метка)", 0xFFD6CC, false),
                    line(" • Через 1с взрывает помеченных (14 урона сквозь броню)", 0xFFA88A, false),
                    line(" • Вампиризм: лечит владельца + Сила I (6с)", 0xFFCE8A, false),
                    line("Shift + ПКМ (КД 18с) — Кровавый Пакт:", 0xC81830, false),
                    line(" • Багровый взрыв вокруг (10 огн. урона, 8 бл.)", 0xFFB8C2, false),
                    line(" • Режим Пламени (8с): Сила II, Скорость II, Щит II", 0xFFD6CC, false),
                    blank(),
                    line("Оружие ElayaPlus • Можно зачаровывать", 0x784852, false)
            );

            case "eclipse_lantern" -> List.of(
                    line("Внутри него не гаснет двойное пламя Элайи.", 0x8CAEB4, true),
                    blank(),
                    line("Пассивно (в левой руке):", 0x48F5EC, false),
                    line(" • +2 сердца, +1 прочн. брони, +30% антиотбр.", 0xB9FFFA, false),
                    line("ПКМ (КД 15с) — Обетование Затмения:", 0xFFC618, false),
                    line(" • Стягивает мобов в 10 бл. перед собой (4 урона)", 0xFFF8D6, false),
                    line(" • Вешает на них Замедление III и Слабость (4с)", 0xFFD41E, false),
                    line(" • Даёт 4 золотых сердца, Сопр. I и снимает дебаффы", 0xFFE0B2, false),
                    blank(),
                    line("Реликвия ElayaPlus • Синергия с Кистью Арилы", 0x5A7A82, false)
            );

            case "ink_brush" -> List.of(
                    line("Рисует по врагам живым скалком и пламенем.", 0x8CAEB4, true),
                    blank(),
                    line("ЛКМ — Мазок Краски:", 0x48F5EC, false),
                    line(" • Ставит на врага Метку Краски (подсветка + замедл.)", 0xB9FFFA, false),
                    line("ПКМ (КД 6с) — Финальный Штрих:", 0xFFC618, false),
                    line(" • Подрывает ВСЕХ помеченных в 18 бл. (9 маг. урона)", 0xFFF8D6, false),
                    line(" • Лечит владельца за сработавшие метки", 0xFFD41E, false),
                    line(" • Если меток нет — пускает луч краски на 10 бл.", 0xFFE0B2, false),
                    blank(),
                    line("Оружие ElayaPlus • Можно зачаровывать", 0x5A7A82, false)
            );

            case "lightning_spear" -> List.of(
                    line("Застывший разряд грозового фронта в форме копья.", 0x8CAEB4, true),
                    blank(),
                    line("ПКМ (КД 5с) — Громовой Бросок:", 0x60D5FF, false),
                    line(" • Пробивает молнией на 20 бл. (11 урона сквозь броню)", 0xD6F7FF, false),
                    line(" • Вызывает удар молнии и цепь по 3 целям в 6 бл.", 0xFFD858, false),
                    line("Атака в падении — Разряд с неба:", 0xB888FF, false),
                    line(" • Цепная молния по ближайшим врагам", 0xE8D8FF, false),
                    blank(),
                    line("Оружие ElayaPlus • Отголосок Грозы", 0x5A7A82, false)
            );

            case "mole_drill_hammer" -> List.of(
                    line("Тяжёлый подземный паровой проходчик.", 0x8C98A4, true),
                    blank(),
                    line("ЛКМ — Точечная копка (1×1):", 0xC8D2DC, false),
                    line(" • Работает как усиленная незеритовая кирка", 0xA4B0BC, false),
                    line("ПКМ (КД 1.5с) — Буровой Удар 5×5:", 0xE8B018, false),
                    line(" • Выбуривает квадрат 5×5 по стене, полу или потолку", 0xFFE89E, false),
                    line(" • Не ломает сундуки, дерево, стекло и бедрок", 0xD4C494, false),
                    line("Shift + ПКМ (КД 4с) — Тоннельный Бур 3×3×4:", 0xF2801C, false),
                    line(" • Пробивает коридор 3×3 на 4 блока вглубь", 0xFFD2A6, false),
                    blank(),
                    line("Инструмент ElayaPlus • Можно зачаровывать", 0x5A6670, false)
            );

            case "sculk_greatsword" -> List.of(
                    line("Тяжёлый двуручник, впитавший рёв Древнего Города.", 0x6E9AA2, true),
                    blank(),
                    line("Тяжёлый двуручник (в руке):", 0x48F5EC, false),
                    line(" • 10 урона, +1.2 бл. дальности, +20% антиотбр.", 0xB9FFFA, false),
                    line("ПКМ (КД 14с) — Раскол Бездны:", 0x1CC4C2, false),
                    line(" • Звуковая трещина на 15 бл. (15 урона сквозь броню)", 0xD4FFFD, false),
                    line(" • Накладывает Тьму и Замедление III (4с)", 0x94DCE0, false),
                    line("Shift + ПКМ (КД 18с) — Рёв Глубин:", 0x5AF6EE, false),
                    line(" • Акустический разлом (10 бл.): 8 урона + Тьма/Зам. IV", 0xD4FFFD, false),
                    line(" • Через 1.2с второе эхо (12 урона сквозь броню)", 0x94DCE0, false),
                    line(" • Владельцу: Сопрот. II (6с), Сила I (8с) и Щит", 0xB9FFFA, false),
                    blank(),
                    line("Двуручное оружие ElayaPlus • Можно зачаровывать", 0x486E76, false)
            );

            case "seraph_wing_mantle" -> List.of(
                    line("Боевой нагрудник и элитры в одном предмете.", 0x8CAEB4, true),
                    blank(),
                    line("В слоте груди:", 0x48F5EC, false),
                    line(" • Полёт и планирование на фейерверках", 0xC2FFFC, false),
                    line(" • +6 брони, +1.5 прочности, +15% скорости", 0xB9FFFA, false),
                    line(" • +2.5 бл. безопасного падения", 0xB9FFFA, false),
                    line("Крылатый Отпор (при уроне, КД 12с):", 0xFFD440, false),
                    line(" • Вихревой взрыв отбрасывает врагов вокруг", 0xFFF8D6, false),
                    line(" • Скорость II (4с) + Сопрот. I (3с) + Плавн. пад.", 0xFFE8A3, false),
                    blank(),
                    line("Броня ElayaPlus • Можно зачаровывать", 0x5A7A82, false)
            );

            case "sift_resonator" -> List.of(
                    line("Отзывается на скрытые потоки Сифта в этом мире.", 0x8CAEB4, true),
                    blank(),
                    line("ПКМ (КД 12с) — Импульс Сифта:", 0x48F5EC, false),
                    line(" • Подсвечивает всех в 18 бл. сквозь стены (8с)", 0xB9FFFA, false),
                    line(" • Ослабляет врагов, даёт Ночн. зрение и снимает Тьму", 0xB9FFFA, false),
                    line("Shift + ПКМ (КД 20с) — Завеса Сифта:", 0xFFD41E, false),
                    line(" • Невидимость и Скорость II на 6с для скрытого манёвра", 0xFFF8D6, false),
                    line(" • Ослепляет и замедляет врагов в 8 бл. вокруг", 0xFFE0B2, false),
                    blank(),
                    line("Артефакт Сифта • Уровень резонанса: I", 0x5A7A82, false)
            );

            case "tidal_heart" -> List.of(
                    line("Запечатанная в кольцах капля тихой глубины.", 0x7AB8CC, true),
                    line("Она ещё спит — но вода уже слушает её ритм.", 0x7AB8CC, true),
                    blank(),
                    line("Пассивно — Память Течения:", 0x5CE1E6, false),
                    line("• +10% скорости, дыхание и лёгкость в воде", 0xB9FFFA, false),
                    line("• Каждая 3-я атака: импульс глубины (+3 урона и замедление)", 0xB9FFFA, false),
                    line("• В воде и под дождём перезарядка умений -25%", 0xB9FFFA, false),
                    blank(),
                    line("ПКМ (КД 8с) — Катящийся Водоворот:", 0x5CE1E6, false),
                    line("• Запускает вращающийся водяной шар (катит и огибает рельеф)", 0xB9FFFA, false),
                    line("• Засасывает мобов внутрь себя, тащит их и гасит снаряды", 0xB9FFFA, false),
                    line("• В конце пути схлопывается с гейзером воды", 0xB9FFFA, false),
                    blank(),
                    line("Shift + ПКМ — Нырок в Течение:", 0x5CE1E6, false),
                    line("• Если шар катится — мгновенно переливает тебя внутрь него", 0xB9FFFA, false),
                    line("  с выныриванием (12 урона сквозь броню, подброс и подхил)", 0xB9FFFA, false),
                    line("• Если шара нет (КД 10с): на 2с уходишь в невидимый быстрый", 0xB9FFFA, false),
                    line("  водный поток со следом пузырьков и всплеском при выходе", 0xB9FFFA, false),
                    blank(),
                    line("Отголосок Прилива · I ступень", 0x5A7A82, false)
            );

            case "wayfarer_astrolabe" -> List.of(
                    line("Древний небесный навигатор для долгих странствий.", 0x8CAEB4, true),
                    blank(),
                    line("Пассивно (в левой руке):", 0x48F5EC, false),
                    line(" • +20% скорости, +1 бл. дальности стройки", 0xB9FFFA, false),
                    line(" • Авто-шаг на блоки без прыжков", 0xB9FFFA, false),
                    line("Shift + ПКМ — Запечатлеть Маяк:", 0xE2B448, false),
                    line(" • Сохраняет текущую точку возврата", 0xFFF8D6, false),
                    line("ПКМ (КД 20с) — Звёздный Возврат:", 0xB888FF, false),
                    line(" • Переносит к Маяку + Ночное зрение (30с)", 0xEAD6FF, false),
                    line(" • Без Маяка даёт Спешку и Ночное зрение", 0xEAD6FF, false),
                    blank(),
                    line("Навигатор ElayaPlus", 0x5A7A82, false)
            );

            case "yarilo_ember" -> List.of(
                    line("Первая частота Арилы — живое пламя в твоих руках", 0x8CAEB4, true),
                    blank(),
                    line("Пассивно — «Накопленный жар»:", 0x48F5EC, false),
                    line(" • Иммунитет к огню и лаве (в руке / левой руке)", 0xB9FFFA, false),
                    line(" • Удары и рывок копят до 4 орбитальных стаков Жара", 0xB9FFFA, false),
                    line(" • На 4 стаках удар выпускает дугу Огненного среза", 0xFFD41E, false),
                    blank(),
                    line("ПКМ (двойное) — «Перегрев»:", 0xFFC618, false),
                    line(" • 1-е ПКМ: выпад с горящим шлейфом (КД 5.5с)", 0xFFF8D6, false),
                    line(" • 2-е ПКМ (2.5с): Перегрев + Вспышка сверхновой", 0xFF6A00, false),
                    line("   (сбивает снаряды, очищает дебаффы, 3–4 стака усиливают; КД 13с)", 0xFFE0B2, false),
                    line("Shift + ПКМ: Вспышка сверхновой на месте (КД 12с)", 0xFF8C42, false),
                    blank(),
                    line("Реликвия ElayaPlus", 0x5A7A82, false)
            );

            case "arila_spark_flame" -> List.of(
                    line("Первая из Четырёх Искр. Пробуждённое пламя в твоих руках.", 0x8CAEB4, true),
                    blank(),
                    line("ЛКМ — Цепной Жар:", 0x48F5EC, false),
                    line(" • +2.5 маг. урона и цепной перескок до 2 ближайших врагов", 0xB9FFFA, false),
                    line(" • Копит до 5 стаков Жара (+2 по горящей цели)", 0xFFD41E, false),
                    line("ПКМ (КД 8с / 7с с другой Искрой) — Огненный Рывок:", 0xFFC618, false),
                    line(" • Прорыв вперёд с поджогом и ослаблением врагов", 0xFFF8D6, false),
                    line("Shift + ПКМ (КД 28с) — Вспышка Сверхновой:", 0xFF6A00, false),
                    line(" • Сжигает стаки Жара (+15% урона/стак, усиление на 5 стаках)", 0xFFE0B2, false),
                    blank(),
                    line("Часть Слияния на Алтаре Арилы (1/4)", 0xFFC618, false)
            );

            default -> ItemLore.EMPTY.lines();
        };
        return new ItemLore(lines);
    }
}
