package com.radiologistics.create.node;

import com.radiologistics.create.radio.RadioNetworkManager;

import java.util.HashMap;
import java.util.Map;

public class NodePortDocs {

    public record PortDoc(
        String displayName,
        String dataType,
        String description
    ) {}

    private static final Map<String, PortDoc> DOCS_UA = new HashMap<>();
    private static final Map<String, PortDoc> DOCS_EN = new HashMap<>();
    private static final Map<String, PortDoc> DOCS_RU = new HashMap<>();

    private static void regIn(String nodeType, String port,
        String nameUA, String typeUA, String descUA,
        String nameEN, String typeEN, String descEN,
        String nameRU, String typeRU, String descRU) {

        String key = nodeType.toLowerCase() + ":in:" + port.toLowerCase();
        DOCS_UA.put(key, new PortDoc(nameUA, typeUA, descUA));
        DOCS_EN.put(key, new PortDoc(nameEN, typeEN, descEN));
        DOCS_RU.put(key, new PortDoc(nameRU, typeRU, descRU));
    }

    private static void regOut(String nodeType, String port,
        String nameUA, String typeUA, String descUA,
        String nameEN, String typeEN, String descEN,
        String nameRU, String typeRU, String descRU) {

        String key = nodeType.toLowerCase() + ":out:" + port.toLowerCase();
        DOCS_UA.put(key, new PortDoc(nameUA, typeUA, descUA));
        DOCS_EN.put(key, new PortDoc(nameEN, typeEN, descEN));
        DOCS_RU.put(key, new PortDoc(nameRU, typeRU, descRU));
    }

    static {
        regOut("number", "value",
            "Числове значення", "Число (Double)", "Постійне числове значення, налаштоване у властивостях вузла.",
            "Numeric Value", "Number (Double)", "Constant double-precision number configured in node settings.",
            "Числовое значение", "Число (Double)", "Постоянное числовое значение, настроенное в свойствах ноды.");

        regOut("bool", "value",
            "Булеве значення", "Булеве (true / false)", "Постійний логічний стан (істина або хибність).",
            "Boolean Value", "Boolean (true / false)", "Constant boolean truth flag (true or false).",
            "Булево значение", "Булево (true / false)", "Постоянное логическое состояние (истина или ложь).");

        regOut("text", "value",
            "Текстовий рядок", "Текст (String)", "Постійний текстовий рядок, налаштований у властивостях вузла.",
            "Text String", "Text (String)", "Constant text string configured in node settings.",
            "Текстовая строка", "Текст (String)", "Постоянная текстовая строка, настроенная в свойствах ноды.");

        regOut("variable", "value",
            "Значення змінної", "Будь-який тип", "Зчитує збережене значення глобальної змінної з пам'яті комп'ютера.",
            "Variable Value", "Any Type", "Reads current stored variable value from computer memory.",
            "Значение переменной", "Любой тип", "Считывает сохраненное значение глобальной переменной из памяти компьютера.");

        regIn("set_variable", "value",
            "Нове значення", "Будь-який тип", "Значення, яке буде записано у глобальну змінну.",
            "New Value", "Any Type", "Value to be written into computer memory variable.",
            "Новое значение", "Любой тип", "Значение, которое будет записано в глобальную переменную.");

        regIn("set_variable", "event",
            "Сигнал запису (Event)", "Булеве / Імпульс", "При переході в true записує нове значення у змінну.",
            "Write Trigger (Event)", "Boolean / Pulse", "On rising edge (true), commits new value into variable.",
            "Сигнал записи (Event)", "Булево / Импульс", "При переходе в true записывает новое значение в переменную.");

        regIn("get_list", "key",
            "Ключ або індекс", "Текст / Число", "Індекс елемента або ключ у списку чи словнику.",
            "Key or Index", "Text / Number", "Element index or key in list or map.",
            "Ключ или индекс", "Текст / Число", "Индекс элемента или ключ в списке или словаре.");

        regOut("get_list", "value",
            "Елемент списку", "Будь-який тип", "Значення елемента, знайдене за вказаним ключем або індексом.",
            "List Element", "Any Type", "Value retrieved from list at specified key or index.",
            "Элемент списка", "Любой тип", "Значение элемента, найденное по указанному ключу или индексу.");

        regIn("set_list", "key",
            "Ключ або індекс", "Текст / Число", "Індекс чи ключ у списку для запису або оновлення.",
            "Key or Index", "Text / Number", "Index or key in list to insert or update.",
            "Ключ или индекс", "Текст / Число", "Индекс или ключ в списке для записи или обновления.");

        regIn("set_list", "value",
            "Значення елемента", "Будь-який тип", "Дані, що будуть збережені у списку за вказаним ключем.",
            "Element Value", "Any Type", "Data payload to store at specified key in list.",
            "Значение элемента", "Любой тип", "Данные, которые будут сохранены в списке по указанному ключу.");

        regIn("set_list", "event",
            "Сигнал запису (Event)", "Булеве / Імпульс", "При значенні true записує або оновлює елемент у списку.",
            "Write Trigger (Event)", "Boolean / Pulse", "On true pulse, writes or updates element in list.",
            "Сигнал записи (Event)", "Булево / Импульс", "При значении true записывает или обновляет элемент в списке.");

        regIn("equal", "a",
            "Значення A", "Будь-який тип", "Перший операнд для перевірки на рівність.",
            "Operand A", "Any Type", "First operand to test for equality.",
            "Значение A", "Любой тип", "Первый операнд для проверки на равенство.");

        regIn("equal", "b",
            "Значення B", "Будь-який тип", "Другий операнд для перевірки на рівність.",
            "Operand B", "Any Type", "Second operand to test for equality.",
            "Значение B", "Любой тип", "Второй операнд для проверки на равенство.");

        regOut("equal", "result",
            "Результат (A == B)", "Булеве (true / false)", "true якщо значення A та B рівні між собою.",
            "Result (A == B)", "Boolean (true / false)", "true if values A and B are equal.",
            "Результат (A == B)", "Булево (true / false)", "true если значения A и B равны между собой.");

        regIn("not_equal", "a",
            "Значення A", "Будь-який тип", "Перший операнд для порівняння.",
            "Operand A", "Any Type", "First operand to compare.",
            "Значение A", "Любой тип", "Первый операнд для сравнения.");

        regIn("not_equal", "b",
            "Значення B", "Будь-який тип", "Другий операнд для порівняння.",
            "Operand B", "Any Type", "Second operand to compare.",
            "Значение B", "Любой тип", "Второй операнд для сравнения.");

        regOut("not_equal", "result",
            "Результат (A != B)", "Булеве (true / false)", "true якщо значення A та B різні.",
            "Result (A != B)", "Boolean (true / false)", "true if values A and B are not equal.",
            "Результат (A != B)", "Булево (true / false)", "true если значения A и B различаются.");

        regIn("greater_than", "a",
            "Значення A", "Число (Double)", "Перше число (лівий операнд).",
            "Value A", "Number (Double)", "First number (left operand).",
            "Значение A", "Число (Double)", "Первое число (левый операнд).");

        regIn("greater_than", "b",
            "Значення B", "Число (Double)", "Друге число (правий операнд).",
            "Value B", "Number (Double)", "Second number (right operand).",
            "Значение B", "Число (Double)", "Второе число (правый операнд).");

        regOut("greater_than", "result",
            "Результат (A > B)", "Булеве (true / false)", "true якщо число A строго більше за B.",
            "Result (A > B)", "Boolean (true / false)", "true if number A is strictly greater than B.",
            "Результат (A > B)", "Булево (true / false)", "true если число A строго больше B.");

        regIn("less_than", "a",
            "Значення A", "Число (Double)", "Перше число (лівий операнд).",
            "Value A", "Number (Double)", "First number (left operand).",
            "Значение A", "Число (Double)", "Первое число (левый операнд).");

        regIn("less_than", "b",
            "Значення B", "Число (Double)", "Друге число (правий операнд).",
            "Value B", "Number (Double)", "Second number (right operand).",
            "Значение B", "Число (Double)", "Второе число (правый операнд).");

        regOut("less_than", "result",
            "Результат (A < B)", "Булеве (true / false)", "true якщо число A строго менше за B.",
            "Result (A < B)", "Boolean (true / false)", "true if number A is strictly less than B.",
            "Результат (A < B)", "Булево (true / false)", "true если число A строго меньше B.");

        regIn("and", "a",
            "Логічне A", "Булеве (true / false)", "Перший логічний сигнал.",
            "Condition A", "Boolean (true / false)", "First logical condition.",
            "Логическое A", "Булево (true / false)", "Первый логический сигнал.");

        regIn("and", "b",
            "Логічне B", "Булеве (true / false)", "Другий логічний сигнал.",
            "Condition B", "Boolean (true / false)", "Second logical condition.",
            "Логическое B", "Булево (true / false)", "Второй логический сигнал.");

        regOut("and", "result",
            "Результат (A AND B)", "Булеве (true / false)", "true тільки якщо обидва сигнали A і B є істинними.",
            "Result (A AND B)", "Boolean (true / false)", "true only if both conditions A and B are true.",
            "Результат (A AND B)", "Булево (true / false)", "true только если оба сигнала A и B истинны.");

        regIn("or", "a",
            "Логічне A", "Булеве (true / false)", "Перший логічний сигнал.",
            "Condition A", "Boolean (true / false)", "First logical condition.",
            "Логическое A", "Булево (true / false)", "Первый логический сигнал.");

        regIn("or", "b",
            "Логічне B", "Булеве (true / false)", "Другий логічний сигнал.",
            "Condition B", "Boolean (true / false)", "Second logical condition.",
            "Логическое B", "Булево (true / false)", "Второй логический сигнал.");

        regOut("or", "result",
            "Результат (A OR B)", "Булеве (true / false)", "true якщо хоча б один із сигналів A або B є істинним.",
            "Result (A OR B)", "Boolean (true / false)", "true if either condition A or B is true.",
            "Результат (A OR B)", "Булево (true / false)", "true если хотя бы один из сигналов A или B истинен.");

        regIn("not", "value",
            "Логічний сигнал", "Булеве (true / false)", "Вхідний логічний сигнал для інверсії.",
            "Input Signal", "Boolean (true / false)", "Input logical signal to invert.",
            "Логический сигнал", "Булево (true / false)", "Входной логический сигнал для инверсии.");

        regOut("not", "result",
            "Інверсія (NOT)", "Булеве (true / false)", "Інвертований логічний стан (true -> false, false -> true).",
            "Inverted Result", "Boolean (true / false)", "Inverted boolean state (true -> false, false -> true).",
            "Инверсия (NOT)", "Булево (true / false)", "Инвертированное логическое состояние (true -> false, false -> true).");

        regIn("if", "condition",
            "Логічна умова", "Булеве (true / false)", "Керуюча умова: при true видає true_val, при false — false_val.",
            "Condition", "Boolean (true / false)", "Branch condition: passes true_val on true, false_val on false.",
            "Логическое условие", "Булево (true / false)", "Управляющее условие: при true выдает true_val, при false — false_val.");

        regIn("if", "true_val",
            "Значення при TRUE", "Будь-який тип", "Значення, що передається на вихід при істинній умові.",
            "Value if True", "Any Type", "Value routed to output when condition is true.",
            "Значение при TRUE", "Любой тип", "Значение, передаваемое на выход при истинном условии.");

        regIn("if", "false_val",
            "Значення при FALSE", "Будь-який тип", "Значення, що передається на вихід при хибній умові.",
            "Value if False", "Any Type", "Value routed to output when condition is false.",
            "Значение при FALSE", "Любой тип", "Значение, передаваемое на выход при ложном условии.");

        regOut("if", "result",
            "Обране значення", "Будь-який тип", "Значення, обране відповідно до перевірки умови.",
            "Selected Value", "Any Type", "Value selected based on condition evaluation.",
            "Выбранное значение", "Любой тип", "Значение, выбранное в соответствии с проверкой условия.");

        regIn("add", "a",
            "Доданок A", "Число (Double)", "Перше число для додавання.",
            "Operand A", "Number (Double)", "First number to add.",
            "Слагаемое A", "Число (Double)", "Первое число для сложения.");

        regIn("add", "b",
            "Доданок B", "Число (Double)", "Друге число для додавання.",
            "Operand B", "Number (Double)", "Second number to add.",
            "Слагаемое B", "Число (Double)", "Второе число для сложения.");

        regOut("add", "result",
            "Сума (A + B)", "Число (Double)", "Арифметична сума чисел A та B.",
            "Sum (A + B)", "Number (Double)", "Arithmetic sum of numbers A and B.",
            "Сумма (A + B)", "Число (Double)", "Арифметическая сумма чисел A и B.");

        regIn("subtract", "a",
            "Зменшуване A", "Число (Double)", "Число, від якого віднімають.",
            "Operand A", "Number (Double)", "Minuend number to subtract from.",
            "Уменьшаемое A", "Число (Double)", "Число, из которого вычитают.");

        regIn("subtract", "b",
            "Від'ємник B", "Число (Double)", "Число, яке віднімають.",
            "Operand B", "Number (Double)", "Subtrahend number being subtracted.",
            "Вычитаемое B", "Число (Double)", "Число, которое вычитают.");

        regOut("subtract", "result",
            "Різниця (A - B)", "Число (Double)", "Результат віднімання числа B від A.",
            "Difference (A - B)", "Number (Double)", "Result of subtracting B from A.",
            "Разность (A - B)", "Число (Double)", "Результат вычитания числа B из A.");

        regIn("multiply", "a",
            "Множник A", "Число (Double)", "Перший числовий множник.",
            "Factor A", "Number (Double)", "First multiplier factor.",
            "Множитель A", "Число (Double)", "Первый числовой множитель.");

        regIn("multiply", "b",
            "Множник B", "Число (Double)", "Другий числовий множник.",
            "Factor B", "Number (Double)", "Second multiplier factor.",
            "Множитель B", "Число (Double)", "Второй числовой множитель.");

        regOut("multiply", "result",
            "Добуток (A × B)", "Число (Double)", "Результат множення чисел A та B.",
            "Product (A × B)", "Number (Double)", "Result of multiplying A by B.",
            "Произведение (A × B)", "Число (Double)", "Результат умножения чисел A и B.");

        regIn("divide", "a",
            "Ділене A", "Число (Double)", "Число, яке ділять.",
            "Dividend A", "Number (Double)", "Dividend number being divided.",
            "Делимое A", "Число (Double)", "Число, которое делят.");

        regIn("divide", "b",
            "Дільник B", "Число (Double)", "Число, на яке ділять (при 0 видає 0).",
            "Divisor B", "Number (Double)", "Divisor number (returns 0 if divisor is 0).",
            "Делитель B", "Число (Double)", "Число, на которое делят (при 0 выдает 0).");

        regOut("divide", "result",
            "Частка (A ÷ B)", "Число (Double)", "Результат арифметичного ділення A на B.",
            "Quotient (A ÷ B)", "Number (Double)", "Result of arithmetic division of A by B.",
            "Частное (A ÷ B)", "Число (Double)", "Результат арифметического деления A на B.");

        regIn("floor", "number",
            "Число", "Число (Double)", "Вхідне число з рухомою комою.",
            "Input Number", "Number (Double)", "Input floating-point number.",
            "Число", "Число (Double)", "Входное число с плавающей запятой.");

        regOut("floor", "result",
            "Округлене число", "Число (Long/Double)", "Найбільше ціле число, менше або рівне за вхідне (Math.floor).",
            "Floored Result", "Number (Long/Double)", "Largest integer less than or equal to input (Math.floor).",
            "Округленное число", "Число (Long/Double)", "Наибольшее целое число, меньшее или равное входному (Math.floor).");

        regIn("sqrt", "number",
            "Число", "Число (Double)", "Невід'ємне число для добування кореня.",
            "Input Number", "Number (Double)", "Non-negative number to extract square root from.",
            "Число", "Число (Double)", "Неотрицательное число для извлечения корня.");

        regOut("sqrt", "result",
            "Квадратний корінь", "Число (Double)", "Квадратний корінь числа (√x).",
            "Square Root", "Number (Double)", "Square root of input number (√x).",
            "Квадратный корень", "Число (Double)", "Квадратный корень числа (√x).");

        regIn("square", "number",
            "Число", "Число (Double)", "Вхідне число для піднесення до квадрата.",
            "Input Number", "Number (Double)", "Input number to square.",
            "Число", "Число (Double)", "Входное число для возведения в квадрат.");

        regOut("square", "result",
            "Квадрат числа", "Число (Double)", "Результат піднесення до квадрата (x²).",
            "Squared Result", "Number (Double)", "Result of squaring input number (x²).",
            "Квадрат числа", "Число (Double)", "Результат возведения числа в квадрат (x²).");

        regIn("abs", "number",
            "Число", "Число (Double)", "Вхідне число будь-якого знака.",
            "Input Number", "Number (Double)", "Input signed number.",
            "Число", "Число (Double)", "Входное число любого знака.");

        regOut("abs", "result",
            "Модуль (|x|)", "Число (Double)", "Абсолютне невід'ємне значення числа.",
            "Absolute Value", "Number (Double)", "Non-negative absolute value of number (|x|).",
            "Модуль (|x|)", "Число (Double)", "Абсолютное неотрицательное значение числа (|x|).");

        regIn("invert", "number",
            "Число", "Число (Double)", "Вхідне число для зміни знака.",
            "Input Number", "Number (Double)", "Input number to negate.",
            "Число", "Число (Double)", "Входное число для изменения знака.");

        regOut("invert", "result",
            "Інвертоване число", "Число (Double)", "Число з протилежним математичним знаком (-x).",
            "Negated Result", "Number (Double)", "Number with negated mathematical sign (-x).",
            "Инвертированное число", "Число (Double)", "Число с противоположным математическим знаком (-x).");

        regIn("random", "min",
            "Мінімум", "Число (Double)", "Мінімальна межа випадкового діапазону.",
            "Minimum", "Number (Double)", "Minimum bound of random range.",
            "Минимум", "Число (Double)", "Минимальная граница случайного диапазона.");

        regIn("random", "max",
            "Максимум", "Число (Double)", "Максимальна межа випадкового діапазону.",
            "Maximum", "Number (Double)", "Maximum bound of random range.",
            "Максимум", "Число (Double)", "Максимальная граница случайного диапазона.");

        regOut("random", "result",
            "Випадкове число", "Число (Double)", "Псевдовипадкове число між мінімумом та максимумом.",
            "Random Number", "Number (Double)", "Pseudorandom number between min and max.",
            "Случайное число", "Число (Double)", "Псевдослучайное число между минимумом и максимумом.");

        regIn("sin", "number",
            "Кут у градусах", "Число (Кут °)", "Кут у градусах (0° .. 360°).",
            "Angle (Degrees)", "Number (Angle °)", "Angle in degrees (0° .. 360°).",
            "Угол в градусах", "Число (Угол °)", "Угол в градусах (0° .. 360°).");

        regOut("sin", "result",
            "Синус (sin)", "Число (-1.0 .. 1.0)", "Тригонометричний синус заданого кута.",
            "Sine (sin)", "Number (-1.0 .. 1.0)", "Trigonometric sine of commanded angle.",
            "Синус (sin)", "Число (-1.0 .. 1.0)", "Тригонометрический синус заданного угла.");

        regIn("cos", "number",
            "Кут у градусах", "Число (Кут °)", "Кут у градусах (0° .. 360°).",
            "Angle (Degrees)", "Number (Angle °)", "Angle in degrees (0° .. 360°).",
            "Угол в градусах", "Число (Угол °)", "Угол в градусах (0° .. 360°).");

        regOut("cos", "result",
            "Косинус (cos)", "Число (-1.0 .. 1.0)", "Тригонометричний косинус заданого кута.",
            "Cosine (cos)", "Number (-1.0 .. 1.0)", "Trigonometric cosine of commanded angle.",
            "Косинус (cos)", "Число (-1.0 .. 1.0)", "Тригонометрический косинус заданного угла.");

        regIn("tan", "number",
            "Кут у градусах", "Число (Кут °)", "Кут у градусах.",
            "Angle (Degrees)", "Number (Angle °)", "Angle in degrees.",
            "Угол в градусах", "Число (Угол °)", "Угол в градусах.");

        regOut("tan", "result",
            "Тангенс (tan)", "Число (Double)", "Тригонометричний тангенс заданого кута.",
            "Tangent (tan)", "Number (Double)", "Trigonometric tangent of commanded angle.",
            "Тангенс (tan)", "Число (Double)", "Тригонометрический тангенс заданного угла.");

        regIn("ctg", "number",
            "Кут у градусах", "Число (Кут °)", "Кут у градусах.",
            "Angle (Degrees)", "Number (Angle °)", "Angle in degrees.",
            "Угол в градусах", "Число (Угол °)", "Угол в градусах.");

        regOut("ctg", "result",
            "Котангенс (ctg)", "Число (Double)", "Тригонометричний котангенс (1 / tan) заданого кута.",
            "Cotangent (ctg)", "Number (Double)", "Trigonometric cotangent (1 / tan) of commanded angle.",
            "Котангенс (ctg)", "Число (Double)", "Тригонометрический котангенс (1 / tan) заданного угла.");

        regIn("atan2", "y",
            "Катет Y", "Число (Double)", "Вертикальна складова вектора або перепад висоти Y.",
            "Vector Y", "Number (Double)", "Vertical Y component of directional vector.",
            "Катет Y", "Число (Double)", "Вертикальная составляющая вектора или перепад высоты Y.");

        regIn("atan2", "x",
            "Катет X", "Число (Double)", "Горизонтальна складова вектора X.",
            "Vector X", "Number (Double)", "Horizontal X component of directional vector.",
            "Катет X", "Число (Double)", "Горизонтальная составляющая вектора X.");

        regOut("atan2", "result",
            "Кут у градусах", "Число (-180° .. 180°)", "Кут вектора у градусах (Math.toDegrees(atan2(y, x))).",
            "Angle (Degrees)", "Number (-180° .. 180°)", "Angle in degrees from vector components.",
            "Угол в градусах", "Число (-180° .. 180°)", "Угол вектора в градусах (Math.toDegrees(atan2(y, x))).");

        regIn("degree_vector", "a",
            "Кут A", "Число (Кут °)", "Початковий базовий кут у градусах.",
            "Base Angle A", "Number (Angle °)", "Initial reference angle in degrees.",
            "Угол A", "Число (Угол °)", "Начальный базовый угол в градусах.");

        regIn("degree_vector", "b",
            "Кут B", "Число (Кут °)", "Цільовий кут у градусах.",
            "Target Angle B", "Number (Angle °)", "Target heading angle in degrees.",
            "Угол B", "Число (Угол °)", "Целевой угол в градусах.");

        regOut("degree_vector", "result",
            "Кутова різниця", "Число (-180° .. 180°)", "Найкоротша кутова різниця між кутами B та A з приведенням до -180°..180°.",
            "Angle Difference", "Number (-180° .. 180°)", "Shortest angular delta between angles B and A wrapped to -180°..180°.",
            "Угловая разность", "Число (-180° .. 180°)", "Кратчайшая угловая разница между углами B и A с приведением к -180°..180°.");

        regIn("pos_to_rot", "x",
            "Початковий X", "Число (Координата)", "Координата X вихідної точки спостереження.",
            "Origin X", "Number (Coordinate)", "Origin source X coordinate.",
            "Исходный X", "Число (Координата)", "Координата X исходной точки наблюдения.");

        regIn("pos_to_rot", "y",
            "Початковий Y", "Число (Координата)", "Координата Y вихідної точки спостереження.",
            "Origin Y", "Number (Coordinate)", "Origin source Y elevation coordinate.",
            "Исходный Y", "Число (Координата)", "Координата Y исходной точки наблюдения.");

        regIn("pos_to_rot", "z",
            "Початковий Z", "Число (Координата)", "Координата Z вихідної точки спостереження.",
            "Origin Z", "Number (Coordinate)", "Origin source Z coordinate.",
            "Исходный Z", "Число (Координата)", "Координата Z исходной точки наблюдения.");

        regIn("pos_to_rot", "x_end",
            "Цільовий X", "Число (Координата)", "Координата X цільової точки.",
            "Target X", "Number (Coordinate)", "Target destination X coordinate.",
            "Целевой X", "Число (Координата)", "Координата X целевой точки.");

        regIn("pos_to_rot", "y_end",
            "Цільовий Y", "Число (Координата)", "Координата Y цільової точки.",
            "Target Y", "Number (Coordinate)", "Target destination Y elevation coordinate.",
            "Целевой Y", "Число (Координата)", "Координата Y целевой точки.");

        regIn("pos_to_rot", "z_end",
            "Цільовий Z", "Число (Координата)", "Координата Z цільової точки.",
            "Target Z", "Number (Coordinate)", "Target destination Z coordinate.",
            "Целевой Z", "Число (Координата)", "Координата Z целевой точки.");

        regOut("pos_to_rot", "yaw",
            "Кут повороту (Yaw)", "Число (-180° .. 180°)", "Компасний курс на ціль: 0° = північ (-Z), 90° = схід (+X), 180° = південь (+Z), -90° = захід (-X).",
            "Azimuth Yaw", "Number (-180° .. 180°)", "Compass heading to target: 0° = North (-Z), 90° = East (+X), 180° = South (+Z), -90° = West (-X).",
            "Угол поворота (Yaw)", "Число (-180° .. 180°)", "Компасный курс на цель: 0° = север (-Z), 90° = восток (+X), 180° = юг (+Z), -90° = запад (-X).");

        regOut("pos_to_rot", "pitch",
            "Кут нахилу (Pitch)", "Число (-90° .. 90°)", "Кут піднесення на ціль: + = ціль вище, - = нижче, 0° = горизонт.",
            "Elevation Pitch", "Number (-90° .. 90°)", "Elevation to target: + = target above, - = below, 0° = horizon.",
            "Угол наклона (Pitch)", "Число (-90° .. 90°)", "Угол возвышения на цель: + = цель выше, - = ниже, 0° = горизонт.");

        regIn("rot_to_pos", "yaw",
            "Кут повороту (Yaw)", "Число (Кут °)", "Компасний курс: 0° = північ (-Z), 90° = схід (+X), 180° = південь, -90° = захід.",
            "Heading Yaw", "Number (Angle °)", "Compass heading: 0° = North (-Z), 90° = East (+X), 180° = South, -90° = West.",
            "Угол поворота (Yaw)", "Число (Угол °)", "Компасный курс: 0° = север (-Z), 90° = восток (+X), 180° = юг, -90° = запад.");

        regIn("rot_to_pos", "pitch",
            "Кут нахилу (Pitch)", "Число (Кут °)", "Кут піднесення: + = вгору, - = вниз, 0° = горизонт.",
            "Elevation Pitch", "Number (Angle °)", "Elevation: + = up, - = down, 0° = horizon.",
            "Угол наклона (Pitch)", "Число (Угол °)", "Угол возвышения: + = вверх, - = вниз, 0° = горизонт.");

        regIn("rot_to_pos", "distance",
            "Дистанція", "Число (Блоки)", "Відстань зміщення вперед у блоках.",
            "Distance", "Number (Blocks)", "Forward projection distance in blocks.",
            "Дистанция", "Число (Блоки)", "Расстояние смещения вперед в блоках.");

        regIn("rot_to_pos", "x",
            "Базовий X", "Число (Координата)", "Координата X початкової точки.",
            "Base X", "Number (Coordinate)", "Origin baseline X coordinate.",
            "Базовый X", "Число (Координата)", "Координата X начальной точки.");

        regIn("rot_to_pos", "y",
            "Базовий Y", "Число (Координата)", "Координата Y початкової точки.",
            "Base Y", "Number (Coordinate)", "Origin baseline Y coordinate.",
            "Базовый Y", "Число (Координата)", "Координата Y начальной точки.");

        regIn("rot_to_pos", "z",
            "Базовий Z", "Число (Координата)", "Координата Z початкової точки.",
            "Base Z", "Number (Coordinate)", "Origin baseline Z coordinate.",
            "Базовый Z", "Число (Координата)", "Координата Z начальной точки.");

        regOut("rot_to_pos", "x_out",
            "Розрахований X", "Число (Координата)", "Розрахована кінцева координата X спроєктованої точки.",
            "Projected X", "Number (Coordinate)", "Calculated X coordinate of projected point.",
            "Рассчитанный X", "Число (Координата)", "Рассчитанная конечная координата X спроецированной точки.");

        regOut("rot_to_pos", "y_out",
            "Розрахований Y", "Число (Координата)", "Розрахована кінцева координата Y спроєктованої точки.",
            "Projected Y", "Number (Coordinate)", "Calculated Y coordinate of projected point.",
            "Рассчитанный Y", "Число (Координата)", "Рассчитанная конечная координата Y спроецированной точки.");

        regOut("rot_to_pos", "z_out",
            "Розрахований Z", "Число (Координата)", "Розрахована кінцева координата Z спроєктованої точки.",
            "Projected Z", "Number (Coordinate)", "Calculated Z coordinate of projected point.",
            "Рассчитанный Z", "Число (Координата)", "Рассчитанная конечная координата Z спроецированной точки.");

        regIn("distance", "x1",
            "Точка 1 X", "Число (Координата)", "Координата X першої точки.",
            "Point 1 X", "Number (Coordinate)", "First point X coordinate.",
            "Точка 1 X", "Число (Координата)", "Координата X первой точки.");

        regIn("distance", "y1",
            "Точка 1 Y", "Число (Координата)", "Координата Y першої точки.",
            "Point 1 Y", "Number (Coordinate)", "First point Y coordinate.",
            "Точка 1 Y", "Число (Координата)", "Координата Y первой точки.");

        regIn("distance", "z1",
            "Точка 1 Z", "Число (Координата)", "Координата Z першої точки.",
            "Point 1 Z", "Number (Coordinate)", "First point Z coordinate.",
            "Точка 1 Z", "Число (Координата)", "Координата Z первой точки.");

        regIn("distance", "x2",
            "Точка 2 X", "Число (Координата)", "Координата X другої точки.",
            "Point 2 X", "Number (Coordinate)", "Second point X coordinate.",
            "Точка 2 X", "Число (Координата)", "Координата X второй точки.");

        regIn("distance", "y2",
            "Точка 2 Y", "Число (Координата)", "Координата Y другої точки.",
            "Point 2 Y", "Number (Coordinate)", "Second point Y coordinate.",
            "Точка 2 Y", "Число (Координата)", "Координата Y второй точки.");

        regIn("distance", "z2",
            "Точка 2 Z", "Число (Координата)", "Координата Z другої точки.",
            "Point 2 Z", "Number (Coordinate)", "Second point Z coordinate.",
            "Точка 2 Z", "Число (Координата)", "Координата Z второй точки.");

        regOut("distance", "distance",
            "Відстань", "Число (Блоки)", "Пряма просторова евклідова відстань між двома точками.",
            "Distance", "Number (Blocks)", "Direct 3D Euclidean distance between the two points.",
            "Расстояние", "Число (Блоки)", "Прямое пространственное евклидово расстояние между двумя точками.");

        regIn("pid", "target",
            "Ціль (уставка)", "Число", "Значення, яке треба тримати: потрібний кут, висота, швидкість. Помилка = target - current.",
            "Target (setpoint)", "Number", "Value to hold: desired angle, altitude, speed. Error = target - current.",
            "Цель (уставка)", "Число", "Значение, которое нужно держать: нужный угол, высота, скорость. Ошибка = target - current.");

        regIn("pid", "current",
            "Поточне значення", "Число", "Виміряне значення з датчика (гіроскоп, позиція, сервопривід). Якщо не підключено, = 0, тоді в target можна подавати готову помилку.",
            "Current Value", "Number", "Measured value from a sensor (gyroscope, position, servo). Unconnected = 0, so target can carry a ready-made error.",
            "Текущее значение", "Число", "Измеренное значение с датчика (гироскоп, позиция, сервопривод). Если не подключено, = 0, тогда в target можно подавать готовую ошибку.");

        regIn("pid", "kp",
            "Пропорційний Kp", "Число (за замовч. 1)", "Сила реакції на поточну помилку: вихід += Kp × помилка.",
            "Proportional Kp", "Number (default 1)", "Reaction to the current error: output += Kp × error.",
            "Пропорциональный Kp", "Число (по умолч. 1)", "Сила реакции на текущую ошибку: выход += Kp × ошибка.");

        regIn("pid", "ki",
            "Інтегральний Ki", "Число (за замовч. 0)", "Прибирає сталу похибку: накопичує Ki × помилка × секунди. 0 = вимкнено і скинуто.",
            "Integral Ki", "Number (default 0)", "Removes steady offset: accumulates Ki × error × seconds. 0 = off and cleared.",
            "Интегральный Ki", "Число (по умолч. 0)", "Убирает постоянную ошибку: накапливает Ki × ошибка × секунды. 0 = выключено и сброшено.");

        regIn("pid", "kd",
            "Диференційний Kd", "Число (за замовч. 0)", "Гасить розгойдування: Kd × швидкість зміни помилки за секунду.",
            "Derivative Kd", "Number (default 0)", "Damps oscillation: Kd × rate of change of the error per second.",
            "Дифференциальный Kd", "Число (по умолч. 0)", "Гасит раскачку: Kd × скорость изменения ошибки в секунду.");

        regIn("pid", "min",
            "Мінімум виходу", "Число (необов'язково)", "Нижня межа виходу та інтегральної частини (захист від накопичення). Порожньо = без межі.",
            "Output Minimum", "Number (optional)", "Lower bound for the output and the integral part (anti-windup). Empty = no bound.",
            "Минимум выхода", "Число (необязательно)", "Нижняя граница выхода и интегральной части (защита от накопления). Пусто = без границы.");

        regIn("pid", "max",
            "Максимум виходу", "Число (необов'язково)", "Верхня межа виходу та інтегральної частини (захист від накопичення). Порожньо = без межі.",
            "Output Maximum", "Number (optional)", "Upper bound for the output and the integral part (anti-windup). Empty = no bound.",
            "Максимум выхода", "Число (необязательно)", "Верхняя граница выхода и интегральной части (защита от накопления). Пусто = без границы.");

        regIn("pid", "angle",
            "Кутовий режим", "Булеве", "true = помилка загортається в -180°..180°, тож курс 170° → -170° дає 20°, а не -340°. Вмикати для курсу, крену й інших кутів.",
            "Angle Mode", "Boolean", "true = error wraps into -180°..180°, so heading 170° → -170° gives 20°, not -340°. Enable for heading, roll and other angles.",
            "Угловой режим", "Булево", "true = ошибка заворачивается в -180°..180°, поэтому курс 170° → -170° дает 20°, а не -340°. Включать для курса, крена и других углов.");

        regIn("pid", "reset",
            "Скидання", "Булеве", "Поки true: вихід 0, інтегральна частина та попередня помилка очищаються.",
            "Reset", "Boolean", "While true: output is 0, the integral part and previous error are cleared.",
            "Сброс", "Булево", "Пока true: выход 0, интегральная часть и предыдущая ошибка очищаются.");

        regOut("pid", "output",
            "Керуючий сигнал", "Число", "Kp × помилка + інтеграл + Kd × похідна, обмежене min/max. Рахується раз на тік (dt = 0.05 с).",
            "Control Output", "Number", "Kp × error + integral + Kd × derivative, limited by min/max. Updated once per tick (dt = 0.05 s).",
            "Управляющий сигнал", "Число", "Kp × ошибка + интеграл + Kd × производная, ограничено min/max. Считается раз в тик (dt = 0.05 с).");

        regOut("pid", "error",
            "Помилка", "Число", "target - current (у кутовому режимі загорнута в -180°..180°). Зручно для Number Viewer під час налаштування.",
            "Error", "Number", "target - current (wrapped into -180°..180° in angle mode). Handy on a Number Viewer while tuning.",
            "Ошибка", "Число", "target - current (в угловом режиме завернута в -180°..180°). Удобно для Number Viewer при настройке.");

        regIn("text_join", "text1",
            "Перший текст", "Текст (String)", "Початковий фрагмент тексту.",
            "First Text", "Text (String)", "Initial text segment.",
            "Первый текст", "Текст (String)", "Начальный фрагмент текста.");

        regIn("text_join", "text2",
            "Другий текст", "Текст (String)", "Текстовий фрагмент для приєднання.",
            "Second Text", "Text (String)", "Text segment to append.",
            "Второй текст", "Текст (String)", "Текстовый фрагмент для присоединения.");

        regOut("text_join", "value",
            "Об'єднаний текст", "Текст (String)", "Результат злиття рядків (text1 + text2).",
            "Concatenated Text", "Text (String)", "Result of string concatenation (text1 + text2).",
            "Объединенный текст", "Текст (String)", "Результат слияния строк (text1 + text2).");

        regIn("text_split", "text",
            "Вхідний текст", "Текст (String)", "Текстовий рядок для розбиття на частини.",
            "Input Text", "Text (String)", "Source text string to split.",
            "Входной текст", "Текст (String)", "Исходная текстовая строка для разбиения на части.");

        regIn("text_split", "separator",
            "Роздільник", "Текст (String)", "Символ або рядок-роздільник (за замовчуванням пробіл).",
            "Delimiter", "Text (String)", "Delimiter character or substring (defaults to space).",
            "Разделитель", "Текст (String)", "Символ или строка-разделитель (по умолчанию пробел).");

        regIn("text_split", "part_number",
            "Номер частини", "Число (0, 1...)", "Індекс частини після розбиття (починаючи з 0).",
            "Part Index", "Number (0, 1...)", "0-based index of segmented fragment to retrieve.",
            "Номер части", "Число (0, 1...)", "Индекс части после разбиения (начиная с 0).");

        regOut("text_split", "value",
            "Виділена частина", "Текст (String)", "Текстовий фрагмент за вказаним індексом.",
            "Extracted Fragment", "Text (String)", "Text segment retrieved at specified index.",
            "Выделенная часть", "Текст (String)", "Текстовый фрагмент по указанному индексу.");

        regIn("signal", "channel",
            "Радіоканал", "Число (0 .. 255)", "Номер радіоканалу для прослуховування, від 0 до 255. Більше число стає 255, літери ігноруються.",
            "Radio Channel", "Number (0 .. 255)", "Number of the radio channel to listen to, from 0 to 255. A larger number becomes 255, letters are ignored.",
            "Радиоканал", "Число (0 .. 255)", "Номер радиоканала для прослушивания, от 0 до 255. Большее число становится 255, буквы игнорируются.");

        regOut("signal", "value",
            "Отриманий сигнал", "Текст (Повідомлення)", "Останнє повідомлення, прийняте з ефіру на цьому радіоканалі.",
            "Received Signal", "Text (Message)", "Latest packet message received on this radio channel.",
            "Полученный сигнал", "Текст (Сообщение)", "Последнее сообщение, принятое из эфира на этом радиоканале.");

        regIn("antenna_output", "channel",
            "Радіоканал", "Число (0 .. 255)", "Номер каналу для радіопередачі, від 0 до 255. Більше число стає 255, літери ігноруються.",
            "Radio Channel", "Number (0 .. 255)", "Number of the channel to broadcast on, from 0 to 255. A larger number becomes 255, letters are ignored.",
            "Радиоканал", "Число (0 .. 255)", "Номер канала для радиопередачи, от 0 до 255. Большее число становится 255, буквы игнорируются.");

        regIn("antenna_output", "message",
            "Повідомлення", "Текст / Будь-який тип", "Текстові дані для трансляції в радіоефір.",
            "Payload Message", "Text / Any Type", "Data payload or text message broadcast into radio space.",
            "Сообщение", "Текст / Любой тип", "Текстовые данные для трансляции в радиоэфир.");

        regIn("antenna_output", "event",
            "Сигнал передачі (Event)", "Булеве / Імпульс", "При значенні true відправляє повідомлення в радіоефір через антену.",
            "Transmit Trigger (Event)", "Boolean / Pulse", "When true, broadcasts the packet via computer antenna.",
            "Сигнал передачи (Event)", "Булево / Импульс", "При значении true отправляет сообщение в радиоэфир через антенну.");

        regIn("jammer", "start",
            "Початок діапазону", "Число (0 .. 255)", "Перший канал, який глушиться, від 0 до 255.",
            "First Channel", "Number (0 .. 255)", "First channel to jam, from 0 to 255.",
            "Начало диапазона", "Число (0 .. 255)", "Первый канал, который глушится, от 0 до 255.");

        regIn("jammer", "end",
            "Кінець діапазону", "Число (0 .. 255)", "Останній канал, який глушиться, від 0 до 255. Одна глушилка покриває до 25 каналів.",
            "Last Channel", "Number (0 .. 255)", "Last channel to jam, from 0 to 255. One jammer covers up to 25 channels.",
            "Конец диапазона", "Число (0 .. 255)", "Последний канал, который глушится, от 0 до 255. Одна глушилка покрывает до 25 каналов.");

        regIn("jammer", "event",
            "Увімкнення глушіння", "Булеве (true / false)", "При true глушить усі радіосигнали у вказаному діапазоні навколо комп'ютера.",
            "Jamming Enable", "Boolean (true / false)", "When true, blocks all radio traffic in range around computer.",
            "Включение глушения", "Булево (true / false)", "При true глушит все радиосигналы в указанном диапазоне вокруг компьютера.");

        regOut("active_target", "x",
            "Ціль X", "Число (Координата)", "Світова координата X захопленої радаром цілі.",
            "Target X", "Number (Coordinate)", "World X position of locked radar target.",
            "Цель X", "Число (Координата)", "Мировая координата X захваченной радаром цели.");

        regOut("active_target", "y",
            "Ціль Y", "Число (Координата)", "Світова висота Y захопленої радаром цілі.",
            "Target Y", "Number (Coordinate)", "World Y altitude of locked radar target.",
            "Цель Y", "Число (Координата)", "Мировая высота Y захваченной радаром цели.");

        regOut("active_target", "z",
            "Ціль Z", "Число (Координата)", "Світова координата Z захопленої радаром цілі.",
            "Target Z", "Number (Coordinate)", "World Z position of locked radar target.",
            "Цель Z", "Число (Координата)", "Мировая координата Z захваченной радаром цели.");

        regOut("active_target", "name",
            "Ім'я цілі", "Текст (Назва)", "Ім'я або ідентифікатор захопленого радаром об'єкта.",
            "Target Name", "Text (Identifier)", "Name or identifier tag of locked radar target.",
            "Имя цели", "Текст (Название)", "Имя или идентификатор захваченного радаром объекта.");

        regIn("detected_objects", "index",
            "Індекс треку", "Число (0, 1...)", "Номер виявленого об'єкта у списку радіолокаційних контактів.",
            "Track Index", "Number (0, 1...)", "0-based contact track index from radar targets list.",
            "Индекс трека", "Число (0, 1...)", "Номер обнаруженного объекта в списке радиолокационных контактов.");

        regIn("detected_objects", "name",
            "Фільтр за назвою", "Текст (Назва)", "Якщо задано, у списку лишаються тільки контакти з цією назвою (без урахування регістру), і 'index' та 'count' рахуються серед них. Корабель Sable показується під назвою з його таблички Nameplate.",
            "Name Filter", "Text (Name)", "When set, only contacts with this name (case-insensitive) are listed, and 'index' and 'count' refer to them. A Sable ship is listed under the name on its Nameplate.",
            "Фильтр по имени", "Текст (Название)", "Если задан, в списке остаются только контакты с этим именем (без учета регистра), и 'index' и 'count' считаются среди них. Корабль Sable отображается под именем с его таблички Nameplate.");

        regOut("detected_objects", "x",
            "Об'єкт X", "Число (Координата)", "Світова координата X виявленого радаром контакту.",
            "Contact X", "Number (Coordinate)", "World X position of radar contact at index.",
            "Объект X", "Число (Координата)", "Мировая координата X обнаруженного радаром контакта.");

        regOut("detected_objects", "y",
            "Об'єкт Y", "Число (Координата)", "Світова висота Y виявленого радаром контакту.",
            "Contact Y", "Number (Coordinate)", "World Y altitude of radar contact at index.",
            "Объект Y", "Число (Координата)", "Мировая высота Y обнаруженного радаром контакта.");

        regOut("detected_objects", "z",
            "Об'єкт Z", "Число (Координата)", "Світова координата Z виявленого радаром контакту.",
            "Contact Z", "Number (Coordinate)", "World Z position of radar contact at index.",
            "Объект Z", "Число (Координата)", "Мировая координата Z обнаруженного радаром контакта.");

        regOut("detected_objects", "name",
            "Ім'я об'єкта", "Текст (Назва)", "Ім'я або ідентифікатор виявленого контакту.",
            "Contact Name", "Text (Identifier)", "Entity name or identifier of radar contact.",
            "Имя объекта", "Текст (Название)", "Имя или идентификатор обнаруженного контакта.");

        regOut("detected_objects", "count",
            "Кількість контактів", "Число (Кількість)", "Загальна кількість цілей, виявлених контролером радара.",
            "Total Count", "Number (Count)", "Total number of targets detected by radar controller.",
            "Количество контактов", "Число (Количество)", "Общее количество целей, обнаруженных контроллером радара.");

        regIn("custom_target", "x",
            "Ціль X", "Число (Координата)", "Координата X цілі для передачі у контролер радара.",
            "Designated X", "Number (Coordinate)", "Target X coordinate sent to radar controller.",
            "Цель X", "Число (Координата)", "Координата X цели для передачи в контроллер радара.");

        regIn("custom_target", "y",
            "Ціль Y", "Число (Координата)", "Висота Y цілі для передачі у контролер радара.",
            "Designated Y", "Number (Coordinate)", "Target Y elevation sent to radar controller.",
            "Цель Y", "Число (Координата)", "Высота Y цели для передачи в контроллер радара.");

        regIn("custom_target", "z",
            "Ціль Z", "Число (Координата)", "Координата Z цілі для передачі у контролер радара.",
            "Designated Z", "Number (Coordinate)", "Target Z coordinate sent to radar controller.",
            "Цель Z", "Число (Координата)", "Координата Z цели для передачи в контроллер радара.");

        regIn("custom_target", "name",
            "Назва цілі", "Текст (Назва)", "Мітка або назва цілі для відображення в системі наведення.",
            "Target Label", "Text (Identifier)", "Designation label or identifier for the target.",
            "Название цели", "Текст (Название)", "Метка или название цели для отображения в системе наведения.");

        regIn("custom_target", "event",
            "Сигнал запису (Event)", "Булеве / Імпульс", "При значенні true призначає вказану точку новою активною ціллю радара.",
            "Commit Trigger (Event)", "Boolean / Pulse", "When true, assigns designated coordinates as active radar target.",
            "Сигнал записи (Event)", "Булево / Импульс", "При значении true назначает указанную точку новой активной целью радара.");

        regIn("redstone_output", "power",
            "Рівень сигналу", "Число (0 .. 15) / Булеве", "Сила сигналу редстоуну (0..15 або false=0, true=15).",
            "Power Level", "Number (0 .. 15) / Boolean", "Redstone signal strength (0..15 or false=0, true=15).",
            "Уровень сигнала", "Число (0 .. 15) / Булево", "Сила сигнала редстоуна (0..15 или false=0, true=15).");

        regOut("link_input", "value",
            "Рівень редстоуну", "Число (0 .. 15)", "Сила сигналу редстоуну, прийнятого з мережі Create Redstone Link на налаштованих частотах.",
            "Received Power", "Number (0 .. 15)", "Redstone strength received wirelessly from Create Redstone Link network.",
            "Уровень редстоуна", "Число (0 .. 15)", "Сила сигнала редстоуна, принятого из сети Create Redstone Link на настроенных частотах.");

        regIn("link_output", "power",
            "Рівень сигналу", "Число (0 .. 15) / Булеве", "Сила сигналу редстоуну для бездротової передачі через Redstone Link.",
            "Transmit Power", "Number (0 .. 15) / Boolean", "Redstone signal level transmitted wirelessly into Redstone Link network.",
            "Уровень сигнала", "Число (0 .. 15) / Булево", "Сила сигнала редстоуна для беспроводной передачи через Redstone Link.");

        regOut("gyroscope", "yaw",
            "Кут курсу (Yaw)", "Число (-180° .. 180°)", "Компасний курс стрілки гіроскопа (носа): 0° = північ, 90° = схід, 180° = південь, -90° = захід. Як yaw у Pos to Rot.",
            "Heading Yaw", "Number (-180° .. 180°)", "Compass heading of the gyroscope arrow (nose): 0° = North, 90° = East, 180° = South, -90° = West. Same as Pos to Rot yaw.",
            "Угол курса (Yaw)", "Число (-180° .. 180°)", "Компасный курс стрелки гироскопа (носа): 0° = север, 90° = восток, 180° = юг, -90° = запад. Как yaw в Pos to Rot.");

        regOut("gyroscope", "pitch",
            "Тангаж (Pitch)", "Число (-180° .. 180°)", "Тангаж носа (стрілки): + = ніс угору, - = ніс униз, 0° = горизонт. У мертвій петлі йде далі: 90° = ніс угору, 180° = догори дриґом, -90° = ніс униз.",
            "Pitch", "Number (-180° .. 180°)", "Nose (arrow) pitch: + = nose up, - = nose down, 0° = level. It keeps counting through a loop: 90° = nose up, 180° = upside down, -90° = nose down.",
            "Тангаж (Pitch)", "Число (-180° .. 180°)", "Тангаж носа (стрелки): + = нос вверх, - = нос вниз, 0° = горизонт. В мёртвой петле идёт дальше: 90° = нос вверх, 180° = вверх ногами, -90° = нос вниз.");

        regOut("gyroscope", "roll",
            "Крен (Roll)", "Число (-180° .. 180°)", "Крен навколо стрілки: + = праве крило вниз, - = ліве крило вниз, ±180° = догори дриґом.",
            "Roll", "Number (-180° .. 180°)", "Bank around the arrow: + = right wing down, - = left wing down, ±180° = upside down.",
            "Крен (Roll)", "Число (-180° .. 180°)", "Крен вокруг стрелки: + = правое крыло вниз, - = левое крыло вниз, ±180° = вверх ногами.");

        regOut("gyroscope", "pitch_x",
            "Нахил Pitch X", "Число (Кут °)", "Стара назва порту Pitch (зберігається для старих схем).",
            "Pitch X Angle", "Number (Angle °)", "Legacy name of the Pitch port (kept for old schemes).",
            "Наклон Pitch X", "Число (Угол °)", "Старое имя порта Pitch (сохранено для старых схем).");

        regOut("gyroscope", "pitch_z",
            "Нахил Pitch Z", "Число (Кут °)", "Стара назва порту Roll (зберігається для старих схем).",
            "Pitch Z Angle", "Number (Angle °)", "Legacy name of the Roll port (kept for old schemes).",
            "Наклон Pitch Z", "Число (Угол °)", "Старое имя порта Roll (сохранено для старых схем).");

        regOut("gyroscope_position", "x",
            "Координата X", "Число (Координата)", "Реальна просторова координата X сенсора гіроскопа у світі.",
            "Position X", "Number (Coordinate)", "Current actual world X coordinate of gyroscope module.",
            "Координата X", "Число (Координата)", "Реальная пространственная координата X сенсора гироскопа в мире.");

        regOut("gyroscope_position", "y",
            "Висота Y", "Число (Координата)", "Реальна просторова висота Y сенсора гіроскопа у світі.",
            "Altitude Y", "Number (Coordinate)", "Current actual world Y altitude coordinate of gyroscope module.",
            "Высота Y", "Число (Координата)", "Реальная пространственная высота Y сенсора гироскопа в мире.");

        regOut("gyroscope_position", "z",
            "Координата Z", "Число (Координата)", "Реальна просторова координата Z сенсора гіроскопа у світі.",
            "Position Z", "Number (Coordinate)", "Current actual world Z coordinate of gyroscope module.",
            "Координата Z", "Число (Координата)", "Реальная пространственная координата Z сенсора гироскопа в мире.");

        regIn("gyroscope_target", "x",
            "Ціль X", "Число (Координата)", "Світова координата X цілі.",
            "Target X", "Number (Coordinate)", "World X coordinate of the target.",
            "Цель X", "Число (Координата)", "Мировая координата X цели.");

        regIn("gyroscope_target", "y",
            "Ціль Y", "Число (Координата)", "Світова висота Y цілі.",
            "Target Y", "Number (Coordinate)", "World Y altitude of the target.",
            "Цель Y", "Число (Координата)", "Мировая высота Y цели.");

        regIn("gyroscope_target", "z",
            "Ціль Z", "Число (Координата)", "Світова координата Z цілі.",
            "Target Z", "Number (Coordinate)", "World Z coordinate of the target.",
            "Цель Z", "Число (Координата)", "Мировая координата Z цели.");

        regOut("gyroscope_target", "yaw",
            "Відхилення вбік (Yaw)", "Число (-180° .. 180°)", "Кут цілі вліво/вправо від носа в площині крил: + = ціль праворуч, - = ліворуч, 0° = прямо по курсу, 180° = позаду.",
            "Side Offset (Yaw)", "Number (-180° .. 180°)", "Target angle left/right of the nose in the wing plane: + = target on the right, - = on the left, 0° = dead ahead, 180° = behind.",
            "Отклонение вбок (Yaw)", "Число (-180° .. 180°)", "Угол цели влево/вправо от носа в плоскости крыльев: + = цель справа, - = слева, 0° = прямо по курсу, 180° = сзади.");

        regOut("gyroscope_target", "pitch",
            "Відхилення вгору (Pitch)", "Число (-90° .. 90°)", "Кут цілі над/під площиною крил: + = ціль над носом (тягни ніс угору), - = під носом.",
            "Up Offset (Pitch)", "Number (-90° .. 90°)", "Target angle above/below the wing plane: + = target above the nose (pull up), - = below.",
            "Отклонение вверх (Pitch)", "Число (-90° .. 90°)", "Угол цели над/под плоскостью крыльев: + = цель над носом (тяни нос вверх), - = под носом.");

        regOut("gyroscope_target", "bank",
            "Потрібний крен (Bank)", "Число (-180° .. 180°)", "На скільки накренитися, щоб ціль опинилась «над головою» корпусу: + = крен праворуч, - = ліворуч, 0° = ціль уже вгорі.",
            "Bank to Target", "Number (-180° .. 180°)", "How far to roll so the target ends up overhead of the hull: + = roll right, - = roll left, 0° = target already overhead.",
            "Нужный крен (Bank)", "Число (-180° .. 180°)", "Насколько накрениться, чтобы цель оказалась «над головой» корпуса: + = крен вправо, - = влево, 0° = цель уже наверху.");

        regOut("gyroscope_target", "distance",
            "Відстань", "Число (Блоки)", "Пряма відстань від центру гіроскопа до цілі.",
            "Distance", "Number (Blocks)", "Straight-line distance from the gyroscope center to the target.",
            "Расстояние", "Число (Блоки)", "Прямое расстояние от центра гироскопа до цели.");

        regIn("sound_play", "link",
            "Посилання на аудіо", "Текст (URL)", "Пряме веб-посилання на аудіофайл (MP3/WAV/OGG).",
            "Audio URL", "Text (URL)", "Direct web link pointing to audio stream file (MP3/WAV/OGG).",
            "Ссылка на аудио", "Текст (URL)", "Прямая веб-ссылка на аудиофайл (MP3/WAV/OGG).");

        regIn("sound_play", "volume",
            "Гучність", "Число (0.0 .. 10.0)", "Рівень гучності відтворення (1.0 = 100%).",
            "Volume", "Number (0.0 .. 10.0)", "Playback volume gain multiplier (1.0 = nominal).",
            "Громкость", "Число (0.0 .. 10.0)", "Уровень громкости воспроизведения (1.0 = 100%).");

        regIn("sound_play", "pitch",
            "Висота тону", "Число (0.05 .. 3.0)", "Швидкість та висота звуку (1.0 = нормальна).",
            "Pitch", "Number (0.05 .. 3.0)", "Playback frequency speed and pitch factor (1.0 = normal).",
            "Высота тона", "Число (0.05 .. 3.0)", "Скорость и тональность звука (1.0 = нормальная).");

        regOut("sound_play", "stream",
            "Аудіопотік", "Аудіопотік (JSON)", "Звуковий потік для передачі на ноди audio_play або helmet_audioset.",
            "Audio Stream", "AudioStream (JSON)", "Structured audio stream passed into audio_play or helmet_audioset.",
            "Аудиопоток", "Аудиопоток (JSON)", "Звуковой поток для передачи на ноды audio_play или helmet_audioset.");

        regIn("text_speak", "text",
            "Текст для озвучення", "Текст (Рядок)", "Фраза для синтезу мови (TTS) з автовизначенням мови.",
            "Text to Synthesize", "Text (String)", "Text speech string synthesized by TTS engine with language auto-detect.",
            "Текст для озвучки", "Текст (Строка)", "Фраза для синтеза речи (TTS) с автоопределением языка.");

        regIn("text_speak", "volume",
            "Гучність", "Число (0.0 .. 10.0)", "Рівень гучності синтезатора мови.",
            "Speech Volume", "Number (0.0 .. 10.0)", "TTS voice volume multiplier.",
            "Громкость", "Число (0.0 .. 10.0)", "Уровень громкости синтезатора речи.");

        regIn("text_speak", "pitch",
            "Висота голосу", "Число (0.1 .. 3.0)", "Тональність і швидкість вимови синтезатора.",
            "Voice Pitch", "Number (0.1 .. 3.0)", "TTS voice pitch and cadence rate.",
            "Высота голоса", "Число (0.1 .. 3.0)", "Тональность и скорость произношения синтезатора.");

        regOut("text_speak", "stream",
            "Аудіопотік", "Аудіопотік (JSON)", "Потік синтезованої мови для відтворення через гучномовець або шолом.",
            "Speech Stream", "AudioStream (JSON)", "Synthesized speech stream fed to audio speaker or pilot helmet.",
            "Аудиопоток", "Аудиопоток (JSON)", "Поток синтезированной речи для воспроизведения через громкоговоритель или шлем.");

        regOut("microphone", "stream",
            "Голосовий потік", "Аудіопотік (JSON)", "Захоплений голосовий потік від гравців, що говорять через Simple Voice Chat у радіусі 10 блоків.",
            "Voice Stream", "AudioStream (JSON)", "Captured voice audio from nearby players speaking in Simple Voice Chat (10-block radius).",
            "Голосовой поток", "Аудиопоток (JSON)", "Захваченный голосовой поток от игроков, говорящих через Simple Voice Chat в радиусе 10 блоков.");

        regIn("audio_play", "event",
            "Сигнал відтворення (Event)", "Булеве (true / false)", "При true запускає або утримує відтворення аудіо через гучномовець комп'ютера.",
            "Playback Trigger (Event)", "Boolean (true / false)", "When true, starts or holds audio playback via physical loudspeaker module.",
            "Сигнал воспроизведения (Event)", "Булево (true / false)", "При true запускает или удерживает воспроизведение аудио через громкоговоритель компьютера.");

        regIn("audio_play", "stream",
            "Вхідний аудіопотік", "Аудіопотік (JSON)", "Звуковий потік від sound_play, text_speak або microphone.",
            "Input Stream", "AudioStream (JSON)", "Audio stream source from sound_play, text_speak, or microphone.",
            "Входной аудиопоток", "Аудиопоток (JSON)", "Звуковой поток от sound_play, text_speak или microphone.");

        regIn("audio_play", "loop",
            "Повтор (Loop)", "Булеве (true / false)", "true або не підключено: після кінця звук починається знову, поки Event увімкнено. false: звук грає один раз на кожне вмикання Event (для оголошень і привітань).",
            "Repeat (Loop)", "Boolean (true / false)", "True or unconnected: the sound starts again after it ends while Event stays on. False: it plays once each time Event turns on (for announcements and greetings).",
            "Повтор (Loop)", "Булево (true / false)", "true или не подключено: после конца звук начинается снова, пока Event включён. false: звук играет один раз на каждое включение Event (для объявлений и приветствий).");

        regOut("audio_play", "current_time",
            "Поточний час", "Число (Секунди)", "Поточна позиція відтворення звуку у секундах.",
            "Current Time", "Number (Seconds)", "Current elapsed audio playback position in seconds.",
            "Текущее время", "Число (Секунды)", "Текущая позиция воспроизведения звука в секундах.");

        regOut("audio_play", "end_time",
            "Загальна тривалість", "Число (Секунди)", "Повна тривалість аудіотреку у секундах.",
            "Total Duration", "Number (Seconds)", "Total duration of audio track in seconds.",
            "Общая длительность", "Число (Секунды)", "Полная длительность аудиотрека в секундах.");

        regIn("helmet_audioset", "event",
            "Сигнал відтворення (Event)", "Булеве (true / false)", "При true транслює аудіопотік безпосередньо у навушники шолома пілота.",
            "Playback Trigger (Event)", "Boolean (true / false)", "When true, streams audio directly to linked Pilot Helmet headset.",
            "Сигнал воспроизведения (Event)", "Булево (true / false)", "При true транслирует аудиопоток прямо в наушники шлема пилота.");

        regIn("helmet_audioset", "stream",
            "Вхідний аудіопотік", "Аудіопотік (JSON)", "Звуковий потік від sound_play, text_speak або microphone.",
            "Input Stream", "AudioStream (JSON)", "Audio stream piped into pilot's helmet headset.",
            "Входной аудиопоток", "Аудиопоток (JSON)", "Звуковой поток от sound_play, text_speak или microphone.");

        regIn("helmet_audioset", "loop",
            "Повтор (Loop)", "Булеве (true / false)", "true або не підключено: після кінця звук починається знову, поки Event увімкнено. false: звук грає один раз на кожне вмикання Event (для оголошень і привітань).",
            "Repeat (Loop)", "Boolean (true / false)", "True or unconnected: the sound starts again after it ends while Event stays on. False: it plays once each time Event turns on (for announcements and greetings).",
            "Повтор (Loop)", "Булево (true / false)", "true или не подключено: после конца звук начинается снова, пока Event включён. false: звук играет один раз на каждое включение Event (для объявлений и приветствий).");

        regOut("helmet_audioset", "current_time",
            "Поточний час", "Число (Секунди)", "Поточний час відтворення аудіо у секундах.",
            "Current Time", "Number (Seconds)", "Current audio playback timestamp in seconds.",
            "Текущее время", "Число (Секунды)", "Текущее время воспроизведения аудио в секундах.");

        regOut("helmet_audioset", "end_time",
            "Загальна тривалість", "Число (Секунди)", "Загальна тривалість звуку у секундах.",
            "Total Duration", "Number (Seconds)", "Total length of helmet audio track in seconds.",
            "Общая длительность", "Число (Секунды)", "Общая длительность звука в секундах.");

        regIn("helmet_audio", "event",
            "Сигнал відтворення (Event)", "Булеве (true / false)", "При true транслює аудіопотік безпосередньо у навушники шолома пілота.",
            "Playback Trigger (Event)", "Boolean (true / false)", "When true, streams audio directly to linked Pilot Helmet headset.",
            "Сигнал воспроизведения (Event)", "Булево (true / false)", "При true транслирует аудиопоток прямо в наушники шлема пилота.");

        regIn("helmet_audio", "stream",
            "Вхідний аудіопотік", "Аудіопотік (JSON)", "Звуковий потік від sound_play, text_speak або microphone.",
            "Input Stream", "AudioStream (JSON)", "Audio stream piped into pilot's helmet headset.",
            "Входной аудиопоток", "Аудиопоток (JSON)", "Звуковой поток от sound_play, text_speak или microphone.");

        regIn("helmet_audio", "loop",
            "Повтор (Loop)", "Булеве (true / false)", "true або не підключено: після кінця звук починається знову, поки Event увімкнено. false: звук грає один раз на кожне вмикання Event (для оголошень і привітань).",
            "Repeat (Loop)", "Boolean (true / false)", "True or unconnected: the sound starts again after it ends while Event stays on. False: it plays once each time Event turns on (for announcements and greetings).",
            "Повтор (Loop)", "Булево (true / false)", "true или не подключено: после конца звук начинается снова, пока Event включён. false: звук играет один раз на каждое включение Event (для объявлений и приветствий).");

        regOut("helmet_audio", "current_time",
            "Поточний час", "Число (Секунди)", "Поточний час відтворення аудіо у секундах.",
            "Current Time", "Number (Seconds)", "Current audio playback timestamp in seconds.",
            "Текущее время", "Число (Секунды)", "Текущее время воспроизведения аудио в секундах.");

        regOut("helmet_audio", "end_time",
            "Загальна тривалість", "Число (Секунди)", "Загальна тривалість звуку у секундах.",
            "Total Duration", "Number (Seconds)", "Total length of helmet audio track in seconds.",
            "Общая длительность", "Число (Секунды)", "Общая длительность звука в секундах.");

        regOut("helmet_pos", "x",
            "Пілот X", "Число (Координата)", "Світова координата X гравця у прив'язаному шоломі пілота.",
            "Pilot X", "Number (Coordinate)", "World X position of player wearing linked Pilot Helmet.",
            "Пилот X", "Число (Координата)", "Мировая координата X игрока в привязанном шлеме пилота.");

        regOut("helmet_pos", "y",
            "Пілот Y", "Число (Координата)", "Світова висота Y гравця у прив'язаному шоломі пілота.",
            "Pilot Y", "Number (Coordinate)", "World Y altitude of player wearing linked Pilot Helmet.",
            "Пилот Y", "Число (Координата)", "Мировая высота Y игрока в привязанном шлеме пилота.");

        regOut("helmet_pos", "z",
            "Пілот Z", "Число (Координата)", "Світова координата Z гравця у прив'язаному шоломі пілота.",
            "Pilot Z", "Number (Coordinate)", "World Z position of player wearing linked Pilot Helmet.",
            "Пилот Z", "Число (Координата)", "Мировая координата Z игрока в привязанном шлеме пилота.");

        regOut("helmet_rotation", "pitch",
            "Кут погляду (Pitch)", "Число (-90° .. 90°)", "Кут погляду пілота: + = дивиться вгору, - = вниз, 0° = горизонт.",
            "Look Pitch", "Number (-90° .. 90°)", "Pilot look elevation: + = looking up, - = down, 0° = horizon.",
            "Угол взгляда (Pitch)", "Число (-90° .. 90°)", "Угол взгляда пилота: + = смотрит вверх, - = вниз, 0° = горизонт.");

        regOut("helmet_rotation", "yaw",
            "Кут погляду (Yaw)", "Число (-180° .. 180°)", "Компасний курс погляду: 0° = північ, 90° = схід, 180° = південь, -90° = захід.",
            "Look Yaw", "Number (-180° .. 180°)", "Compass heading of the look direction: 0° = North, 90° = East, 180° = South, -90° = West.",
            "Угол взгляда (Yaw)", "Число (-180° .. 180°)", "Компасный курс взгляда: 0° = север, 90° = восток, 180° = юг, -90° = запад.");

        regIn("helmet_screen", "gizmos",
            "Пакет графіки (Gizmos)", "Gizmos (JSON)", "2D/3D графічні примітиви для відображення на візорі шолома пілота (HUD).",
            "HUD Gizmos", "Gizmos (JSON)", "2D/3D graphics package rendered directly onto Pilot Helmet HUD visor.",
            "Пакет графики (Gizmos)", "Gizmos (JSON)", "2D/3D графические примитивы для отображения на визоре шлема пилота (HUD).");

        regOut("display_link", "value",
            "Текст від Display Link", "Текст (String)", "Текстові дані, прийняті комп'ютером від зовнішнього блоку Create Display Link.",
            "Display Link Text", "Text (String)", "Text string received by computer from external Create Display Link source.",
            "Текст от Display Link", "Текст (String)", "Текстовые данные, принятые компьютером от внешнего блока Create Display Link.");

        regIn("display_board", "text",
            "Текст табло", "Текст (Рядки з \\n)", "Текст для виведення на Create Flap Display Board або лампи Nixie Tubes.",
            "Display Board Text", "Text (Lines with \\n)", "Text lines sent to Create Flap Display Board or Nixie Tubes.",
            "Текст табло", "Текст (Строки с \\n)", "Текст для вывода на Create Flap Display Board или лампы Nixie Tubes.");

        regIn("screen", "gizmos",
            "Пакет графіки (Gizmos)", "Gizmos (JSON)", "2D/3D графічні примітиви для відображення на фізичному блоці Screen.",
            "Screen Gizmos", "Gizmos (JSON)", "2D/3D graphics package drawn on physical Screen block in the world.",
            "Пакет графики (Gizmos)", "Gizmos (JSON)", "2D/3D графические примитивы для отображения на физическом блоке Screen.");

        regIn("camera", "cam",
            "Індекс камери", "Число (0, 1...)", "Індекс або номер підключеної камери Vista чи касети.",
            "Camera Index", "Number (0, 1...)", "Index or channel number of connected Vista Camera or Cassette Reader.",
            "Индекс камеры", "Число (0, 1...)", "Индекс или номер подключенной камеры Vista или кассеты.");

        regIn("camera", "x",
            "Позиція X", "Число (Пікселі)", "Горизонтальна позиція вікна камери на екрані.",
            "Window X", "Number (Pixels)", "Horizontal X coordinate of camera viewport on screen.",
            "Позиция X", "Число (Пиксели)", "Горизонтальная позиция окна камеры на экране.");

        regIn("camera", "y",
            "Позиція Y", "Число (Пікселі)", "Вертикальна позиція вікна камери на екрані.",
            "Window Y", "Number (Pixels)", "Vertical Y coordinate of camera viewport on screen.",
            "Позиция Y", "Число (Пиксели)", "Вертикальная позиция окна камеры на экране.");

        regIn("camera", "w",
            "Ширина", "Число (Пікселі)", "Ширина вікна перегляду камери.",
            "Window Width", "Number (Pixels)", "Pixel width of camera viewport window.",
            "Ширина", "Число (Пиксели)", "Ширина окна просмотра камеры.");

        regIn("camera", "h",
            "Висота", "Число (Пікселі)", "Висота вікна перегляду камери.",
            "Window Height", "Number (Pixels)", "Pixel height of camera viewport window.",
            "Высота", "Число (Пиксели)", "Высота окна просмотра камеры.");

        regIn("camera", "zoom",
            "Масштаб (Zoom)", "Число (Zoom)", "Оптичний зум камери.",
            "Optical Zoom", "Number (Zoom)", "Camera optical magnification factor.",
            "Масштаб (Zoom)", "Число (Zoom)", "Оптический зум камеры.");

        regIn("camera", "pitch",
            "Кут нахилу (Pitch)", "Число (Кут °)", "Вертикальний кут орієнтації камери.",
            "Tilt Pitch", "Number (Angle °)", "Vertical tilt pitch angle of camera view.",
            "Угол наклона (Pitch)", "Число (Угол °)", "Вертикальный угол ориентации камеры.");

        regIn("camera", "yaw",
            "Кут повороту (Yaw)", "Число (Кут °)", "Горизонтальний кут орієнтації камери.",
            "Pan Yaw", "Number (Angle °)", "Horizontal pan yaw heading of camera view.",
            "Угол поворота (Yaw)", "Число (Угол °)", "Горизонтальный угол ориентации камеры.");

        regIn("camera", "layer",
            "Шар відтворення", "Число (0, 1...)", "Порядок накладання шарів графіки (Z-index).",
            "Render Layer", "Number (0, 1...)", "Z-index render layer ordering priority.",
            "Слой отрисовки", "Число (0, 1...)", "Порядок наложения слоев графики (Z-index).");

        regIn("camera", "gizmos",
            "Вкладені гізмо", "Gizmos (JSON)", "Графічні елементи для накладання поверх вікна камери.",
            "Nested Gizmos", "Gizmos (JSON)", "Overlay graphics elements drawn on top of camera viewport.",
            "Вложенные гизмо", "Gizmos (JSON)", "Графические элементы для наложения поверх окна камеры.");

        regOut("camera", "gizmos",
            "Гізмо вікна камери", "Gizmos (JSON)", "Графічний пакет вікна камери (PiP) для передачі на Screen або Helmet.",
            "Camera Gizmo Element", "Gizmos (JSON)", "Viewport graphics gizmo package to feed into Screen or Helmet.",
            "Гизмо окна камеры", "Gizmos (JSON)", "Графический пакет окна камеры (PiP) для передачи на Screen или Helmet.");

        regIn("camera_screen", "cam",
            "Індекс камери", "Число (0, 1...)", "Індекс підключеної камери або касети для виводу.",
            "Camera Index", "Number (0, 1...)", "Index of connected Vista Camera or Cassette Reader.",
            "Индекс камеры", "Число (0, 1...)", "Индекс подключенной камеры или кассеты для вывода.");

        regIn("camera_screen", "gizmos_3d",
            "3D гізмо", "Gizmos (JSON)", "3D мітки та оверлеї, що проєктуються поверх повнорозмірного зображення камери.",
            "3D Overlays", "Gizmos (JSON)", "3D world markers and HUD elements projected onto full-screen camera feed.",
            "3D гизмо", "Gizmos (JSON)", "3D метки и оверлеи, проецируемые поверх полноразмерного изображения камеры.");

        regIn("camera_screen", "zoom",
            "Масштаб (Zoom)", "Число (Zoom)", "Оптичне збільшення камери.",
            "Optical Zoom", "Number (Zoom)", "Camera zoom magnification factor.",
            "Масштаб (Zoom)", "Число (Zoom)", "Оптическое увеличение камеры.");

        regIn("camera_screen", "pitch",
            "Кут нахилу (Pitch)", "Число (Кут °)", "Вертикальний кут орієнтації камери.",
            "Elevation Pitch", "Number (Angle °)", "Vertical view orientation pitch.",
            "Угол наклона (Pitch)", "Число (Угол °)", "Вертикальный угол ориентации камеры.");

        regIn("camera_screen", "yaw",
            "Кут повороту (Yaw)", "Число (Кут °)", "Горизонтальний кут орієнтації камери.",
            "Azimuth Yaw", "Number (Angle °)", "Horizontal view orientation yaw.",
            "Угол поворота (Yaw)", "Число (Угол °)", "Горизонтальный угол ориентации камеры.");

        regIn("shape", "outline",
            "Товщина контуру", "Число (0 .. 100%)", "Відсоток заливки або товщини контуру фігури (100 = повна заливка).",
            "Outline Thickness", "Number (0 .. 100%)", "Fill percentage or stroke outline thickness (100 = solid fill).",
            "Толщина контура", "Число (0 .. 100%)", "Процент заливки или толщины контура фигуры (100 = сплошная заливка).");

        regOut("shape", "shape",
            "Параметр фігури", "Текст (Тип:Контур)", "Рядок конфігурації фігури (напр. 'rect:100', 'circle:50').",
            "Shape Descriptor", "Text (Type:Outline)", "Shape configuration token (e.g. 'rect:100', 'circle:50').",
            "Параметр фигуры", "Текст (Тип:Контур)", "Строка конфигурации фигуры (напр. 'rect:100', 'circle:50').");

        regIn("color_rgb", "red",
            "Червоний (R)", "Число (0 .. 255)", "Інтенсивність червоного каналу.",
            "Red Channel", "Number (0 .. 255)", "Red color channel intensity (0..255).",
            "Красный (R)", "Число (0 .. 255)", "Интенсивность красного канала.");

        regIn("color_rgb", "green",
            "Зелений (G)", "Число (0 .. 255)", "Інтенсивність зеленого каналу.",
            "Green Channel", "Number (0 .. 255)", "Green color channel intensity (0..255).",
            "Зеленый (G)", "Число (0 .. 255)", "Интенсивность зеленого канала.");

        regIn("color_rgb", "blue",
            "Синій (B)", "Число (0 .. 255)", "Інтенсивність синього каналу.",
            "Blue Channel", "Number (0 .. 255)", "Blue color channel intensity (0..255).",
            "Синий (B)", "Число (0 .. 255)", "Интенсивность синего цвета.");

        regOut("color_rgb", "color",
            "Hex-рядок кольору", "Текст (#RRGGBB)", "Колір у форматі шістнадцяткового рядка (напр. '#FF5500').",
            "Hex Color String", "Text (#RRGGBB)", "Color encoded as hex string (e.g. '#FF5500').",
            "Hex-строка цвета", "Текст (#RRGGBB)", "Цвет в формате шестнадцатеричной строки (напр. '#FF5500').");

        regIn("gizmos_2d", "shape",
            "Фігура", "Текст (Тип фігури)", "Форма елемента: rect, circle, line, text або shape:outline.",
            "Primitive Shape", "Text (Shape Type)", "Primitive form: rect, circle, line, text, or shape:outline.",
            "Фигура", "Текст (Тип фигуры)", "Форма элемента: rect, circle, line, text или shape:outline.");

        regIn("gizmos_2d", "x",
            "Позиція X", "Число (Пікселі)", "Горизонтальна координата X на екрані.",
            "Position X", "Number (Pixels)", "Horizontal X pixel coordinate on screen.",
            "Позиция X", "Число (Пиксели)", "Горизонтальная координата X на экране.");

        regIn("gizmos_2d", "y",
            "Позиція Y", "Число (Пікселі)", "Вертикальна координата Y на екрані.",
            "Position Y", "Number (Pixels)", "Vertical Y pixel coordinate on screen.",
            "Позиция Y", "Число (Пиксели)", "Вертикальная координата Y на экране.");

        regIn("gizmos_2d", "w",
            "Ширина", "Число (Пікселі)", "Ширина графічного елемента.",
            "Width", "Number (Pixels)", "Pixel width of graphic primitive.",
            "Ширина", "Число (Пиксели)", "Ширина графического элемента.");

        regIn("gizmos_2d", "h",
            "Висота", "Число (Пікселі)", "Висота графічного елемента.",
            "Height", "Number (Pixels)", "Pixel height of graphic primitive.",
            "Высота", "Число (Пиксели)", "Высота графического элемента.");

        regIn("gizmos_2d", "color",
            "Колір", "Текст (#RRGGBB)", "Колір елемента у шістнадцятковому форматі.",
            "Color", "Text (#RRGGBB)", "Hex color string applied to primitive.",
            "Цвет", "Текст (#RRGGBB)", "Цвет элемента в шестнадцатеричном формате.");

        regIn("gizmos_2d", "text",
            "Текст напису", "Текст (String)", "Текстовий напис (для фігури text).",
            "Label Text", "Text (String)", "Text string rendered (when shape is 'text').",
            "Текст надписи", "Текст (String)", "Текстовая надпись (для фигуры text).");

        regIn("gizmos_2d", "rot",
            "Кут повороту", "Число (Кут °)", "Кут обертання елемента навколо точки прив'язки.",
            "Rotation Angle", "Number (Angle °)", "Rotation angle around anchor origin in degrees.",
            "Угол поворота", "Число (Угол °)", "Угол вращения элемента вокруг точки привязки.");

        regIn("gizmos_2d", "ox",
            "Зсув X (Anchor)", "Число (Пікселі)", "Зсув точки обертання/прив'язки по осі X.",
            "Origin Offset X", "Number (Pixels)", "Anchor rotation origin X offset.",
            "Смещение X (Anchor)", "Число (Пиксели)", "Смещение точки вращения/привязки по оси X.");

        regIn("gizmos_2d", "oy",
            "Зсув Y (Anchor)", "Число (Пікселі)", "Зсув точки обертання/прив'язки по осі Y.",
            "Origin Offset Y", "Number (Pixels)", "Anchor rotation origin Y offset.",
            "Смещение Y (Anchor)", "Число (Пиксели)", "Смещение точки вращения/привязки по оси Y.");

        regIn("gizmos_2d", "layer",
            "Шар (Z-index)", "Число (0, 1, 2...)", "Пріоритет шару (вищі шари малюються поверх нижчих).",
            "Layer Priority", "Number (0, 1, 2...)", "Z-index layer order (higher draws above lower).",
            "Слой (Z-index)", "Число (0, 1, 2...)", "Приоритет слоя (высшие слои рисуются поверх низших).");

        regOut("gizmos_2d", "gizmos",
            "Пакет 2D гізмо", "Gizmos (JSON)", "Сформований масив графічних 2D елементів.",
            "2D Gizmos Array", "Gizmos (JSON)", "Compiled array of 2D screen primitives.",
            "Пакет 2D гизмо", "Gizmos (JSON)", "Сформированный массив графических 2D элементов.");

        regIn("gizmos_3d", "x",
            "Світовий X", "Число (Координата)", "Світова координата X точки прив'язки 3D мітки.",
            "World X", "Number (Coordinate)", "Target anchor world X coordinate in blocks.",
            "Мировой X", "Число (Координата)", "Мировая координата X точки привязки 3D метки.");

        regIn("gizmos_3d", "y",
            "Світовий Y", "Число (Координата)", "Світова висота Y точки прив'язки 3D мітки.",
            "World Y", "Number (Coordinate)", "Target anchor world Y altitude in blocks.",
            "Мировой Y", "Число (Координата)", "Мировая высота Y точки привязки 3D метки.");

        regIn("gizmos_3d", "z",
            "Світовий Z", "Число (Координата)", "Світова координата Z точки прив'язки 3D мітки.",
            "World Z", "Number (Coordinate)", "Target anchor world Z coordinate in blocks.",
            "Мировой Z", "Число (Координата)", "Мировая координата Z точки привязки 3D метки.");

        regIn("gizmos_3d", "gizmos",
            "2D гізмо", "Gizmos (JSON)", "2D графічний пакет для проєктування у задану 3D точку світу.",
            "Child Gizmos", "Gizmos (JSON)", "2D graphics primitives placed at 3D anchor position.",
            "2D гизмо", "Gizmos (JSON)", "2D графический пакет для проецирования в заданную 3D точку мира.");

        regIn("gizmos_3d", "layer",
            "Шар відтворення", "Число (0, 1...)", "Шар пріоритету відображення.",
            "Layer Priority", "Number (0, 1...)", "Render depth layer priority.",
            "Слой отрисовки", "Число (0, 1...)", "Слой приоритета отображения.");

        regOut("gizmos_3d", "gizmos",
            "Пакет 3D гізмо", "Gizmos (JSON)", "3D орієнтований пакет графіки для екрана або HUD.",
            "3D Gizmos Array", "Gizmos (JSON)", "3D-anchored graphics bundle for display or HUD.",
            "Пакет 3D гизмо", "Gizmos (JSON)", "3D ориентированный пакет графики для экрана или HUD.");

        regIn("gizmos_combine", "g1",
            "Гізмо пакет 1", "Gizmos (JSON)", "Перший графічний пакет для об'єднання.",
            "Gizmos Stream 1", "Gizmos (JSON)", "First graphics bundle to merge.",
            "Гизмо пакет 1", "Gizmos (JSON)", "Первый графический пакет для объединения.");

        regIn("gizmos_combine", "g2",
            "Гізмо пакет 2", "Gizmos (JSON)", "Другий графічний пакет для об'єднання.",
            "Gizmos Stream 2", "Gizmos (JSON)", "Second graphics bundle to merge.",
            "Гизмо пакет 2", "Gizmos (JSON)", "Второй графический пакет для объединения.");

        regIn("gizmos_combine", "g3",
            "Гізмо пакет 3", "Gizmos (JSON)", "Третій графічний пакет для об'єднання.",
            "Gizmos Stream 3", "Gizmos (JSON)", "Third graphics bundle to merge.",
            "Гизмо пакет 3", "Gizmos (JSON)", "Третий графический пакет для объединения.");

        regIn("gizmos_combine", "g4",
            "Гізмо пакет 4", "Gizmos (JSON)", "Четвертий графічний пакет для об'єднання.",
            "Gizmos Stream 4", "Gizmos (JSON)", "Fourth graphics bundle to merge.",
            "Гизмо пакет 4", "Gizmos (JSON)", "Четвертый графический пакет для объединения.");

        regOut("gizmos_combine", "gizmos",
            "Об'єднані гізмо", "Gizmos (JSON)", "Єдиний скомпільований пакет усіх об'єднаних графічних шарів.",
            "Combined Gizmos", "Gizmos (JSON)", "Unified graphics bundle containing all merged primitives.",
            "Объединенные гизмо", "Gizmos (JSON)", "Единый скомпилированный пакет всех объединенных графических слоев.");

        regIn("gizmos_view", "gizmos",
            "Пакет гізмо", "Gizmos (JSON)", "Графічний пакет для інтерактивного попереднього перегляду прямо на ноді.",
            "Preview Gizmos", "Gizmos (JSON)", "Graphics stream previewed interactively directly on node plate.",
            "Пакет гизмо", "Gizmos (JSON)", "Графический пакет для интерактивного предпросмотра прямо на ноде.");

        regIn("servo_bearing", "angle",
            "Цільовий кут", "Число (0° .. 360°)", "Цільовий кут, до якого сервопідшипник плавно повертає конструкцію.",
            "Target Angle", "Number (0° .. 360°)", "Target orientation angle commanded to servo bearing contraption.",
            "Целевой угол", "Число (0° .. 360°)", "Целевой угол, к которому сервоподшипник плавно поворачивает конструкцию.");

        regOut("servo_bearing", "angle",
            "Фізичний кут", "Число (0° .. 360°)", "Поточний реальний фізичний кут орієнтації конструкції підшипника.",
            "Physical Angle", "Number (0° .. 360°)", "Actual physical angle of bearing contraption in world space.",
            "Физический угол", "Число (0° .. 360°)", "Текущий реальный физический угол ориентации конструкции подшипника.");

        regOut("servo_bearing", "target",
            "Ціль комп'ютера", "Число (0° .. 360°)", "Останній цільовий кут, заданий комп'ютером.",
            "Commanded Target", "Number (0° .. 360°)", "Last target angle set by computer.",
            "Цель компьютера", "Число (0° .. 360°)", "Последний целевой угол, заданный компьютером.");

        regOut("servo_bearing", "is_assembled",
            "Конструкція зібрана", "Булеве (true / false)", "true якщо до підшипника прикріплено та зібрано рухому конструкцію.",
            "Is Assembled", "Boolean (true / false)", "true if bearing contraption is assembled.",
            "Конструкция собрана", "Булево (true / false)", "true если к подшипнику прикреплена и собрана подвижная конструкция.");

        regIn("servo_rotation", "rotation",
            "Коефіцієнт швидкості", "Число (-1.0 .. 1.0)", "Коефіцієнт швидкості обертання сервомотора (-1.0 = 100% реверс, 0.0 = стоп, 1.0 = 100% вперед).",
            "Speed Ratio", "Number (-1.0 .. 1.0)", "Servo Motor rotation ratio (-1.0 = 100% reverse, 0.0 = stop, 1.0 = 100% forward).",
            "Коэффициент скорости", "Число (-1.0 .. 1.0)", "Коэффициент скорости вращения сервомотора (-1.0 = 100% реверс, 0.0 = стоп, 1.0 = 100% вперед).");

        regIn("servo_control", "rotation",
            "Коефіцієнт швидкості", "Число (-1.0 .. 1.0)", "Коефіцієнт швидкості обертання сервомотора (-1.0 = 100% реверс, 0.0 = стоп, 1.0 = 100% вперед).",
            "Speed Ratio", "Number (-1.0 .. 1.0)", "Servo Motor rotation ratio (-1.0 = 100% reverse, 0.0 = stop, 1.0 = 100% forward).",
            "Коэффициент скорости", "Число (-1.0 .. 1.0)", "Коэффициент скорости вращения сервомотора (-1.0 = 100% реверс, 0.0 = стоп, 1.0 = 100% вперед).");

        regIn("servo_angle", "angle",
            "Цільовий кут", "Число (0° .. 360°)", "Цільовий кут повороту сервомотора в градусах (0..360). Якщо нода застосована, нода servo_rotation не працює.",
            "Target Angle", "Number (0° .. 360°)", "Target rotation angle of the servo motor in degrees (0..360). When applied, servo_rotation node does not work.",
            "Целевой угол", "Число (0° .. 360°)", "Целевой угол поворота сервомотора в градусах (0..360). Если узел применен, узел servo_rotation не работает.");

        regOut("servo_angle", "angle",
            "Поточний кут", "Число (0° .. 360°)", "Поточний фактичний кут повороту сервомотора (0..360 градусів).",
            "Current Angle", "Number (0° .. 360°)", "Current actual rotation angle of the servo motor (0..360 degrees).",
            "Текущий угол", "Число (0° .. 360°)", "Текущий фактический угол поворота сервомотора (0..360 градусов).");

        regOut("servo_angle", "target",
            "Цільовий кут", "Число (0° .. 360°)", "Встановлений цільовий кут повороту сервомотора.",
            "Target Angle", "Number (0° .. 360°)", "Current commanded target rotation angle of the servo motor.",
            "Целевой угол", "Число (0° .. 360°)", "Установленный целевой угол поворота сервомотора.");

        regOut("cannon_rot", "pitch",
            "Кут підйому (Pitch)", "Число (-90° .. 90°)", "Реальне піднесення ствола у світі (з урахуванням корабля Sable): + = вгору. Можна порівнювати з pitch із Pos to Rot.",
            "Cannon Pitch", "Number (-90° .. 90°)", "Real barrel elevation in the world (Sable ship included): + = up. Directly comparable with Pos to Rot pitch.",
            "Угол подъема (Pitch)", "Число (-90° .. 90°)", "Реальное возвышение ствола в мире (с учётом корабля Sable): + = вверх. Можно сравнивать с pitch из Pos to Rot.");

        regOut("cannon_rot", "yaw",
            "Кут повороту (Yaw)", "Число (-180° .. 180°)", "Компасний курс ствола у світі: 0° = північ, 90° = схід. Можна порівнювати з yaw із Pos to Rot.",
            "Cannon Yaw", "Number (-180° .. 180°)", "Compass heading of the barrel in the world: 0° = North, 90° = East. Directly comparable with Pos to Rot yaw.",
            "Угол поворота (Yaw)", "Число (-180° .. 180°)", "Компасный курс ствола в мире: 0° = север, 90° = восток. Можно сравнивать с yaw из Pos to Rot.");

        regOut("cannon_info", "is_assembled",
            "Гармата зібрана", "Булеве (true / false)", "true якщо гарматна конструкція зібрана у бойовий стан.",
            "Is Assembled", "Boolean (true / false)", "true if cannon mount contraption is assembled.",
            "Орудие собрано", "Булево (true / false)", "true если орудийная конструкция собрана в боевое состояние.");

        regOut("cannon_info", "is_loaded",
            "Гармата заряджена", "Булеве (true / false)", "true якщо у каморі гармати є готовий до пострілу снаряд.",
            "Is Loaded", "Boolean (true / false)", "true if a projectile is loaded in breech chamber.",
            "Орудие заряжено", "Булево (true / false)", "true если в каморе орудия есть готовый к выстрелу снаряд.");

        regOut("cannon_info", "projectile",
            "ID снаряда", "Текст (Item ID)", "Ідентифікатор зарядженого снаряда (напр. 'createbigcannons:he_shell').",
            "Projectile Item ID", "Text (Item ID)", "Item identifier of loaded projectile (e.g. 'createbigcannons:he_shell').",
            "ID снаряда", "Текст (Item ID)", "Идентификатор заряженного снаряда (напр. 'createbigcannons:he_shell').");

        regOut("cannon_info", "charges",
            "Кількість зарядів", "Число (Кількість)", "Кількість порохових зарядів у каморі гармати.",
            "Propellant Charges", "Number (Count)", "Quantity of powder propellant charges loaded in breech.",
            "Количество зарядов", "Число (Количество)", "Количество пороховых зарядов в каморе орудия.");

        regOut("cannon_info", "barrel_length",
            "Довжина ствола", "Число (Блоки)", "Загальна кількість блоків ствола гармати.",
            "Barrel Length", "Number (Blocks)", "Total length of attached cannon barrel in blocks.",
            "Длина ствола", "Число (Блоки)", "Общее количество блоков ствола орудия.");

        regOut("cannon_info", "muzzle_velocity",
            "Дульна швидкість", "Число (м/с)", "Розрахована початкова швидкість вильоту снаряда у блоках за секунду.",
            "Muzzle Velocity", "Number (Blocks/s)", "Calculated muzzle velocity of projectile in blocks/second.",
            "Дульная скорость", "Число (м/с)", "Рассчитанная начальная скорость вылета снаряда в блоках за секунду.");

        regOut("cannon_info", "spread",
            "Розкид снарядів", "Число (Double)", "Коефіцієнт кутового розкиду траєкторії снаряда.",
            "Shot Spread", "Number (Double)", "Angular trajectory spread dispersion factor.",
            "Разброс снарядов", "Число (Double)", "Коэффициент углового разброса траектории снаряда.");

        regOut("cannon_info", "pitch",
            "Кут підйому (Pitch)", "Число (-90° .. 90°)", "Реальне піднесення ствола у світі: + = вгору (як у Cannon Rot).",
            "Barrel Pitch", "Number (-90° .. 90°)", "Real barrel elevation in the world: + = up (same as Cannon Rot).",
            "Угол подъема (Pitch)", "Число (-90° .. 90°)", "Реальное возвышение ствола в мире: + = вверх (как в Cannon Rot).");

        regOut("cannon_info", "yaw",
            "Кут повороту (Yaw)", "Число (-180° .. 180°)", "Компасний курс ствола: 0° = північ, 90° = схід (як у Cannon Rot).",
            "Carriage Yaw", "Number (-180° .. 180°)", "Compass heading of the barrel: 0° = North, 90° = East (same as Cannon Rot).",
            "Угол поворота (Yaw)", "Число (-180° .. 180°)", "Компасный курс ствола: 0° = север, 90° = восток (как в Cannon Rot).");

        regIn("cannon_ballistics", "distance",
            "Горизонтальна дистанція", "Число (Блоки)", "Відстань по горизонталі до цілі у блоках.",
            "Target Distance", "Number (Blocks)", "Horizontal distance to target in blocks.",
            "Горизонтальная дистанция", "Число (Блоки)", "Расстояние по горизонтали до цели в блоках.");

        regIn("cannon_ballistics", "dy",
            "Перепад висоти (ΔY)", "Число (Блоки)", "Різниця висот між гарматою та ціллю (Y_цілі - Y_гармати).",
            "Elevation Delta (ΔY)", "Number (Blocks)", "Altitude difference between cannon and target (Y_target - Y_cannon).",
            "Перепад высоты (ΔY)", "Число (Блоки)", "Разница высот между орудием и целью (Y_цели - Y_орудия).");

        regIn("cannon_ballistics", "projectile_speed",
            "Швидкість снаряда", "Число (Блоки/с)", "Початкова швидкість снаряда (якщо 0, зчитується автоматично з Cannon Mount).",
            "Muzzle Velocity", "Number (Blocks/s)", "Projectile velocity (if omitted/0, read automatically from Cannon Mount).",
            "Скорость снаряда", "Число (Блоки/с)", "Начальная скорость снаряда (если 0, считывается автоматически из Cannon Mount).");

        regIn("cannon_ballistics", "gravity",
            "Гравітація снаряда", "Число (Блоки/с²)", "Прискорення вільного падіння снаряда CBC (за замовчуванням 0.05).",
            "Projectile Gravity", "Number (Blocks/s²)", "Downward gravity acceleration for CBC projectile (default 0.05).",
            "Гравитация снаряда", "Число (Блоки/с²)", "Ускорение свободного падения снаряда CBC (по умолчанию 0.05).");

        regOut("cannon_ballistics", "pitch_offset",
            "Кут прицілу (Pitch)", "Число (0° .. 45°)", "Необхідний кут підйому ствола для балістичного влучання у ціль.",
            "Aimed Pitch", "Number (0° .. 45°)", "Calculated barrel elevation pitch angle required to hit target.",
            "Угол прицела (Pitch)", "Число (0° .. 45°)", "Необходимый угол подъема ствола для баллистического попадания в цель.");

        regOut("cannon_ballistics", "time_of_flight",
            "Час польоту", "Число (Секунди)", "Розрахунковий час польоту снаряда до цілі у секундах.",
            "Time of Flight", "Number (Seconds)", "Calculated projectile flight time to target impact in seconds.",
            "Время полета", "Число (Секунды)", "Расчетное время полета снаряда до цели в секундах.");

        regOut("cannon_ballistics", "in_range",
            "Ціль досяжна", "Булеве (true / false)", "true якщо ціль знаходиться в зоні досяжності балістичної траєкторії.",
            "Target In Range", "Boolean (true / false)", "true if target is within maximum ballistic range.",
            "Цель достижима", "Булево (true / false)", "true если цель находится в зоне досягаемости баллистической траектории.");

        regIn("bool_viewer", "value",
            "Логічний сигнал", "Булеве (true / false)", "Вхідний булевий сигнал для світлодіодної індикації на панелі ноди.",
            "Boolean Signal", "Boolean (true / false)", "Input boolean signal displayed as LED on node plate.",
            "Логический сигнал", "Булево (true / false)", "Входной булев сигнал для светодиодной индикации на панели ноды.");

        regIn("number_viewer", "value",
            "Числове значення", "Число (Double)", "Вхідне число для числового відображення на панелі ноди.",
            "Numeric Value", "Number (Double)", "Input number displayed live on node plate.",
            "Числовое значение", "Число (Double)", "Входное число для числового отображения на панели ноды.");

        regIn("text_viewer", "value",
            "Текстовий рядок", "Текст / Будь-який тип", "Вхідні дані для текстового перегляду на панелі ноди.",
            "Text Value", "Text / Any Type", "Input data rendered as text live on node plate.",
            "Текстовая строка", "Текст / Любой тип", "Входные данные для текстового просмотра на панели ноды.");

    }

    public static String inputRange(String nodeType, String port) {
        boolean channel = switch (nodeType) {
            case "signal", "antenna_output" -> port.equals("channel");
            case "jammer" -> port.equals("start") || port.equals("end");
            default -> false;
        };
        return channel ? "0-" + RadioNetworkManager.MAX_CHANNEL : "";
    }

    public static PortDoc getDoc(String nodeType, String portName, boolean isOutput, String lang) {
        if (nodeType == null || portName == null) {
            return new PortDoc(portName != null ? portName : "", "", "");
        }

        String cleanType = nodeType.toLowerCase();
        if (cleanType.startsWith("display_board_")) {
            cleanType = "display_board";
        }
        if (cleanType.equals("servo_control")) {
            cleanType = "servo_rotation";
        }
        if (cleanType.equals("helmet_audio")) {
            cleanType = "helmet_audioset";
        }

        String prefix = "radiologistics.port." + cleanType + "." + (isOutput ? "out." : "in.") + portName.toLowerCase();
        try {
            String sName = net.minecraft.network.chat.Component.translatable(prefix + ".name").getString();
            if (!sName.equals(prefix + ".name")) {
                String sType = net.minecraft.network.chat.Component.translatable(prefix + ".type").getString();
                String sDesc = net.minecraft.network.chat.Component.translatable(prefix + ".desc").getString();
                return new PortDoc(sName, sType, sDesc);
            }
        } catch (Throwable ignored) {}

        String key = cleanType + ":" + (isOutput ? "out:" : "in:") + portName.toLowerCase();
        String l = lang != null ? lang.toLowerCase() : "";
        Map<String, PortDoc> map;
        if (l.contains("uk_") || l.contains("ukr")) {
            map = DOCS_UA;
        } else if (l.contains("ru_") || l.contains("rus")) {
            map = DOCS_RU;
        } else {
            map = DOCS_EN;
        }

        PortDoc doc = map.get(key);
        if (doc == null && map != DOCS_EN) {
            doc = DOCS_EN.get(key);
        }
        if (doc == null) {
            doc = DOCS_UA.get(key);
        }
        if (doc != null) {
            return doc;
        }

        return getDynamicFallback(portName, isOutput, l);
    }

    public static PortDoc getDoc(String nodeType, String portName, boolean isOutput) {
        String lang = com.radiologistics.create.item.ClientHelper.getSelectedLanguage();
        return getDoc(nodeType, portName, isOutput, lang);
    }

    private static PortDoc getDynamicFallback(String portName, boolean isOutput, String l) {
        boolean isUa = l.contains("uk_") || l.contains("ukr");
        boolean isRu = l.contains("ru_") || l.contains("rus");
        String pLower = portName.toLowerCase();
        String capitalized = portName.isEmpty() ? "" : portName.substring(0, 1).toUpperCase() + portName.substring(1);

        String dispName;
        String dType;
        String desc;

        if (pLower.equals("x") || pLower.equals("y") || pLower.equals("z")) {
            String axis = pLower.toUpperCase();
            if (isUa) {
                dispName = "Координата " + axis;
                dType = "Число (Координата)";
                desc = "Просторова координата " + axis + " у блоках.";
            } else if (isRu) {
                dispName = "Координата " + axis;
                dType = "Число (Координата)";
                desc = "Пространственная координата " + axis + " в блоках.";
            } else {
                dispName = "Coordinate " + axis;
                dType = "Number (Coordinate)";
                desc = "Spatial " + axis + " coordinate in blocks.";
            }
        } else if (pLower.equals("pitch") || pLower.equals("yaw") || pLower.equals("rot")) {
            if (isUa) {
                dispName = pLower.equals("pitch") ? "Кут нахилу (Pitch)" : (pLower.equals("yaw") ? "Кут повороту (Yaw)" : "Кут обертання");
                dType = "Число (Кут °)";
                desc = "Кут орієнтації у градусах.";
            } else if (isRu) {
                dispName = pLower.equals("pitch") ? "Угол наклона (Pitch)" : (pLower.equals("yaw") ? "Угол поворота (Yaw)" : "Угол вращения");
                dType = "Число (Угол °)";
                desc = "Угол ориентации в градусах.";
            } else {
                dispName = pLower.equals("pitch") ? "Pitch Angle" : (pLower.equals("yaw") ? "Yaw Angle" : "Rotation Angle");
                dType = "Number (Angle °)";
                desc = "Orientation angle in degrees.";
            }
        } else if (pLower.equals("a") || pLower.equals("b")) {
            String op = pLower.toUpperCase();
            if (isUa) {
                dispName = "Операнд " + op;
                dType = "Число / Значення";
                desc = "Вхідне значення для обчислювальної операції.";
            } else if (isRu) {
                dispName = "Операнд " + op;
                dType = "Число / Значение";
                desc = "Входное значение для вычислительной операции.";
            } else {
                dispName = "Operand " + op;
                dType = "Number / Value";
                desc = "Input value for computational operation.";
            }
        } else if (pLower.equals("result") || pLower.equals("val") || pLower.equals("value")) {
            if (isUa) {
                dispName = isOutput ? "Результат" : "Значення";
                dType = isOutput ? "Обчислений результат" : "Будь-який тип";
                desc = isOutput ? "Результат роботи алгоритму вузла." : "Вхідні дані для вузла.";
            } else if (isRu) {
                dispName = isOutput ? "Результат" : "Значение";
                dType = isOutput ? "Вычисленный результат" : "Любой тип";
                desc = isOutput ? "Результат работы алгоритма узла." : "Входные данные для узла.";
            } else {
                dispName = isOutput ? "Result" : "Value";
                dType = isOutput ? "Computed Result" : "Any Type";
                desc = isOutput ? "Output calculation of the node." : "Input parameter for the node.";
            }
        } else if (pLower.equals("stream")) {
            if (isUa) {
                dispName = "Аудіопотік";
                dType = "AudioStream";
                desc = "Потік аудіоданих для звукової системи.";
            } else if (isRu) {
                dispName = "Аудиопоток";
                dType = "AudioStream";
                desc = "Поток аудиоданных для звуковой системы.";
            } else {
                dispName = "Audio Stream";
                dType = "AudioStream";
                desc = "Audio data stream for the sound engine.";
            }
        } else if (pLower.equals("event") || pLower.equals("trigger")) {
            if (isUa) {
                dispName = "Сигнал виклику (Event)";
                dType = "Булеве / Імпульс";
                desc = "Керуючий сигнал для активації або оновлення дії вузла.";
            } else if (isRu) {
                dispName = "Сигнал вызова (Event)";
                dType = "Булево / Импульс";
                desc = "Управляющий импульс для активации или обновления действия узла.";
            } else {
                dispName = "Trigger Signal (Event)";
                dType = "Boolean / Pulse";
                desc = "Control signal triggering or updating node action.";
            }
        } else if (pLower.equals("gizmos")) {
            if (isUa) {
                dispName = "Графічний шар (Gizmos)";
                dType = "Gizmos 2D/3D";
                desc = "Пакет графічних елементів для відтворення на HUD або моніторах.";
            } else if (isRu) {
                dispName = "Графический слой (Gizmos)";
                dType = "Gizmos 2D/3D";
                desc = "Пакет графических элементов для отрисовки на HUD или мониторах.";
            } else {
                dispName = "Graphics Layer (Gizmos)";
                dType = "Gizmos 2D/3D";
                desc = "Graphics packet rendered onto HUD or display monitors.";
            }
        } else {
            if (isUa) {
                dispName = capitalized;
                dType = isOutput ? "Вихідне значення" : "Будь-який тип";
                desc = isOutput ? "Вихідний сигнал або обчислене значення вузла." : "Вхідний параметр для обробки вузлом.";
            } else if (isRu) {
                dispName = capitalized;
                dType = isOutput ? "Выходное значение" : "Любой тип";
                desc = isOutput ? "Выходной сигнал или вычисленное значение узла." : "Входной параметр для обработки узлом.";
            } else {
                dispName = capitalized;
                dType = isOutput ? "Output Value" : "Any Type";
                desc = isOutput ? "Output signal or evaluated node data." : "Input parameter processed by this node.";
            }
        }

        return new PortDoc(dispName, dType, desc);
    }
}
