package com.radiologistics.create.node;

import java.util.HashMap;
import java.util.Map;

public class NodePonderDocs {

    public record PonderDoc(
        String overview,
        String connections,
        String action,
        String application
    ) {}

    private static final Map<String, PonderDoc> DOCS_UA = new HashMap<>();
    private static final Map<String, PonderDoc> DOCS_EN = new HashMap<>();
    private static final Map<String, PonderDoc> DOCS_RU = new HashMap<>();

    private static void reg(String type,
        String ovUA, String cnUA, String acUA, String apUA,
        String ovEN, String cnEN, String acEN, String apEN,
        String ovRU, String cnRU, String acRU, String apRU) {

        String key = type.toLowerCase();
        DOCS_UA.put(key, new PonderDoc(ovUA, cnUA, acUA, apUA));
        DOCS_EN.put(key, new PonderDoc(ovEN, cnEN, acEN, apEN));
        DOCS_RU.put(key, new PonderDoc(ovRU, cnRU, acRU, apRU));
    }

    static {
        reg("number",
            "Фіксована числова константа подвійної точності (Double). Дозволяє передавати сталі значення швидкості, затримок, відстаней або кутів.",
            "Не має входів. Вихід 'value' видає налаштоване число. Значення можна змінювати безпосередньо на панелі ноди подвійним кліком.",
            "Під час кожного такту комп'ютера утримує незмінне числове значення на своїй вихідній лінії.",
            "Використовується для завдання опорних координат, цільових швидкостей сервомоторів, порогів спрацьовування компараторів та кутів підшипників.",
            "Fixed double-precision numeric constant. Supplies constant numbers for speed, offsets, timers, target angles, or limits.",
            "Has no inputs. Output 'value' emits the configured number. Editable directly on the node plate via double click.",
            "Maintains a stable, uninterrupted numeric signal on its output bus every computer tick.",
            "Used for static coordinate offsets, servo target speeds, comparator thresholds, and bearing angles.",
            "Фиксированная числовая константа (Double). Передает постоянные значения скорости, задержек, координат или углов.",
            "Не имеет входов. Выход 'value' выдает настроенное число. Значение редактируется двойным кликом прямо на ноде.",
            "Каждый такт компьютера удерживает неизменный числовой сигнал на выходной линии.",
            "Применяется для опорных координат, скоростей сервомоторов, порогов компараторов и углов подшипников.");

        reg("bool",
            "Логічна константа істини або хибності (TRUE / FALSE). Використовується як ручний перемикач для увімкнення або вимкнення гілок схеми.",
            "Не має входів. Вихід 'value' транслює логічний прапорець (true/false). Стан перемикається кліком по перемикачу на панелі ноди.",
            "Подає постійний булевий сигнал, блокуючи або дозволяючи проходження умовних операцій у схемі.",
            "Ідеально для тумблерів аварійної зупинки, активаторів бойового режиму турелей та ручного перемикання реверсу конвеєрів.",
            "Boolean logic constant (TRUE / FALSE). Used as a manual toggle switch to enable or disable circuit branches.",
            "Has no inputs. Output 'value' emits the boolean flag. Toggled interactively by clicking the switch on the node.",
            "Supplies a persistent boolean signal, either enabling or isolating conditional downstream logic.",
            "Ideal for emergency stop toggles, turret combat mode selectors, and manual conveyor reverse overrides.",
            "Логическая константа истины или лжи (TRUE / FALSE). Ручной переключатель для включения и выключения логических ветвей.",
            "Не имеет входов. Выход 'value' транслирует булев флаг. Состояние меняется кликом по тумблеру на панели ноды.",
            "Подает непрерывный логический сигнал, пропуская или блокируя зависимые ветви схемы.",
            "Идеально для тумблеров аварийной остановки, боевого режима турелей и ручного переключения реверса.");

        reg("text",
            "Текстова константа для зберігання рядків символів. Підтримує довільні назви каналів, системні мітки та повідомлення.",
            "Не має входів. Вихід 'value' видає заданий текстовий рядок. Вміст редагується у вбудованому полі введення.",
            "Передає рядок символів без змін усім підключеним приймачам тексту.",
            "Застосовується для виведення повідомлень на Display Board, озвучення через Text Speak (TTS) та адресації радіочастот.",
            "String literal constant. Stores arbitrary channel names, status labels, display lines, and speech messages.",
            "Has no inputs. Output 'value' emits the configured string. Edited directly in the node's text input field.",
            "Passes the exact character string downstream without modification to any text receiver.",
            "Used for Display Board titles, Text-to-Speech synthesizer alerts, and dynamic radio channel selection.",
            "Текстовая константа для хранения строк символов. Поддерживает названия радиоканалов, метки и текстовые сообщения.",
            "Не имеет входов. Выход 'value' выдает заданную строку. Текст редактируется во встроенном поле ввода.",
            "Передает строку символов без изменений всем подключенным потребителям текста.",
            "Применяется для вывода строк на Display Board, синтеза речи через Text Speak и адресации радиоканалов.");

        reg("comment",
            "Інформаційний блок заміток та документації. Допомагає структурувати та візуально організовувати схему.",
            "Не має портів. Містить текстове поле для коментарів та нотаток розробника алгоритму.",
            "Не бере участі в обчислювальному циклі та не створює навантаження на процесор комп'ютера.",
            "Використовується для зонування складних схем, пояснення призначень вузлів та запису інструкцій з експлуатації.",
            "Documentation and sticky-note block. Helps organize, document, and visually partition complex node networks.",
            "Has no ports. Features an expandable text area for developer annotations and diagram instructions.",
            "Completely passive; excluded from graph calculation cycles with zero performance impact.",
            "Used to partition circuit sections, document wire groups, and write operational manuals for computer rigs.",
            "Информационный блок заметок и аннотаций. Помогает структурировать и визуально оформлять сложные алгоритмы.",
            "Не имеет портов. Содержит поле для комментариев и заметок разработчика алгоритма.",
            "Не участвует в вычислениях и не создает никакой нагрузки на процессор компьютера.",
            "Применяется для разметки больших схем, описания логических блоков и фиксации инструкций оператора.");

        reg("variable",
            "Зчитувач глобальної змінної з персистентної пам'яті графа комп'ютера за її іменем.",
            "Не має входів. Вихід 'value' видає збережене значення змінної. Ім'я змінної обирається у властивостях ноди.",
            "Зчитує актуальний стан із внутрішнього сховища змінних графа на початку кожного такту обчислення.",
            "Дозволяє передавати телеметрію між відокремленими ланцюгами та зберігати налаштування навіть після перезапуску комп'ютера.",
            "Global variable reader. Retrieves stored variable values from the computer graph memory bank by name.",
            "Has no inputs. Output 'value' emits the stored variable data. Key name is selected in node properties.",
            "Reads the latest cached state from the graph's internal variable registry at the start of each evaluation tick.",
            "Enables telemetry sharing across separated circuit paths and retains values across computer restarts.",
            "Считыватель глобальной переменной из памяти графа компьютера по её строковому имени.",
            "Не имеет входов. Выход 'value' выдает сохраненное значение переменной. Имя ключа настраивается в свойствах ноды.",
            "Считывает актуальное состояние из внутреннего хранилища переменных графа в начале каждого такта.",
            "Позволяет передавать телеметрию между разделенными ветвями схемы и сохранять настройки при перезапусках.");

        reg("set_variable",
            "Вузол запису даних у глобальну змінну графа комп'ютера.",
            "Входи: 'value' (нове значення будь-якого типу) та 'event' (дозвіл на запис). Виходів немає.",
            "При отриманні true на вході 'event' (або при постійному сигналі) записує значення порту 'value' у змінну з вибраним іменем.",
            "Використовується для фіксації координат цілі, лічильників циклів, збереження режимів роботи та стану системи.",
            "Global variable writer. Stores incoming data into graph memory under the configured variable name.",
            "Inputs: 'value' (new payload value) and 'event' (write pulse / condition). Has no outputs.",
            "When 'event' is true (or continuous), commits the input from 'value' into the selected variable in graph memory.",
            "Used to store target coordinates, cycle counters, operating modes, and persistent system states.",
            "Узел записи данных в глобальную переменную графа компьютера.",
            "Входы: 'value' (новое значение любого типа) и 'event' (разрешение на запись). Выходов нет.",
            "При получении true на входе 'event' (или при постоянном сигнале) записывает значение из 'value' в выбранную переменную.",
            "Используется для фиксации координат цели, счетчиков циклов, сохранения режимов работы и состояния системы.");

        reg("get_list",
            "Зчитувач елемента зі списку або масиву змінної за вказаним ключем чи числовим індексом.",
            "Вхід: 'key' (індекс або строковий ключ). Вихід: 'value' (знайдений елемент або порожній рядок при відсутності).",
            "Парсить JSON-масив або об'єкт зі змінної та миттєво витягує елемент за переданим індексом чи ключем.",
            "Застосовується для перебору списків радіолокаційних контактів, таблиць маршрутів поїздів та баз даних координат цілей.",
            "List and map element accessor. Retrieves an entry from a stored list variable by key or index.",
            "Input: 'key' (numeric index or text key). Output: 'value' (retrieved item payload, or empty if not found).",
            "Parses the JSON array or dictionary stored in the variable and extracts the entry matching 'key'.",
            "Used to iterate radar contact tables, train schedule waypoints, and target coordinate lists.",
            "Считыватель элемента из списка или массива переменной по ключу или числовому индексу.",
            "Вход: 'key' (индекс или строковый ключ). Выход: 'value' (найденный элемент или пустая строка при отсутствии).",
            "Парсит JSON-массив или объект из переменной и извлекает элемент по переданному индексу или ключу.",
            "Применяется для перебора списков целей радара, таблиц маршрутов поездов и баз данных координат.");

        reg("set_list",
            "Вузол додавання або оновлення елемента у списку чи масиві змінної пам'яті комп'ютера.",
            "Входи: 'key' (індекс або ключ), 'value' (значення елемента) та 'event' (сигнал запису). Виходів немає.",
            "При отриманні true на вході 'event' записує значення 'value' за ключем 'key' у вибрану змінну списку.",
            "Необхідний для динамічного формування черг замовлень, оновлення бази виявлених об'єктів та збереження таблиць телеметрії.",
            "List element mutator. Inserts or updates an entry inside a stored list variable in graph memory.",
            "Inputs: 'key' (target index or key), 'value' (element payload), and 'event' (write pulse). Has no outputs.",
            "When 'event' goes true, modifies the element at 'key' inside the configured variable with 'value'.",
            "Essential for dynamically building order queues, updating detected target tables, and logging telemetry arrays.",
            "Узел добавления или обновления элемента в списке или массиве переменной памяти компьютера.",
            "Входы: 'key' (индекс или ключ), 'value' (значение элемента) и 'event' (сигнал записи). Выходов нет.",
            "При получении true на входе 'event' записывает значение 'value' по ключу 'key' в выбранную переменную списка.",
            "Необходим для динамического формирования очередей заказов, обновления базы обнаруженных объектов и таблиц телеметрии.");

        reg("custom",
            "Програмований вузол користувача з власним Java-подібним скриптом, довільними входами та виходами.",
            "Порти налаштовуються динамічно у редакторі скрипту ноди (клікніть для відкриття IDE).",
            "Виконує скомпільований код користувача на вбудованому інтерпретаторі під час кожного такту комп'ютера.",
            "Дозволяє створювати складні алгоритми, фільтри та PID-регулятори. Функції: sin/cos (радіани), clamp, wrap, round, fixed(x, знаки), contains(текст, частина), part(текст, роздільник, номер), replace(текст, що, на що), upper, lower, trim, len, str, num.",
            "Custom programmable script node. Executes custom user-written code with dynamic input and output ports.",
            "Ports are dynamically defined inside the embedded code script editor (click the node to open script IDE).",
            "Executes the user's custom Java-like script on the internal interpreter every computer tick.",
            "Lets you write advanced math, filters and PID controllers. Functions: sin/cos (radians), clamp, wrap, round, fixed(x, digits), contains(text, part), part(text, separator, index), replace(text, from, to), upper, lower, trim, len, str, num.",
            "Программируемый пользовательский узел с собственным скриптом, произвольными входами и выходами.",
            "Порты настраиваются динамически в редакторе кода ноды (кликните для открытия встроенного редактора).",
            "Выполняет скомпилированный код пользователя на встроенном интерпретаторе каждый такт компьютера.",
            "Позволяет создавать сложные алгоритмы, фильтры и PID-регуляторы. Функции: sin/cos (радианы), clamp, wrap, round, fixed(x, знаки), contains(текст, часть), part(текст, разделитель, номер), replace(текст, что, на что), upper, lower, trim, len, str, num.");

        reg("equal",
            "Логічний компаратор рівності двох значень (A == B). Працює як з числами, так і з текстом.",
            "Входи: 'a' та 'b' (порівнювані операнди). Вихід: 'result' (булевий результат true або false).",
            "Порівнює операнди 'a' та 'b'. Якщо значення рівні, вихід 'result' стає true, інакше false.",
            "Застосовується для перевірки паролів, верифікації цільових радіоканалів та зупинки конвеєрів при досягненні потрібного лічильника.",
            "Equality comparator (A == B). Evaluates whether two inputs have identical values (supports numbers and strings).",
            "Inputs: 'a' and 'b' (comparison operands). Output: 'result' (boolean true or false).",
            "Compares operands 'a' and 'b'. Emits true on 'result' when they match, otherwise emits false.",
            "Used for password verification, matching incoming radio frequencies, and stopping belts at target count.",
            "Логический компаратор равенства двух значений (A == B). Работает как с числами, так и со строками.",
            "Входы: 'a' и 'b' (сравниваемые операнды). Выход: 'result' (булев результат true или false).",
            "Сравнивает операнды 'a' и 'b'. Если значения равны, выход 'result' становится true, иначе false.",
            "Применяется для проверки паролей, сверки радиоканалов и остановки конвейеров при достижении нужного числа.");

        reg("not_equal",
            "Логічний компаратор нерівності двох значень (A != B).",
            "Входи: 'a' та 'b' (порівнювані операнди). Вихід: 'result' (булевий результат).",
            "Якщо операнди 'a' та 'b' відрізняються, вихід 'result' видає true. Якщо вони рівні — false.",
            "Використовується для детекції відхилень траєкторії, виявлення зміни стану датчиків та сигналізації розсинхронізації.",
            "Inequality comparator (A != B). Checks whether two input values differ.",
            "Inputs: 'a' and 'b' (comparison operands). Output: 'result' (boolean result).",
            "Outputs true on 'result' whenever operand 'a' does not equal 'b'; outputs false if they match.",
            "Used to detect deviation from desired heading, monitor sensor state changes, and alert on desync.",
            "Логический компаратор неравенства двух значений (A != B).",
            "Входы: 'a' и 'b' (сравниваемые операнды). Выход: 'result' (булев результат).",
            "Если операнды 'a' и 'b' различаются, выход 'result' выдает true. Если они равны — false.",
            "Применяется для детекции отклонений курса, фиксации изменения состояния датчиков и сигнализации рассинхрона.");

        reg("greater_than",
            "Числовий компаратор перевірки умови перевищення порогу (A > B).",
            "Входи: 'a' (лівий операнд) та 'b' (правий операнд). Вихід: 'result' (булевий результат).",
            "Порівнює число 'a' з числом 'b'. Якщо 'a' строго більше за 'b', на вихід 'result' подається true, інакше false.",
            "Ідеально для датчиків заповнення резервуарів, контролю температури, перевищення критичної швидкості та дистанцій атаки.",
            "Strict greater-than comparator (A > B). Checks if left operand exceeds right operand.",
            "Inputs: 'a' (left number) and 'b' (right number). Output: 'result' (boolean flag).",
            "Compares numeric values of 'a' and 'b'. Emits true on 'result' if a > b, false otherwise.",
            "Ideal for fluid tank high-level cutoff, speed limit alarms, and minimum standoff distance monitoring.",
            "Числовой компаратор проверки условия превышения порога (A > B).",
            "Входы: 'a' (левый операнд) и 'b' (правый операнд). Выход: 'result' (булев результат).",
            "Сравнивает число 'a' с числом 'b'. Если 'a' строго больше 'b', на выход 'result' подается true, иначе false.",
            "Идеально для датчиков заполнения резервуаров, контроля перегрева, превышения скорости и дистанций атаки.");

        reg("less_than",
            "Числовий компаратор перевірки умови нижнього порогу (A < B).",
            "Входи: 'a' (лівий операнд) та 'b' (правий операнд). Вихід: 'result' (булевий результат).",
            "Порівнює число 'a' з числом 'b'. Якщо 'a' строго менше за 'b', вихід 'result' стає true, інакше false.",
            "Використовується для сповіщення про вичерпання запасів палива або снарядів, низький тиск та наближення до перешкоди.",
            "Strict less-than comparator (A < B). Checks if left operand is below right threshold.",
            "Inputs: 'a' (left number) and 'b' (right number). Output: 'result' (boolean flag).",
            "Compares numeric values of 'a' and 'b'. Emits true on 'result' if a < b, false otherwise.",
            "Used for low ammo/fuel reserve alerts, pressure drop alarms, and obstacle proximity triggers.",
            "Числовой компаратор проверки нижнего порога (A < B).",
            "Входы: 'a' (левый операнд) и 'b' (правый операнд). Выход: 'result' (булев результат).",
            "Сравнивает число 'a' с числом 'b'. Если 'a' строго меньше 'b', выход 'result' становится true, иначе false.",
            "Применяется для оповещения об истощении боезапаса или топлива, низком давлении и сближении с препятствием.");

        reg("and",
            "Логічний вентиль кон'юнкції (Логічне І / AND).",
            "Входи: 'a' та 'b' (логічні сигнали). Вихід: 'result' (булевий результат операції).",
            "Видає true на виході 'result' виключно тоді, коли обидва входи 'a' і 'b' одночасно є істинними (true).",
            "Застосовується у системах дворучного пуску, підтвердження готовності (снаряд заряджено І оператор натиснув вогонь) та захисних блокуваннях.",
            "Logical AND gate. Evaluates conjunction between two conditions.",
            "Inputs: 'a' and 'b' (boolean conditions). Output: 'result' (evaluated boolean result).",
            "Emits true on 'result' strictly when both inputs 'a' and 'b' are simultaneously true.",
            "Used in safety interlocks (e.g. cannon loaded AND operator firing switch active) and multi-sensor confirms.",
            "Логический вентиль конъюнкции (Логическое И / AND).",
            "Входы: 'a' и 'b' (логические сигналы). Выход: 'result' (булев результат операции).",
            "Выдает true на выходе 'result' исключительно тогда, когда оба входа 'a' и 'b' одновременно истинны (true).",
            "Применяется в защитных блокировках (снаряд заряжен И кнопка огня нажата) и подтверждениях готовности узлов.");

        reg("or",
            "Логічний вентиль диз'юнкції (Логічне АБО / OR).",
            "Входи: 'a' та 'b' (логічні сигнали). Вихід: 'result' (булевий результат).",
            "Видає true на виході 'result', якщо хоча б один із входів ('a' або 'b') є істинним.",
            "Використовується для збору аварійних тривог від різних датчиків та ручного або автоматичного увімкнення механізмів.",
            "Logical OR gate. Evaluates disjunction between two conditions.",
            "Inputs: 'a' and 'b' (boolean conditions). Output: 'result' (evaluated boolean result).",
            "Emits true on 'result' if at least one input ('a' or 'b') is true.",
            "Used to combine multiple alarm trip wires and allow dual manual or automatic control of mechanisms.",
            "Логический вентиль дизъюнкции (Логическое ИЛИ / OR).",
            "Входы: 'a' и 'b' (логические сигналы). Выход: 'result' (булев результат).",
            "Выдает true на выходе 'result', если хотя бы один из входов ('a' или 'b') является истинным.",
            "Применяется для объединения сигналов тревоги от разных датчиков и параллельного ручного или авто-пуска.");

        reg("not",
            "Логічний інвертор (Логічне НЕ / NOT).",
            "Вхід: 'value' (вхідний логічний сигнал). Вихід: 'result' (інвертований булевий результат).",
            "Інвертує вхідний стан: перетворює true у false, а false у true.",
            "Застосовується для реалізації нормально замкнутих захисних ланцюгів, вимикачів деактивації та інверсії стану механізмів.",
            "Logical NOT inverter. Flips incoming truth values.",
            "Input: 'value' (incoming boolean signal). Output: 'result' (inverted boolean output).",
            "Reverses the logic level: converts true to false, and false to true.",
            "Used for normally-closed safety loops, kill-switches, and inverted mechanism drives.",
            "Логический инвертор (Логическое НЕ / NOT).",
            "Вход: 'value' (входной логический сигнал). Выход: 'result' (инвертированный булев результат).",
            "Инвертирует входное состояние: превращает true в false, а false в true.",
            "Применяется для нормально-замкнутых цепей безопасности, деактиваторов и инверсии состояния механизмов.");

        reg("if",
            "Умовний мультиплексор розгалуження (Умова IF / THEN / ELSE).",
            "Входи: 'condition' (булева умова), 'true_val' (значення при true) та 'false_val' (значення при false). Вихід: 'result'.",
            "Якщо 'condition' має значення true, на вихід 'result' транслюється 'true_val'. Якщо condition false — на вихід надходить 'false_val'.",
            "Ключовий елемент схем автоматизації: вибір цільової швидкості залежно від датчика, перемикання режимів день/ніч, аварійне скидання.",
            "Conditional multiplexer (IF / THEN / ELSE router). Selects between two data streams.",
            "Inputs: 'condition' (boolean flag), 'true_val' (passed when true), and 'false_val' (passed when false). Output: 'result'.",
            "When 'condition' evaluates to true, routes 'true_val' to 'result'. Otherwise, routes 'false_val'.",
            "Fundamental routing block: dynamic speed selection, day/night mode switching, and fail-safe fallback values.",
            "Условный мультиплексор ветвления (Условие IF / THEN / ELSE).",
            "Входы: 'condition' (булево условие), 'true_val' (значение при true) и 'false_val' (значение при false). Выход: 'result'.",
            "Если 'condition' равно true, на выход 'result' транслируется 'true_val'. Если condition false — на выход идет 'false_val'.",
            "Ключевой элемент автоматики: выбор рабочей скорости по датчику, переключение режимов день/ночь, аварийный сброс.");

        reg("add",
            "Арифметичний суматор двох чисел (A + B).",
            "Входи: 'a' та 'b' (числа для додавання). Вихід: 'result' (арифметична сума).",
            "Обчислює математичну суму входів 'a' та 'b'. Якщо результат є цілим числом, виводить його без зайвих десяткових знаків.",
            "Використовується для зміщення координат цілей, підсумовування таймерів та обчислення загальної кількості ресурсів.",
            "Arithmetic adder (A + B). Sums two numeric values.",
            "Inputs: 'a' and 'b' (numbers to add). Output: 'result' (arithmetic sum).",
            "Calculates mathematical sum of 'a' and 'b'. Formats whole numbers cleanly without trailing zeroes.",
            "Used for coordinate offset adjustment, accumulating timers, and aggregating total resource counts.",
            "Арифметический сумматор двух чисел (A + B).",
            "Входы: 'a' и 'b' (числа для сложения). Выход: 'result' (арифметическая сумма).",
            "Вычисляет математическую сумму входов 'a' и 'b'. Если результат целый, форматирует без лишних знаков.",
            "Применяется для смещения координат целей, суммирования таймеров и подсчета общего количества ресурсов.");

        reg("subtract",
            "Арифметичний віднімач чисел (A - B).",
            "Входи: 'a' (зменшуване) та 'b' (від'ємник). Вихід: 'result' (різниця A - B).",
            "Віднімає значення входу 'b' від входу 'a' та миттєво передає різницю на вихід 'result'.",
            "Використовується для розрахунку перепаду висоти (dy = target_y - my_y), обчислення похибки регулювання та дельти координат.",
            "Arithmetic subtractor (A - B). Computes delta between two numbers.",
            "Inputs: 'a' (minuend) and 'b' (subtrahend). Output: 'result' (difference A - B).",
            "Subtracts 'b' from 'a' and emits the difference on 'result'.",
            "Used to calculate vertical height deltas (dy = y_target - y_cannon), control loop error offsets, and distance deltas.",
            "Арифметический вычитатель чисел (A - B).",
            "Входы: 'a' (уменьшаемое) и 'b' (вычитаемое). Выход: 'result' (разность A - B).",
            "Вычитает значение входа 'b' из входа 'a' и передает разность на выход 'result'.",
            "Применяется для расчета перепада высоты (dy = target_y - my_y), ошибки регулирования и дельты координат.");

        reg("multiply",
            "Арифметичний помножувач чисел (A × B).",
            "Входи: 'a' та 'b' (числові множники). Вихід: 'result' (добуток).",
            "Перемножує значення входів 'a' та 'b' і виводить розрахований добуток на 'result'.",
            "Застосовується для масштабування коефіцієнтів PID-регуляторів, перерахунку одиниць вимірювання (секунди в тіки) та обчислення потужності.",
            "Arithmetic multiplier (A × B). Scales numbers together.",
            "Inputs: 'a' and 'b' (multiplier factors). Output: 'result' (calculated product).",
            "Multiplies values on 'a' and 'b' and outputs the product onto 'result'.",
            "Used to scale PID control loop gains, convert physical units (seconds to ticks), and calculate mechanical power.",
            "Арифметический умножитель чисел (A × B).",
            "Входы: 'a' и 'b' (числовые множители). Выход: 'result' (произведение).",
            "Перемножает значения входов 'a' и 'b' и выводит рассчитанное произведение на 'result'.",
            "Применяется для масштабирования коэффициентов регуляторов, пересчета единиц измерения (секунды в тики) и мощности.");

        reg("divide",
            "Арифметичний дільник чисел (A ÷ B) з вбудованим захистом від ділення на нуль.",
            "Входи: 'a' (ділене) та 'b' (дільник). Вихід: 'result' (частка A / B).",
            "Ділить число 'a' на число 'b'. У разі ділення на нуль (b == 0) безпечно повертає 0.0 без помилок виконання.",
            "Використовується для нормалізації швидкостей, розрахунку процентного заповнення сховищ та пропорційного керування.",
            "Arithmetic divider (A ÷ B) with built-in divide-by-zero protection.",
            "Inputs: 'a' (dividend) and 'b' (divisor). Output: 'result' (quotient A / B).",
            "Divides 'a' by 'b'. If 'b' is 0, safely returns 0.0 without throwing runtime exceptions.",
            "Used for speed normalization, tank fill percentage calculations, and proportional split logic.",
            "Арифметический делитель чисел (A ÷ B) со встроенной защитой от деления на ноль.",
            "Входы: 'a' (делимое) и 'b' (делитель). Выход: 'result' (частное A / B).",
            "Делит число 'a' на число 'b'. При делении на ноль (b == 0) безопасно возвращает 0.0 без сбоев схемы.",
            "Применяется для нормализации скоростей, расчета процента заполнения хранилищ и пропорционального деления.");

        reg("floor",
            "Математичне округлення числа вниз до найближчого меншого цілого (Math.floor).",
            "Вхід: 'number' (вхідне число з рухомою комою). Вихід: 'result' (округлене ціле число).",
            "Відсікає дробову частину числа у бік мінус нескінченності, повертаючи найбільше ціле число <= number.",
            "Необхідно для перетворення координат блоків, округлення лічильників предметів та індексації масивів.",
            "Floor function (Math.floor). Rounds a floating-point number downward to the nearest integer.",
            "Input: 'number' (floating-point number). Output: 'result' (floored integer).",
            "Discards fractional parts towards negative infinity, returning the greatest integer <= number.",
            "Essential for converting exact entity coordinates to block grid positions, inventory rounding, and array indexing.",
            "Математическое округление числа вниз до ближайшего меньшего целого (Math.floor).",
            "Вход: 'number' (входное число с плавающей запятой). Выход: 'result' (округленное целое число).",
            "Отсекает дробную часть числа в сторону минус бесконечности, возвращая наибольшее целое число <= number.",
            "Необходимо для перевода координат в координаты сетки блоков, округления предметов и индексации массивов.");

        reg("sqrt",
            "Математичний квадратний корінь (√x).",
            "Вхід: 'number' (невід'ємне число). Вихід: 'result' (обчислений корінь).",
            "Обчислює квадратний корінь з переданого числа 'number'. Для від'ємних чисел безпечно повертає 0.0.",
            "Використовується у розрахунках теореми Піфагора, модуля швидкості, векторної довжини та балістичних формулах.",
            "Square root function (√x). Computes square root of non-negative values.",
            "Input: 'number' (non-negative number). Output: 'result' (evaluated square root).",
            "Calculates the square root of 'number'. Safely returns 0.0 for negative numbers.",
            "Used in Pythagorean theorem calculations, speed magnitude solving, vector lengths, and ballistics.",
            "Математический квадратный корень (√x).",
            "Вход: 'number' (неотрицательное число). Выход: 'result' (вычисленный корень).",
            "Вычисляет квадратный корень из переданного числа 'number'. Для отрицательных чисел безопасно возвращает 0.0.",
            "Применяется в расчетах теоремы Пифагора, модуля скорости, длины векторов и баллистических уравнениях.");

        reg("square",
            "Піднесення числа до квадрата (x²).",
            "Вхід: 'number' (вхідне число). Вихід: 'result' (квадрат числа).",
            "Множить число 'number' саме на себе (number * number) та подає результат на 'result'.",
            "Незамінний вузол для евклідових геометричних розрахунків відстаней, кінетичної енергії та параболічних траєкторій.",
            "Square power function (x²). Multiplies a number by itself.",
            "Input: 'number' (input number). Output: 'result' (squared result).",
            "Multiplies 'number' by itself (number * number) and outputs the product onto 'result'.",
            "Indispensable for Euclidean distance formulas, kinetic energy calculations, and parabolic trajectories.",
            "Возведение числа в квадрат (x²).",
            "Вход: 'number' (входное число). Выход: 'result' (квадрат числа).",
            "Умножает число 'number' само на себя (number * number) и подает результат на выход 'result'.",
            "Незаменимый узел для евклидовых геометрических расчетов расстояний, кинетической энергии и баллистики.");

        reg("abs",
            "Обчислення абсолютного значення числа (|x| / Модуль).",
            "Вхід: 'number' (число з будь-яким знаком). Вихід: 'result' (невід'ємний модуль числа).",
            "Знімає від'ємний знак: якщо число від'ємне, перетворює його на додатне. Додатні числа залишає без змін.",
            "Використовується для визначення величини похибки без урахування напрямку, порівняння зон толерантності та регуляторів.",
            "Absolute value function (|x| / Modulus). Strips the negative sign from numbers.",
            "Input: 'number' (signed number). Output: 'result' (non-negative magnitude).",
            "Eliminates negative signs: converts negative numbers to positive, leaving positive numbers untouched.",
            "Used to measure control error magnitude regardless of sign, deadband tolerance checks, and throttle limits.",
            "Вычисление абсолютного значения числа (|x| / Модуль).",
            "Вход: 'number' (число с любым знаком). Выход: 'result' (неотрицательный модуль числа).",
            "Снимает отрицательный знак: отрицательные числа делает положительными, положительные оставляет без изменений.",
            "Применяется для определения величины ошибки без учета знака, проверки зон допуска и регуляторов.");

        reg("invert",
            "Математична зміна знака числа на протилежний (-x).",
            "Вхід: 'number' (числове значення). Вихід: 'result' (число з протилежним знаком).",
            "Множить вхідне число 'number' на -1, інвертуючи його знак.",
            "Ідеально для швидкого реверсу напрямку руху сервоприводів, зміни знака відхилення та інверсії векторних координат.",
            "Sign inverter (-x). Flips the mathematical sign of an incoming number.",
            "Input: 'number' (numeric value). Output: 'result' (negated number).",
            "Multiplies 'number' by -1, effectively flipping positive values to negative and vice-versa.",
            "Ideal for reversing servo rotational direction ratios, flipping steering offsets, and inverting vectors.",
            "Математическое изменение знака числа на противоположный (-x).",
            "Вход: 'number' (числовое значение). Выход: 'result' (число с противоположным знаком).",
            "Умножает входное число 'number' на -1, инвертируя его знак.",
            "Идеально для реверса направления вращения сервоприводов, смены знака отклонения и инверсии векторов.");

        reg("random",
            "Генератор псевдовипадкових чисел у заданому діапазоні [min .. max].",
            "Входи: 'min' (мінімальна межа) та 'max' (максимальна межа). Вихід: 'result' (випадкове число з рухомою комою).",
            "Кожен такт комп'ютера генерує нове рівномірно розподілене число між 'min' та 'max'.",
            "Застосовується для випадкових патрульних маршрутів дронів, розкиду артилерійського вогню, затримок та симуляцій перешкод.",
            "Pseudorandom number generator over the range [min .. max].",
            "Inputs: 'min' (lower limit) and 'max' (upper limit). Output: 'result' (random double-precision number).",
            "Generates a new uniformly distributed random floating-point number between 'min' and 'max' each computer tick.",
            "Used for autonomous patrol route randomization, randomized artillery fire dispersion, and simulation jitter.",
            "Генератор псевдослучайных чисел в заданном диапазоне [min .. max].",
            "Входы: 'min' (нижняя граница) и 'max' (верхняя граница). Выход: 'result' (случайное число с плавающей запятой).",
            "Каждый такт компьютера генерирует новое равномерно распределенное число между 'min' и 'max'.",
            "Применяется для случайных маршрутов патрулирования, разброса артиллерийского огня и симуляции помех.");

        reg("sin",
            "Тригонометричний синус кута (sin). Працює з кутами у градусах (0° .. 360°).",
            "Вхід: 'number' (кут у градусах). Вихід: 'result' (значення синуса від -1.0 до 1.0).",
            "Переводить вхідний кут із градусів у радіани та обчислює Math.sin(radians).",
            "Використовується для гармонійних коливань, генерації плавних траєкторій, розрахунку вертикальних зміщень та анімацій.",
            "Trigonometric sine function (sin). Operates on angles in degrees (0° .. 360°).",
            "Input: 'number' (angle in degrees). Output: 'result' (sine value between -1.0 and 1.0).",
            "Converts the angle from degrees to radians and evaluates Math.sin(radians).",
            "Used for harmonic oscillation, smooth path generation, vertical displacement calculations, and animations.",
            "Тригонометрический синус угла (sin). Работает с углами в градусах (0° .. 360°).",
            "Вход: 'number' (угол в градусах). Выход: 'result' (значение синуса от -1.0 до 1.0).",
            "Переводит входной угол из градусов в радианы и вычисляет Math.sin(radians).",
            "Применяется для гармонических колебаний, генерации плавных траекторий, расчета вертикальных смещений и анимаций.");

        reg("cos",
            "Тригонометричний косинус кута (cos). Працює з кутами у градусах (0° .. 360°).",
            "Вхід: 'number' (кут у градусах). Вихід: 'result' (значення косинуса від -1.0 до 1.0).",
            "Переводить вхідний кут із градусів у радіани та обчислює Math.cos(radians).",
            "Використовується для розрахунку горизонтальних проєкцій векторів руху, руху по колу та навігації.",
            "Trigonometric cosine function (cos). Operates on angles in degrees (0° .. 360°).",
            "Input: 'number' (angle in degrees). Output: 'result' (cosine value between -1.0 and 1.0).",
            "Converts the angle from degrees to radians and evaluates Math.cos(radians).",
            "Used for horizontal forward vector projections, circular movement paths, and nautical navigation.",
            "Тригонометрический косинус угла (cos). Работает с углами в градусах (0° .. 360°).",
            "Вход: 'number' (угол в градусах). Выход: 'result' (значение косинуса от -1.0 до 1.0).",
            "Переводит входной угол из градусов в радианы и вычисляет Math.cos(radians).",
            "Применяется для расчета горизонтальных проекций векторов движения, движения по кругу и навигации.");

        reg("tan",
            "Тригонометричний тангенс кута (tan). Працює з кутами у градусах.",
            "Вхід: 'number' (кут у градусах). Вихід: 'result' (значення тангенса).",
            "Переводить кут у радіани та обчислює відношення протилежного катета до прилеглого (Math.tan).",
            "Застосовується у розрахунках кутів підйому стволів гармат, проєкціях перспектив та балістичних рівняннях.",
            "Trigonometric tangent function (tan). Operates on angles in degrees.",
            "Input: 'number' (angle in degrees). Output: 'result' (evaluated tangent value).",
            "Converts degrees to radians and calculates the ratio of opposite to adjacent sides (Math.tan).",
            "Applied in cannon elevation angle calculations, perspective projection math, and ballistic solving.",
            "Тригонометрический тангенс угла (tan). Работает с углами в градусах.",
            "Вход: 'number' (угол в градусах). Выход: 'result' (значение тангенса).",
            "Переводит угол в радианы и вычисляет отношение противолежащего катета к прилежащему (Math.tan).",
            "Применяется в расчетах углов подъема орудийных стволов, проекциях перспективы и баллистике.");

        reg("ctg",
            "Тригонометричний котангенс кута (ctg = 1 / tan). Працює з кутами у градусах.",
            "Вхід: 'number' (кут у градусах). Вихід: 'result' (значення котангенса).",
            "Обчислює обернене значення тангенса (1.0 / Math.tan(radians)) з перевіркою на нуль.",
            "Використовується в аналітичній геометрії, розрахунках тріангуляції та спеціалізованих балістичних формулах.",
            "Trigonometric cotangent function (ctg = 1 / tan). Operates on angles in degrees.",
            "Input: 'number' (angle in degrees). Output: 'result' (evaluated cotangent value).",
            "Evaluates the reciprocal of tangent (1.0 / Math.tan(radians)) with zero-division safety.",
            "Used in analytic geometry, triangulation surveying, and specialized ballistics algorithms.",
            "Тригонометрический котангенс угла (ctg = 1 / tan). Работает с углами в градусах.",
            "Вход: 'number' (угол в градусах). Выход: 'result' (значение котангенса).",
            "Вычисляет обратное значение тангенса (1.0 / Math.tan(radians)) с проверкой деления на ноль.",
            "Применяется в аналитической геометрии, триангуляции и специализированных формулах баллистики.");

        reg("atan2",
            "Чотириквадрантний арктангенс двох координат вектора Y та X (Math.atan2).",
            "Входи: 'y' (вертикальна складова) та 'x' (горизонтальна складова). Вихід: 'result' (кут у градусах від -180° до 180°).",
            "Обчислює кут напрямку вектора (x, y) у градусах за допомогою Math.toDegrees(Math.atan2(y, x)).",
            "Критично важливий вузол для розрахунку курсу наведення турелей, орієнтації сервоприводів та навігації дронів.",
            "Four-quadrant inverse tangent (atan2). Resolves the directional angle of a 2D vector (x, y).",
            "Inputs: 'y' (vertical component) and 'x' (horizontal component). Output: 'result' (angle in degrees from -180° to 180°).",
            "Calculates the true directional heading angle of vector (x, y) via Math.toDegrees(Math.atan2(y, x)).",
            "Essential building block for calculating turret lead headings, servo aim angles, and drone pathfinding.",
            "Четырехквадрантный арктангенс двух координат вектора Y и X (Math.atan2).",
            "Входы: 'y' (вертикальная составляющая) и 'x' (горизонтальная составляющая). Выход: 'result' (угол в градусах от -180° до 180°).",
            "Вычисляет угол направления вектора (x, y) в градусах с помощью Math.toDegrees(Math.atan2(y, x)).",
            "Критически важный узел для расчета курса наведения турелей, ориентации сервоприводов и навигации дронов.");

        reg("degree_vector",
            "Обчислювач найкоротшої кутової різниці між двома кутами в градусах (b - a).",
            "Входи: 'a' (початковий кут) та 'b' (цільовий кут). Вихід: 'result' (найкоротша кутова дельта від -180° до 180°).",
            "Обчислює різницю (b - a) та нормалізує результат до діапазону [-180° .. 180°] через Mth.wrapDegrees.",
            "Необхідний для ПІД-регуляторів повертання турелей: показує, у який бік швидше довернути лафет (за чи проти годинникової стрілки).",
            "Shortest angular delta resolver between two angles in degrees (b - a).",
            "Inputs: 'a' (reference angle) and 'b' (target angle). Output: 'result' (shortest wrapped angular delta from -180° to 180°).",
            "Calculates difference (b - a) and wraps the angle cleanly into [-180° .. 180°] via Mth.wrapDegrees.",
            "Indispensable for turret PID aim loops: indicates whether clockwise or counterclockwise turn is shorter.",
            "Вычислитель кратчайшей угловой разницы между двумя углами в градусах (b - a).",
            "Входы: 'a' (исходный угол) и 'b' (целевой угол). Выход: 'result' (кратчайшая угловая дельта от -180° до 180°).",
            "Вычисляет разность (b - a) и нормализует результат к диапазону [-180° .. 180°] через Mth.wrapDegrees.",
            "Необходим для ПИД-регуляторов наведения турелей: определяет кратчайшее направление поворота лафета.");

        reg("pos_to_rot",
            "Перетворювач координат двох точок у просторові кути наведення (Yaw та Pitch).",
            "Входи: 'x', 'y', 'z' (джерело) та 'x_end', 'y_end', 'z_end' (ціль). Виходи: 'yaw' (компасний курс: 0° = північ, 90° = схід, 180° = південь, -90° = захід) та 'pitch' (+ = ціль вище, - = нижче).",
            "Рахує вектор від джерела до цілі. Ті самі кути видають Gyroscope, Helmet Rotation та Cannon Rot, тож їх можна просто віднімати.",
            "Основний компонент автонаведення: спрямовує гармати Create Big Cannons, сервопідшипники та камери прямо на координати цілі.",
            "Position to aim angles converter. Solves 3D heading yaw and elevation pitch between two points.",
            "Inputs: 'x', 'y', 'z' (source) and 'x_end', 'y_end', 'z_end' (target). Outputs: 'yaw' (compass heading: 0° = North, 90° = East, 180° = South, -90° = West) and 'pitch' (+ = target above, - = below).",
            "Computes the vector from source to target. Gyroscope, Helmet Rotation and Cannon Rot use the same angles, so you can subtract them directly.",
            "Primary aiming block: commands Create Big Cannons mounts, servo bearings, and cameras directly at target coordinates.",
            "Преобразователь координат двух точек в пространственные углы наведения (Yaw и Pitch).",
            "Входы: 'x', 'y', 'z' (источник) и 'x_end', 'y_end', 'z_end' (цель). Выходы: 'yaw' (компасный курс: 0° = север, 90° = восток, 180° = юг, -90° = запад) и 'pitch' (+ = цель выше, - = ниже).",
            "Считает вектор от источника к цели. Те же углы выдают Gyroscope, Helmet Rotation и Cannon Rot, поэтому их можно просто вычитать.",
            "Основной компонент автонаведения: направляет лафеты Create Big Cannons, сервоподшипники и камеры прямо на координаты цели.");

        reg("rot_to_pos",
            "Проєктор точки у просторі за кутами орієнтації (Yaw, Pitch) та дистанцією.",
            "Входи: 'yaw' (азимут), 'pitch' (піднесення), 'distance' (відстань) та базова точка 'x', 'y', 'z'. Виходи: 'x_out', 'y_out', 'z_out'.",
            "Проєктує точку вперед від вихідних координат (x, y, z) у напрямку заданих кутів на вказану відстань блоків.",
            "Використовується для передбачення положення рухомих цілей (випередження), розрахунку кінця ствола гармати та побудови 3D траєкторій.",
            "Rotation to spatial point projector. Projects target coordinates given heading angles and standoff distance.",
            "Inputs: 'yaw', 'pitch', 'distance', and base point 'x', 'y', 'z'. Outputs: 'x_out', 'y_out', 'z_out' (projected coordinates).",
            "Traces forward from baseline coordinates (x, y, z) along yaw and pitch angles by 'distance' blocks.",
            "Used to compute lead aim points for moving targets, locate barrel muzzle positions, and plot 3D flight paths.",
            "Проектор точки в пространстве по углам ориентации (Yaw, Pitch) и дистанции.",
            "Входы: 'yaw' (азимут), 'pitch' (подъем), 'distance' (дистанция) и базовая точка 'x', 'y', 'z'. Выходы: 'x_out', 'y_out', 'z_out'.",
            "Проецирует точку вперед от исходных координат (x, y, z) по углам yaw и pitch на заданное расстояние блоков.",
            "Применяется для упреждения движущихся целей, расчета среза ствола орудия и построения пространственных траекторий.");

        reg("distance",
            "Обчислювач прямої евклідової просторової відстані між двома тривимірними точками.",
            "Входи: 'x1', 'y1', 'z1' (точка 1) та 'x2', 'y2', 'z2' (точка 2). Вихід: 'distance' (відстань у блоках).",
            "Розраховує довжину 3D відрізка за формулою: sqrt((x2-x1)² + (y2-y1)² + (z2-z1)²).",
            "Подає точну дистанцію на ноду балістики cannon_ballistics, контролює радіус дії зброї та спрацьовування датчиків наближення.",
            "3D Euclidean distance calculator. Computes straight-line distance between two world points.",
            "Inputs: 'x1', 'y1', 'z1' (point 1) and 'x2', 'y2', 'z2' (point 2). Output: 'distance' (distance in blocks).",
            "Evaluates the 3D distance equation: sqrt((x2-x1)² + (y2-y1)² + (z2-z1)²).",
            "Feeds horizontal and total distance into cannon_ballistics, enforces weapon range gates, and proximity triggers.",
            "Вычислитель прямого евклидова пространственного расстояния между двумя трехмерными точками.",
            "Входы: 'x1', 'y1', 'z1' (точка 1) и 'x2', 'y2', 'z2' (точка 2). Выход: 'distance' (дистанция в блоках).",
            "Рассчитывает длину 3D отрезка по формуле: sqrt((x2-x1)² + (y2-y1)² + (z2-z1)²).",
            "Передает точную дистанцию на ноду баллистики cannon_ballistics, контролирует дальность оружия и датчики сближения.");

        reg("pid",
            "PID-регулятор: плавно доводить значення до цілі без розгойдування (стабілізація, автопілот, наведення).",
            "Входи: 'target', 'current', 'kp', 'ki', 'kd', 'min', 'max', 'angle', 'reset'. Виходи: 'output' (керуючий сигнал) та 'error'.",
            "Раз на тік рахує помилку = 'target' - 'current' і видає Kp × помилка + накопичений Ki-інтеграл + Kd × швидкість зміни помилки. 'min'/'max' обмежують вихід та інтеграл, 'angle' загортає помилку в -180..180.",
            "Почни з 'kp' (решта 0), збільшуй, поки не з'явиться розгойдування, потім додай трохи 'kd'; 'ki' лише якщо лишається стала похибка. Для ракети: 'yaw' з Гіро цілі → 'target', 'output' → сервопривід керма.",
            "PID controller: smoothly drives a value to its target without oscillation (stabilization, autopilot, guidance).",
            "Inputs: 'target', 'current', 'kp', 'ki', 'kd', 'min', 'max', 'angle', 'reset'. Outputs: 'output' (control signal) and 'error'.",
            "Once per tick it computes error = 'target' - 'current' and outputs Kp × error + accumulated Ki integral + Kd × error rate. 'min'/'max' limit the output and integral, 'angle' wraps the error into -180..180.",
            "Start with 'kp' only, raise it until it starts to oscillate, then add a little 'kd'; use 'ki' only if a steady offset remains. For a missile: Gyro Target 'yaw' → 'target', 'output' → rudder servo.",
            "PID-регулятор: плавно доводит значение до цели без раскачки (стабилизация, автопилот, наведение).",
            "Входы: 'target', 'current', 'kp', 'ki', 'kd', 'min', 'max', 'angle', 'reset'. Выходы: 'output' (управляющий сигнал) и 'error'.",
            "Раз в тик считает ошибку = 'target' - 'current' и выдает Kp × ошибка + накопленный Ki-интеграл + Kd × скорость изменения ошибки. 'min'/'max' ограничивают выход и интеграл, 'angle' заворачивает ошибку в -180..180.",
            "Начни с 'kp' (остальное 0), увеличивай, пока не появится раскачка, затем добавь немного 'kd'; 'ki' только если остается постоянная ошибка. Для ракеты: 'yaw' с Гиро цели → 'target', 'output' → сервопривод руля.");

        reg("text_join",
            "Вузол конкатенації двох текстових рядків у єдине повідомлення (text1 + text2).",
            "Входи: 'text1' (початковий текст) та 'text2' (приєднуваний фрагмент). Вихід: 'value' (об'єднаний рядок).",
            "З'єднує два текстові фрагменти разом без додаткових символів та миттєво оновлює вихідний рядок 'value'.",
            "Застосовується для формування радіоповідомлень (канал + дані), складання динамічних рядків для Display Board та TTS фрази.",
            "Text string concatenator. Joins two text fragments into a single combined string (text1 + text2).",
            "Inputs: 'text1' (initial text) and 'text2' (suffix text to append). Output: 'value' (concatenated string).",
            "Fuses 'text1' and 'text2' together into a unified character sequence and emits it on 'value'.",
            "Used to construct structured radio packets (prefix + payload), format multi-part Display Board lines, and TTS messages.",
            "Узел конкатенации двух текстовых строк в единое сообщение (text1 + text2).",
            "Входы: 'text1' (начальный текст) и 'text2' (присоединяемый фрагмент). Выход: 'value' (объединенная строка).",
            "Соединяет два текстовых фрагмента вместе без дополнительных символов и передает на выход 'value'.",
            "Применяется для формирования радиосообщений, составления строк для Display Board и фраз синтеза речи.");

        reg("text_split",
            "Вузол розбиття текстового рядка за роздільником із вилученням фрагмента за індексом.",
            "Входи: 'text' (вхідний текст), 'separator' (роздільник) та 'part_number' (індекс частини, від 0). Вихід: 'value'.",
            "Розбиває рядок 'text' за роздільником 'separator' та повертає фрагмент під номером 'part_number'.",
            "Незамінний інструмент парсингу радіопакетів типу 'CMD:150:42', розділення списків координат та декодування телеметрії.",
            "String tokenizer and splitter. Extracts a specific delimited segment from text.",
            "Inputs: 'text' (source text), 'separator' (delimiter), and 'part_number' (0-based segment index). Output: 'value'.",
            "Splits 'text' by 'separator' and retrieves the fragment designated by 'part_number'.",
            "Indispensable for parsing serialized radio packets such as 'CMD:150:42', parsing coordinate lists, and decoding telemetry.",
            "Узел разбиения текстовой строки по разделителю с извлечением фрагмента по индексу.",
            "Входы: 'text' (исходный текст), 'separator' (разделитель) и 'part_number' (индекс части, от 0). Выход: 'value'.",
            "Разбивает строку 'text' по разделителю 'separator' и возвращает фрагмент под номером 'part_number'.",
            "Незаменимый инструмент парсинга радиопакетов вроде 'CMD:150:42', разделения списков координат и телеметрии.");

        reg("signal",
            "Бездротовий радіоприймач сигналів із віртуального радіоефіру на заданому каналі.",
            "Вхід: 'channel' (номер радіоканалу від 0 до 255). Вихід: 'value' (останнє отримане повідомлення).",
            "Слухає радіоефір у поточному вимірі через RadioNetworkManager та виводить прийняті дані на порт 'value'.",
            "Дозволяє приймати телеметрію від віддалених дронів, сигнали аварійних радіомаяків та команди диспетчера бази.",
            "Wireless radio packet receiver. Monitors a virtual radio frequency channel for incoming broadcast traffic.",
            "Input: 'channel' (channel number from 0 to 255). Output: 'value' (latest received payload message).",
            "Listens to broadcast traffic in the dimension via RadioNetworkManager and updates 'value' when a packet arrives.",
            "Enables receiving remote drone telemetry, SOS emergency beacon alerts, and command dispatcher instructions.",
            "Беспроводной радиоприемник сигналов из виртуального радиоэфира на заданном канале.",
            "Вход: 'channel' (номер радиоканала от 0 до 255). Выход: 'value' (последнее полученное сообщение).",
            "Слушает радиоэфир в текущем измерении через RadioNetworkManager и передает данные на порт 'value'.",
            "Позволяет принимать телеметрию от дронов, сигналы аварийных радиомаяков и команды удаленного диспетчера.");

        reg("antenna_output",
            "Бездротовий радіопередавач пакетів у віртуальний ефір через антену комп'ютера.",
            "Входи: 'channel' (радіоканал від 0 до 255), 'message' (повідомлення для відправки) та 'event' (дозвіл на трансляцію). Виходів немає.",
            "При переході 'event' у true транслює повідомлення 'message' на каналі 'channel' у радіусі дії антени комп'ютера.",
            "Використовується для дистанційного керування турелями, передачі команд на відкриття воріт та координації мереж машин.",
            "Wireless radio transmitter. Broadcasts data packets across the virtual radio spectrum via computer antenna.",
            "Inputs: 'channel' (channel number from 0 to 255), 'message' (payload data), and 'event' (transmit pulse). Has no outputs.",
            "When 'event' is true, transmits 'message' over 'channel' within the range determined by the computer antenna mast.",
            "Used to remotely command turrets, transmit gate opening trigger packets, and coordinate multi-vehicle networks.",
            "Беспроводной радиопередатчик пакетов в виртуальный эфир через антенну компьютера.",
            "Входы: 'channel' (радиоканал от 0 до 255), 'message' (сообщение для отправки) и 'event' (разрешение на передачу). Выходов нет.",
            "При переходе 'event' в true транслирует сообщение 'message' на канале 'channel' в радиусе действия антенны.",
            "Применяется для дистанционного управления турелями, передачи команд открытия ворот и координации машин.");

        reg("jammer",
            "Генератор радіоелектронних перешкод (РЕБ / Радіоглушник).",
            "Входи: 'start' (перший канал, від 0 до 255), 'end' (останній канал, від 0 до 255) та 'event' (дозвіл роботи). Виходів немає.",
            "Коли на вході 'event' є true, повністю глушить проходження радіосигналів у діапазоні від 'start' до 'end' навколо комп'ютера.",
            "Встановлюється на базах та бойових машинах для захисту від радіокерованих ракет, перехоплення дронів та радіодиверсій.",
            "Radio frequency spectrum jammer (Electronic Countermeasures / ECM).",
            "Inputs: 'start' (first channel, 0 to 255), 'end' (last channel, 0 to 255), and 'event' (jamming enable switch). Has no outputs.",
            "While 'event' is true, suppresses all wireless radio communication across the specified channel spectrum in range.",
            "Installed on bases and combat vehicles to disrupt enemy radio-guided ordnance, ground hostile drones, and counter hacks.",
            "Генератор радиоэлектронных помех (РЭБ / Радиоглушитель).",
            "Входы: 'start' (первый канал, от 0 до 255), 'end' (последний канал, от 0 до 255) и 'event' (включение глушения). Выходов нет.",
            "Когда на входе 'event' присутствует true, полностью блокирует радиосигналы в диапазоне от 'start' до 'end' вокруг компьютера.",
            "Устанавливается на базах и боевой технике для защиты от радиоуправляемых ракет, перехвата дронов и радиодиверсий.");

        reg("active_target",
            "Зчитувач координат захопленої цілі з підключеного контролера радара (Create Radars Network Controller).",
            "Не має входів. Виходи: 'x', 'y', 'z' (координати цілі) та 'name' (ідентифікатор або тип об'єкта).",
            "Безпосередньо зчитує поточну активну ціль із мережевого контролера радара у режимі реального часу.",
            "Подає цільові координати на ноди pos_to_rot та cannon_ballistics для автоматичного захоплення та супроводу вогнем.",
            "Active radar target telemetry extractor from connected Create Radars Network Controller.",
            "Has no inputs. Outputs: 'x', 'y', 'z' (target 3D coordinates) and 'name' (target identifier or type).",
            "Extracts the currently locked radar track from the linked Radar Network Controller in real time.",
            "Feeds target coordinates into pos_to_rot and cannon_ballistics for fully automated target acquisition and fire tracking.",
            "Считыватель координат захваченной цели с контроллера радара (Create Radars Network Controller).",
            "Не имеет входов. Выходы: 'x', 'y', 'z' (координаты цели) и 'name' (идентификатор или тип объекта).",
            "Напрямую считывает текущую активную цель из сетевого контроллера радара в реальном времени.",
            "Передает целевые координаты на ноды pos_to_rot и cannon_ballistics для автоматического захвата и ведения огня.");

        reg("detected_objects",
            "Зчитувач списку виявлених радіолокаційних контактів із контролера радара за індексом.",
            "Входи: 'index' (індекс цілі у списку), 'name' (необов'язковий фільтр за назвою). Виходи: 'x', 'y', 'z' (координати цілі), 'name' (ім'я) та 'count' (загальна кількість цілей).",
            "Зчитує контакт під номером 'index' зі списку виявлених радаром об'єктів та повідомляє повну кількість контактів 'count'.",
            "Дозволяє перебирати всі цілі у повітрі або на землі циклом, обирати найближчу загрозу або відтворювати тактичну карту на екрані.",
            "Radar contacts track table iterator from connected Create Radars Network Controller.",
            "Inputs: 'index' (contact list slot), 'name' (optional name filter). Outputs: 'x', 'y', 'z' (coordinates), 'name' (label), and 'count' (total detected objects).",
            "Queries the radar track table at 'index' and returns total contact count via 'count'.",
            "Enables iterating all airborne or ground contacts in a loop, selecting highest-threat targets, or rendering a tactical radar HUD.",
            "Считыватель списка обнаруженных радиолокационных контактов с контроллера радара по индексу.",
            "Входы: 'index' (индекс цели в списке), 'name' (необязательный фильтр по имени). Выходы: 'x', 'y', 'z' (координаты цели), 'name' (имя) и 'count' (общее число целей).",
            "Считывает контакт под номером 'index' из списка обнаруженных радаром объектов и сообщает общее количество контактов 'count'.",
            "Позволяет перебирать все цели в цикле, выбирать ближайшую угрозу и отображать тактическую карту на экране.");

        reg("custom_target",
            "Вузол передачі призначеної цілі у контролер радара Create Radars.",
            "Входи: 'x', 'y', 'z' (координати цілі), 'name' (назва) та 'event' (дозвіл на запис). Виходів немає.",
            "При отриманні true на вході 'event' передає задані координати та назву цілі у контролер радара як пріоритетну ціль.",
            "Використовується для позначення координат від пілота, ручного наведення з оптичного візира шолома або передачі міток між базами.",
            "Designated target transmitter to Create Radars Network Controller.",
            "Inputs: 'x', 'y', 'z' (target coordinates), 'name' (target name), and 'event' (commit pulse). Has no outputs.",
            "When 'event' pulses true, writes the coordinates and name into the radar network controller as the designated priority target.",
            "Used to assign target coordinates from pilot visor clicks, designated laser coordinates, or ground spotter markers.",
            "Узел передачи назначенной цели в контроллер радара Create Radars.",
            "Входы: 'x', 'y', 'z' (координаты цели), 'name' (название) и 'event' (разрешение на запись). Выходов нет.",
            "При получении true на входе 'event' передает заданные координаты и название цели в контроллер радара как приоритетную цель.",
            "Применяется для отметки координат от пилота, ручного наведения с визора шлема или передачи меток между базами.");

        reg("redstone_output",
            "Провідний контролер вихідного редстоун-сигналу з фізичного блоку Main Computer.",
            "Вхід: 'power' (сила сигналу 0..15 або булеве). Виходів немає. Сторона комп'ютера налаштовується кліком по ноді.",
            "Подає фізичний редстоун-сигнал на обрану грань блоку комп'ютера (північ, південь, схід, захід, верх, низ).",
            "Керує запалюванням лампочок, активацією Create Gearshift, відмиканням поршнів та запуском механізмів.",
            "Physical redstone emitter from the Main Computer block faces.",
            "Input: 'power' (signal strength 0..15 or boolean). Has no outputs. Computer block side is chosen on node plate.",
            "Emits redstone power out of the configured face of the Main Computer block (north, south, east, west, up, down).",
            "Commands Create Clutch/Gearshift components, unlocks piston doors, triggers TNT, and drives redstone contraptions.",
            "Проводной контроллер выходного редстоун-сигнала из физического блока Main Computer.",
            "Вход: 'power' (сила сигнала 0..15 или булево). Выходов нет. Сторона компьютера настраивается кликом по ноде.",
            "Подает физический редстоун-сигнал на выбранную грань блока компьютера (север, юг, восток, запад, верх, низ).",
            "Управляет лампами, включением Create Gearshift, открытием поршней и запуском механизмов.");

        reg("link_input",
            "Віртуальний бездротовий приймач Create Redstone Link із підтримкою пофарбованих предметів.",
            "Не має входів. Вихід 'value' видає прийняту силу сигналу редстоуну (0 .. 15). Частоти налаштовуються у двох слотах на ноді.",
            "Безперервно приймає рівень потужності з мережі Create Redstone Link на обраній парі частотних предметів.",
            "Дозволяє приймати сигнали без розміщення окремого фізичного приймача Redstone Link біля комп'ютера.",
            "Virtual wireless receiver for the Create Redstone Link network with dyed item color support.",
            "Has no inputs. Output 'value' emits received redstone power level (0..15). Frequencies are set in two node item slots.",
            "Continuously receives wireless power broadcast by Create Redstone Links on the matched frequency item pair.",
            "Receives wireless signals without having to place an external physical Redstone Link receiver next to computer.",
            "Виртуальный беспроводной приемник Create Redstone Link с поддержкой окрашенных предметов.",
            "Не имеет входов. Выход 'value' выдает принятую силу сигнала редстоуна (0 .. 15). Частоты настраиваются прямо на ноде.",
            "Непрерывно принимает уровень мощности из сети Create Redstone Link на выбранной паре частотных предметов.",
            "Позволяет принимать беспроводные сигналы без установки отдельного физического блока Redstone Link.");

        reg("link_output",
            "Віртуальний бездротовий передавач сигналу в мережу Create Redstone Link із підтримкою кольорів предметів.",
            "Вхід: 'power' (рівень сигналу 0..15 або булеве). Виходів немає. Частотні предмети налаштовуються у слотах на ноді.",
            "Транслює редстоун-сигнал вказаної потужності у мережу Create Redstone Link на заданій парі частот.",
            "Бездротово вмикає віддалені механізми, зупиняє поїзди на станціях та активує насоси на відстані.",
            "Virtual wireless transmitter broadcasting into the Create Redstone Link network with dyed item color support.",
            "Input: 'power' (signal level 0..15 or boolean). Has no outputs. Frequency items are placed in two node slots.",
            "Broadcasts wireless redstone power into the Create Redstone Link network on the selected frequency item pair.",
            "Wirelessly activates remote machines, stops trains at stations, and trips distant valves and switches.",
            "Виртуальный беспроводной передатчик сигнала в сеть Create Redstone Link с поддержкой окрашенных предметов.",
            "Вход: 'power' (уровень сигнала 0..15 или булево). Выходов нет. Частотные предметы настраиваются в слотах ноды.",
            "Транслирует редстоун-сигнал указанной мощности в сеть Create Redstone Link на заданной паре частот.",
            "Беспроводно включает удаленные механизмы, останавливает поезда на станциях и активирует насосы на расстоянии.");

        reg("gyroscope",
            "Датчик просторової орієнтації рухомої конструкції або комп'ютера (модуль Gyroscope).",
            "Не має входів. Виходи: 'Pitch' (+ = ніс угору), 'Roll' (+ = праве крило вниз) та 'Yaw' (компасний курс носа: 0° = північ, 90° = схід).",
            "Ніс = стрілка на блоці; при встановленні стрілка дивиться туди, куди дивиться гравець. Кути не залежать один від одного: крен і тангаж не змінюють Yaw, а в мертвій петлі Pitch іде далі за 90° до 180° (догори дриґом).",
            "Використовується для автопілотів літаків і дирижаблів, стабілізації кораблів та компенсації хитавиці для гарматних турелей.",
            "Spatial gyroscope orientation sensor for contraptions and computer rigs (Gyroscope module).",
            "Has no inputs. Outputs: 'Pitch' (+ = nose up), 'Roll' (+ = right wing down), and 'Yaw' (compass heading of the nose: 0° = North, 90° = East).",
            "The nose is the arrow on the block; when placed, the arrow points where the player is looking. The angles stay independent: roll and pitch do not change Yaw, and in a loop Pitch goes on past 90° to 180° (upside down).",
            "Used for aircraft/airship autopilots, ship horizon stabilization, and gyro-stabilized gun turret mounts.",
            "Датчик пространственной ориентации подвижной конструкции или компьютера (модуль Gyroscope).",
            "Не имеет входов. Выходы: 'Pitch' (+ = нос вверх), 'Roll' (+ = правое крыло вниз) и 'Yaw' (компасный курс носа: 0° = север, 90° = восток).",
            "Нос = стрелка на блоке; при установке стрелка смотрит туда, куда смотрит игрок. Углы не зависят друг от друга: крен и тангаж не меняют Yaw, а в мёртвой петле Pitch идёт дальше 90° до 180° (вверх ногами).",
            "Применяется для автопилотов самолетов и дирижаблей, стабилизации кораблей и гиростабилизации орудийных турелей.");

        reg("gyroscope_position",
            "Датчик світових просторових координат рухомої конструкції (модуль Gyroscope).",
            "Не має входів. Виходи: 'x', 'y', 'z' (абсолютні координати центру датчика у блоках).",
            "Зчитує поточне просторове положення гіроскопа у світі, навіть коли він рухається у складі рухомої конструкції Create.",
            "Необхідний для GPS-навігації, автономного повернення техніки на базу, розрахунку швидкості переміщення та картографії.",
            "Spatial world position tracker for mobile contraptions (Gyroscope module).",
            "Has no inputs. Outputs: 'x', 'y', 'z' (absolute world coordinates of sensor in blocks).",
            "Reports the live world-space coordinates of the gyroscope sensor, even while riding mobile Create contraptions.",
            "Crucial for GPS vehicle navigation, return-to-base routines, linear velocity calculation, and tactical mapping.",
            "Датчик мировых пространственных координат подвижной конструкции (модуль Gyroscope).",
            "Не имеет входов. Выходы: 'x', 'y', 'z' (абсолютные мировые координаты центра датчика в блоках).",
            "Считывает текущее пространственное положение гироскопа в мире, даже когда он движется в составе конструкции Create.",
            "Необходим для GPS-навигации, автовозврата техники на базу, расчета путевой скорости и картографии.");

        reg("gyroscope_target",
            "Наведення: де ціль відносно носа гіроскопа (модуль Gyroscope).",
            "Входи: 'x', 'y', 'z' (світові координати цілі). Виходи: 'yaw' (+ = ціль праворуч), 'pitch' (+ = ціль над носом), 'bank' (крен, щоб ціль була вгорі) та 'distance'.",
            "Переводить напрямок на ціль у систему корпусу: ніс = стрілка гіроскопа, верх = верх блока. Враховує всі три осі, тому працює і в крені, і догори дриґом.",
            "Ракети та дрони: кермо курсу від 'yaw', кермо висоти від 'pitch'; для схеми «крен і тяга» спочатку крениться на 'bank', потім тягне ніс угору.",
            "Guidance: where the target is relative to the gyroscope nose (Gyroscope module).",
            "Inputs: 'x', 'y', 'z' (target world coordinates). Outputs: 'yaw' (+ = target on the right), 'pitch' (+ = target above the nose), 'bank' (roll to put the target overhead) and 'distance'.",
            "Converts the direction to the target into the hull frame: nose = gyroscope arrow, up = top of the block. Uses all three axes, so it works while banked and upside down.",
            "Missiles and drones: rudder from 'yaw', elevator from 'pitch'; for bank-to-turn, roll by 'bank' first, then pull the nose up.",
            "Наведение: где цель относительно носа гироскопа (модуль Gyroscope).",
            "Входы: 'x', 'y', 'z' (мировые координаты цели). Выходы: 'yaw' (+ = цель справа), 'pitch' (+ = цель над носом), 'bank' (крен, чтобы цель была сверху) и 'distance'.",
            "Переводит направление на цель в систему корпуса: нос = стрелка гироскопа, верх = верх блока. Учитывает все три оси, поэтому работает и в крене, и вверх ногами.",
            "Ракеты и дроны: руль курса от 'yaw', руль высоты от 'pitch'; для схемы «крен и тяга» сначала кренится на 'bank', затем тянет нос вверх.");

        reg("sound_play",
            "Генератор аудіопотоку з онлайн веб-посилань (URL) для відтворення музики та звукових ефектів.",
            "Входи: 'link' (пряме веб-посилання на MP3/WAV/OGG), 'volume' (гучність 0..10) та 'pitch' (тональність 0.05..3.0). Вихід: 'stream'.",
            "Формує дескриптор аудіопотоку з заданими параметрами гучності та висоти звуку для подальшої передачі на пристрої відтворення.",
            "Використовується для створення систем тривоги, радіостанцій з інтернет-потоками та музичного супроводу на базі.",
            "Web stream audio source generator. Creates an audio stream from an online URL link.",
            "Inputs: 'link' (direct web link to MP3/WAV/OGG), 'volume' (gain 0..10), and 'pitch' (rate 0.05..3.0). Output: 'stream'.",
            "Compiles a structured audio stream payload with volume and pitch modulation to pipe into playback nodes.",
            "Used for facility alarm sirens, online radio broadcasting stations, and custom background music systems.",
            "Генератор аудиопотока из онлайн веб-ссылок (URL) для воспроизведения музыки и звуковых эффектов.",
            "Входы: 'link' (прямая веб-ссылка на MP3/WAV/OGG), 'volume' (громкость 0..10) и 'pitch' (тональность 0.05..3.0). Выход: 'stream'.",
            "Формирует дескриптор аудиопотока с заданными параметрами громкости и тональности для передачи на устройства вывода.",
            "Используется для создания систем тревоги, интернет-радиостанций и музыкального сопровождения на базе.");

        reg("text_speak",
            "Генератор голосового аудіопотоку синтезатора мови (Text-to-Speech / TTS) з автовизначенням мови.",
            "Входи: 'text' (текстова фраза), 'volume' (гучність 0..10) та 'pitch' (висота голосу 0.1..3.0). Вихід: 'stream'.",
            "Аналізує текст, автоматично розпізнає мову (українська, англійська, польська тощо) та генерує потік мовлення.",
            "Застосовується для голосових сповіщень про напад, звітів автопілота, відліку таймера перед стартом та інтерактивних гідів.",
            "Text-to-Speech (TTS) synthesizer voice generator with automatic language detection.",
            "Inputs: 'text' (speech phrase), 'volume' (gain 0..10), and 'pitch' (rate 0.1..3.0). Output: 'stream'.",
            "Analyzes the incoming phrase, auto-detects language (Ukrainian, English, etc.), and generates a speech stream payload.",
            "Applied in automated base alarm announcements, cockpit status alerts, missile launch countdowns, and voice assistants.",
            "Генератор голосового аудиопотока синтезатора речи (Text-to-Speech / TTS) с автоопределением языка.",
            "Входы: 'text' (текстовая фраза), 'volume' (громкость 0..10) и 'pitch' (высота голоса 0.1..3.0). Выход: 'stream'.",
            "Анализирует текст, автоматически определяет язык (украинский, английский и др.) и генерирует поток речи.",
            "Применяется для голосовых оповещений о тревоге, отчетов автопилота, обратного отсчета пуска и голосовых подсказок.");

        reg("microphone",
            "Захоплювач голосового звукового потоку від найближчих гравців через Simple Voice Chat.",
            "Не має входів. Вихід: 'stream' (аудіопотік голосу гравця, що говорить у радіусі 10 блоків від комп'ютера).",
            "Перехоплює голосовий зв'язок гравців поруч через інтеграцію із модом Simple Voice Chat і видає його на порт 'stream'.",
            "Дозволяє будувати радіостанції переговорів, ретранслятори рацій на базі та системи інтеркому між відсіками.",
            "Simple Voice Chat microphone receiver. Captures proximity voice streams from nearby speaking players.",
            "Has no inputs. Output: 'stream' (captured voice stream payload from players within a 10-block radius).",
            "Interfaces with Simple Voice Chat to capture speech from proximate players and outputs it onto 'stream'.",
            "Enables building long-range walkie-talkie relays, base intercom systems, and automated voice rebroadcasters.",
            "Захватчик голосового звукового потока от ближайших игроков через Simple Voice Chat.",
            "Не имеет входов. Выход: 'stream' (аудиопоток голоса игрока, говорящего в радиусе 10 блоков от компьютера).",
            "Перехватывает голосовую связь игроков рядом через Simple Voice Chat и передает поток на порт 'stream'.",
            "Позволяет строить радиостанции переговоров, ретрансляторы раций на базе и системы интеркома между отсеками.");

        reg("audio_play",
            "Фізичний аудіопрогравач через модуль гучномовця комп'ютера у навколишній світ.",
            "Входи: 'event' (дозвіл на відтворення true/false) та 'stream' (вхідний аудіопотік). Виходи: 'current_time' (секунди) та 'end_time' (тривалість).",
            "Коли 'event' активний, транслює аудіопотік через фізичний динамік комп'ютера для всіх гравців поблизу та вимірює час відтворення.",
            "Створює гучні сирени тривоги бази, музичні програвачі для заводів та системи гучного мовлення.",
            "Physical loudspeaker audio player. Broadcasts sound into the local world space through the computer's audio module.",
            "Inputs: 'event' (play enable) and 'stream' (audio stream source). Outputs: 'current_time' (seconds) and 'end_time' (duration).",
            "When 'event' is true, plays the audio stream through the physical speaker module to all nearby players and tracks playback time.",
            "Used for facility-wide emergency sirens, factory background music, and loudspeaker public announcement rigs.",
            "Физический аудиопроигрыватель через модуль громкоговорителя компьютера в окружающий мир.",
            "Входы: 'event' (разрешение на воспроизведение) и 'stream' (аудиопоток). Выходы: 'current_time' (секунды) и 'end_time' (длительность).",
            "Когда 'event' активен, транслирует аудиопоток через динамик компьютера для всех игроков рядом и измеряет время воспроизведения.",
            "Создает громкие сирены тревоги базы, музыкальные проигрыватели для заводов и системы громкой связи.");

        reg("helmet_audioset",
            "Персональний аудіотранслятор прямо у навушники прив'язаного шолома пілота.",
            "Входи: 'event' (дозвіл на відтворення) та 'stream' (вхідний аудіопотік). Виходи: 'current_time' (час у секундах) та 'end_time' (тривалість).",
            "Транслює аудіопотік приватно у навушники шолома пілота, незалежно від того, на якій відстані від комп'ютера перебуває гравець.",
            "Застосовується для приватних голосових попереджень пілоту літака (наприклад, 'Ракетна атака!'), сповіщень про залишок палива та зв'язку.",
            "Personal headset audio streamer directly to linked Pilot Helmet.",
            "Inputs: 'event' (play enable) and 'stream' (audio stream source). Outputs: 'current_time' (elapsed sec) and 'end_time' (total sec).",
            "Pipes the audio stream privately into the pilot helmet's internal headset, regardless of distance from the computer.",
            "Used for cockpit warning cues ('Missile Locked!'), low fuel chime alerts, and private tactical intercom.",
            "Персональный аудиотранслятор прямо в наушники привязанного шлема пилота.",
            "Входы: 'event' (разрешение на воспроизведение) и 'stream' (аудиопоток). Выходы: 'current_time' (секунды) и 'end_time' (длительность).",
            "Транслирует аудиопоток приватно в наушники шлема пилота, независимо от расстояния между игроком и компьютером.",
            "Применяется для приватных голосовых предупреждений пилоту ('Ракетная атака!'), оповещений об остатке топлива и связи.");

        reg("helmet_audio",
            "Персональний аудіотранслятор прямо у навушники прив'язаного шолома пілота.",
            "Входи: 'event' (дозвіл на відтворення) та 'stream' (вхідний аудіопотік). Виходи: 'current_time' (час у секундах) та 'end_time' (тривалість).",
            "Транслює аудіопотік приватно у навушники шолома пілота, незалежно від того, на якій відстані від комп'ютера перебуває гравець.",
            "Застосовується для приватних голосових попереджень пілоту літака (наприклад, 'Ракетна атака!'), сповіщень про залишок палива та зв'язку.",
            "Personal headset audio streamer directly to linked Pilot Helmet.",
            "Inputs: 'event' (play enable) and 'stream' (audio stream source). Outputs: 'current_time' (elapsed sec) and 'end_time' (total sec).",
            "Pipes the audio stream privately into the pilot helmet's internal headset, regardless of distance from the computer.",
            "Used for cockpit warning cues ('Missile Locked!'), low fuel chime alerts, and private tactical intercom.",
            "Персональный аудиотранслятор прямо в наушники привязанного шлема пилота.",
            "Входы: 'event' (разрешение на воспроизведение) и 'stream' (аудиопоток). Выходы: 'current_time' (секунды) и 'end_time' (длительность).",
            "Транслирует аудиопоток приватно в наушники шлема пилота, независимо от расстояния между игроком и компьютером.",
            "Применяется для приватных голосовых предупреждений пилоту ('Ракетная атака!'), оповещений об остатке топлива и связи.");

        reg("helmet_pos",
            "Датчик просторових координат гравця, що носить прив'язаний шолом пілота.",
            "Не має входів. Виходи: 'x', 'y', 'z' (світові координати гравця у блоках).",
            "Знаходить підключеного гравця у шоломі пілота та повертає його точне положення у світі в реальному часі.",
            "Використовується для наведення турелей охорони на гравця, автоматичного слідування дронів за оператором та координатного супроводу.",
            "Telemetry sensor reporting the world coordinates of the player wearing the linked Pilot Helmet.",
            "Has no inputs. Outputs: 'x', 'y', 'z' (world coordinates of the linked player in blocks).",
            "Locates the player wearing the paired Pilot Helmet and streams their live world-space coordinates.",
            "Used for guard turret escort tracking, autonomous drone follow-me routines, and player coordinate telemetry.",
            "Датчик пространственных координат игрока, носящего привязанный шлем пилота.",
            "Не имеет входов. Выходы: 'x', 'y', 'z' (мировые координаты игрока в блоках).",
            "Находит подключенного игрока в шлеме пилота и возвращает его точное положение в мире в реальном времени.",
            "Применяется для наведения охранных турелей, следования дронов за оператором и координатного сопровождения.");

        reg("helmet_rotation",
            "Датчик кутів погляду гравця, що носить прив'язаний шолом пілота.",
            "Не має входів. Виходи: 'pitch' (+ = погляд угору) та 'yaw' (компасний курс погляду: 0° = північ, 90° = схід, -180°..180°).",
            "Зчитує точні кути напрямку погляду візора шолома пілота на кожному такті.",
            "Дозволяє керувати поворотом гармат та прожекторів рухом голови пілота, реалізуючи шоломну систему наведення (HMD / TopOwl).",
            "Head-tracking look angle sensor for the player wearing the linked Pilot Helmet.",
            "Has no inputs. Outputs: 'pitch' (+ = looking up) and 'yaw' (compass heading of the look: 0° = North, 90° = East, -180°..180°).",
            "Samples the exact look orientation angles of the player's helmet visor each tick.",
            "Enables head-tracking targeting for turrets, spotlights, and camera gimbal pods (Helmet-Mounted Display / HMD).",
            "Датчик углов взгляда игрока, носящего привязанный шлем пилота.",
            "Не имеет входов. Выходы: 'pitch' (+ = взгляд вверх) и 'yaw' (компасный курс взгляда: 0° = север, 90° = восток, -180°..180°).",
            "Считывает точные углы направления взгляда визора шлема пилота на каждом такте.",
            "Позволяет управлять поворотом орудий и прожекторов движением головы пилота, реализуя нашлемную систему наведения (HMD).");

        reg("helmet_screen",
            "Контролер відтворення графічного інтерфейсу (HUD) на візорі шолома пілота.",
            "Вхід: 'gizmos' (пакет 2D/3D графічних примітивів). Виходів немає.",
            "Рендерить отриманий графічний пакет безпосередньо поверх екрана гравця у шоломі пілота у вигляді тактичного HUD.",
            "Виводить авіаційний приціл, штучний горизонт, мітки цілей у 3D світі, індикатори палива та швидкість польоту.",
            "Heads-Up Display (HUD) graphics renderer projected onto the Pilot Helmet visor.",
            "Input: 'gizmos' (2D/3D graphics primitives bundle). Has no outputs.",
            "Renders the input gizmos package directly over the first-person screen of the linked pilot as a tactical HUD overlay.",
            "Projects aircraft crosshairs, artificial horizon ladders, 3D target brackets in world space, and engine telemetry.",
            "Контроллер отрисовки графического интерфейса (HUD) на визоре шлема пилота.",
            "Вход: 'gizmos' (пакет 2D/3D графических примитивов). Выходов нет.",
            "Отрисовывает полученный графический пакет прямо поверх экрана игрока в шлеме пилота в виде тактического HUD.",
            "Выводит авиационный прицел, авиагоризонт, 3D маркеры целей в мире, индикаторы топлива и скорость полета.");

        reg("display_link",
            "Приймач текстових даних від блоку Create Display Link, спрямованого на Main Computer.",
            "Не має входів. Вихід 'value' видає текст, переданий у комп'ютер через Display Link.",
            "Зчитує кешований текст джерела Display Link (наприклад, стан поїзда, вантажу, вокзалу чи спидометра).",
            "Інтегрує логіку комп'ютера з ванільною екосистемою Create: автоматична реакція на розклад поїздів або стан складів.",
            "Create Display Link text receiver targeted at the Main Computer block.",
            "Has no inputs. Output 'value' emits the text payload transmitted into the computer via Display Link.",
            "Reads cached lines delivered from an external Create Display Link source (e.g. train status, cargo count, station schedule).",
            "Bridges computer logic with native Create mechanisms: triggers logic on train arrivals, cargo thresholds, and speedometer reads.",
            "Приемник текстовых данных от блока Create Display Link, направленного на Main Computer.",
            "Не имеет входов. Выход 'value' выдает текст, переданный в компьютер через Display Link.",
            "Считывает текст источника Display Link (например, статус поезда, груза, вокзала или спидометра).",
            "Интегрирует логику компьютера с ванильной экосистемой Create: автореакция на расписание поездов или состояние складов.");

        reg("display_board",
            "Контролер виведення тексту на табло Create Flap Display Board або цифрові лампи Nixie Tubes.",
            "Вхід: 'text' (текстові дані, підтримує поділ на рядки символом \\n). Виходів немає. Координати табло обираються у списку нод.",
            "Передає рядки тексту безпосередньо у контролер Flap Display Board або послідовність ламп Nixie Tubes у світі.",
            "Використовується для створення інформаційних вокзальних табло, панелей статусу бойової готовності та цифрових годинників.",
            "Create Flap Display Board and Nixie Tube text controller.",
            "Input: 'text' (text message, supports multi-line splitting via \\n). Has no outputs. Board position is set in node properties.",
            "Applies text lines directly to the controller of a linked Flap Display Board cluster or Nixie Tube array in the world.",
            "Used to build train station departure boards, combat readiness status readouts, and digital clock displays.",
            "Контроллер вывода текста на табло Create Flap Display Board или цифровые лампы Nixie Tubes.",
            "Вход: 'text' (текстовые данные, поддерживает разделение строк символом \\n). Выходов нет. Позиция табло задается в ноде.",
            "Передает строки текста напрямую в контроллер Flap Display Board или цепочку ламп Nixie Tubes в мире.",
            "Применяется для создания вокзальных табло, панелей статуса боевой готовности и цифровых часов.");

        reg("screen",
            "Контролер відтворення 2D/3D графіки на фізичному блоці монітора Screen у світі.",
            "Вхід: 'gizmos' (пакет 2D/3D графічних примітивів). Виходів немає. Індекс монітора налаштовується на ноді.",
            "Передає скомпільований пакет графіки у блок ScreenBlockEntity для апаратного відтворення у світі гри.",
            "Використовується для створення командних моніторів бази, сенсорних терміналів, камер спостереження та тактичних радарів.",
            "Physical Screen monitor block graphics renderer.",
            "Input: 'gizmos' (2D/3D graphics primitives bundle). Has no outputs. Screen index is configured in node properties.",
            "Transmits the compiled gizmos payload to the ScreenBlockEntity for hardware rendering in world space.",
            "Used to build base operations command consoles, security camera display walls, and tactical radar screens.",
            "Контроллер отрисовки 2D/3D графики на физическом блоке монитора Screen в мире.",
            "Вход: 'gizmos' (пакет 2D/3D графических примитивов). Выходов нет. Индекс монитора настраивается в ноде.",
            "Передает скомпилированный пакет графики в блок ScreenBlockEntity для аппаратного отображения в мире игры.",
            "Используется для создания командных мониторов базы, сенсорных терминалов, камер наблюдения и тактических радаров.");

        reg("camera",
            "Генератор вікна попереднього перегляду камери Vista (Picture-in-Picture / PiP) для вбудовування у графіку gizmos.",
            "Входи: 'cam', 'x', 'y', 'w', 'h', 'zoom', 'pitch', 'yaw', 'layer', 'gizmos'. Вихід: 'gizmos' (пакет графічного вікна).",
            "Створює прямокутний елемент трансляції зображення камери із заданими розмірами, положенням та орієнтацією погляду.",
            "Дозволяє розміщувати міні-вікна огляду камер на моніторах бази та виводити приціл камери прямо на візор шолома пілота.",
            "Vista Camera Picture-in-Picture (PiP) viewport element generator for gizmos graphic bundles.",
            "Inputs: 'cam', 'x', 'y', 'w', 'h', 'zoom', 'pitch', 'yaw', 'layer', 'gizmos'. Output: 'gizmos' (viewport gizmo package).",
            "Generates a rectangular camera video feed element with specified dimensions, screen coordinates, and pan/tilt angles.",
            "Enables multi-camera CCTV monitoring walls on Screen blocks and picture-in-picture target scopes on pilot HUDs.",
            "Генератор окна предпросмотра камеры Vista (Picture-in-Picture / PiP) для встраивания в графику gizmos.",
            "Входы: 'cam', 'x', 'y', 'w', 'h', 'zoom', 'pitch', 'yaw', 'layer', 'gizmos'. Выход: 'gizmos' (пакет графического окна).",
            "Создает прямоугольный элемент трансляции изображения камеры с заданными размерами, положением и ориентацией взгляда.",
            "Позволяет размещать мини-окна обзора камер на мониторах базы и выводить прицел камеры прямо на визор шлема пилота.");

        reg("camera_screen",
            "Повнорозмірний відеотранслятор зображення камери Vista або касети безпосередньо на блок Screen.",
            "Входи: 'cam' (індекс камери), 'gizmos_3d' (3D мітки поверх відео), 'zoom', 'pitch', 'yaw'. Виходів немає.",
            "Транслює повнорозмірний live-відеопотік камери на physical Screen block з можливістю накладання 3D міток.",
            "Ідеально для великих екранів спостереження, видошукачів турелей та моніторів перегляду записаних відеокасет.",
            "Full-screen Vista camera / cassette feed streamer directly driving a physical Screen block.",
            "Inputs: 'cam' (camera index), 'gizmos_3d' (3D markers overlay), 'zoom', 'pitch', 'yaw'. Has no outputs.",
            "Streams high-fidelity, full-screen live video to the physical Screen block in the world, overlaying 3D augmented markers.",
            "Ideal for security control rooms, remote turret targeting sights, and cassette tape playback screens.",
            "Полноразмерный видеотранслятор изображения камеры Vista или кассеты напрямую на блок Screen.",
            "Входы: 'cam' (индекс камеры), 'gizmos_3d' (3D метки поверх видео), 'zoom', 'pitch', 'yaw'. Выходов нет.",
            "Транслирует полноразмерный live-видеопоток камеры на physical Screen block с возможностью наложения 3D меток.",
            "Идеально для больших экранов наблюдения, видоискателей турелей и мониторов просмотра видеокассет.");

        reg("shape",
            "Генератор конфігурації геометричної фігури для графічних вузлів Gizmos 2D.",
            "Вхід: 'outline' (товщина контуру від 0 до 100%). Вихід: 'shape' (рядок конфігурації фігури). Форма перемикається кліком по ноді.",
            "Формує дескриптор форми ('rect', 'circle', 'line', 'text', 'point') із заданим рівнем заливки контуру.",
            "Застосовується для динамічної зміни форми прицілів, індикаторів прогресу та створення анімованих графічних рамок.",
            "Geometric shape descriptor generator for 2D Gizmos graphics pipelines.",
            "Input: 'outline' (stroke fill thickness percentage 0..100). Output: 'shape' (shape descriptor token). Shape cycles on click.",
            "Formats shape primitive tokens ('rect', 'circle', 'line', 'text', 'point') combined with stroke fill parameters.",
            "Used to dynamically alter reticle shapes, animate expanding warning circles, and build custom GUI frames.",
            "Генератор конфигурации геометрической фигуры для графических узлов Gizmos 2D.",
            "Вход: 'outline' (толщина контура от 0 до 100%). Выход: 'shape' (строка конфигурации фигуры). Форма переключается кликом по ноде.",
            "Формирует дескриптор формы ('rect', 'circle', 'line', 'text', 'point') с заданным уровнем заливки контура.",
            "Применяется для динамической смены формы прицелов, индикаторов прогресса и создания анимированных рамок.");

        reg("color_rgb",
            "Перетворювач окремих каналів кольору Red, Green, Blue у шістнадцятковий текстовий рядок #RRGGBB.",
            "Входи: 'red', 'green', 'blue' (значення інтенсивності каналів від 0 до 255). Вихід: 'color' (рядок кольору '#RRGGBB').",
            "Форматує цілі числа каналів R, G, B у стандартний шістнадцятковий колірний рядок вигляду '#RRGGBB'.",
            "Застосовується для зміни кольору ліній та фігур на екрані, індикації небезпеки (зелений -> червоний) та динамічного підсвічування.",
            "RGB channel color encoder into standard hex string format (#RRGGBB).",
            "Inputs: 'red', 'green', 'blue' (color intensity levels from 0 to 255). Output: 'color' (hex string '#RRGGBB').",
            "Combines R, G, B integers into a standard hexadecimal web-color string formatted as '#RRGGBB'.",
            "Used to dynamically modulate HUD element colors, transition health/danger states (green to red), and style monitors.",
            "Преобразователь отдельных каналов цвета Red, Green, Blue в шестнадцатеричную строку #RRGGBB.",
            "Входы: 'red', 'green', 'blue' (значения каналов от 0 до 255). Выход: 'color' (строка цвета '#RRGGBB').",
            "Форматирует целые числа каналов R, G, B в стандартную шестнадцатеричную цветовую строку вида '#RRGGBB'.",
            "Применяется для изменения цвета линий и фигур на экране, индикации опасности (зеленый -> красный) и подсветки.");

        reg("gizmos_2d",
            "Базовий генератор двовимірних графічних примітивів (прямокутники, кола, лінії, текст) для інтерфейсу HUD або моніторів.",
            "Входи: 'shape', 'x', 'y', 'w', 'h', 'color', 'text', 'rot', 'ox', 'oy', 'layer'. Вихід: 'gizmos' (пакет 2D графіки).",
            "Створює 2D графічний об'єкт із заданими координатами, розмірами, кольором, текстом та кутом обертання.",
            "Головний інструмент створення інтерфейсів користувача: спідометри, компаси, приціли турелей, шкали енергії та діаграми.",
            "2D screen graphic primitive generator (rectangles, circles, lines, text) for HUD overlays and physical monitors.",
            "Inputs: 'shape', 'x', 'y', 'w', 'h', 'color', 'text', 'rot', 'ox', 'oy', 'layer'. Output: 'gizmos' (2D gizmos bundle).",
            "Constructs a 2D screen element with designated position, size, hex color, text string, and rotation anchor offsets.",
            "Core GUI building block: flight speedometers, compass roses, gun crosshairs, battery bars, and diagnostic charts.",
            "Базовый генератор двумерных графических примитивов (прямоугольники, круги, линии, текст) для интерфейса HUD или мониторов.",
            "Входы: 'shape', 'x', 'y', 'w', 'h', 'color', 'text', 'rot', 'ox', 'oy', 'layer'. Выход: 'gizmos' (пакет 2D графики).",
            "Создает 2D графический объект с заданными координатами, размерами, цветом, текстом и углом вращения.",
            "Главный инструмент создания интерфейсов: спидометры, компасы, прицелы турелей, шкалы энергии и графики.");

        reg("gizmos_3d",
            "Транслятор графічних елементів 2D у тривимірний світ за світовими координатами (X, Y, Z).",
            "Входи: 'x', 'y', 'z' (точка прив'язки у світі), 'gizmos' (вкладений 2D пакет) та 'layer' (пріоритет шару). Вихід: 'gizmos' (пакет 3D графіки).",
            "Прив'язує 2D елементи до точки у просторі гри; при русі гравця елементи точно слідують за об'єктом у світі.",
            "Створює марковані рамки цілей поверх ворожих мобів, маркери баз, стрілки напрямку та навігаційні 3D маяки на візорі шолома пілота.",
            "3D world-anchored graphics transformer. Projects 2D elements into physical 3D world space at (X, Y, Z).",
            "Inputs: 'x', 'y', 'z' (world coordinates), 'gizmos' (nested 2D graphics bundle), and 'layer' (depth order). Output: 'gizmos'.",
            "Anchors 2D graphics onto a designated world position; elements accurately track world targets in augmented perspective.",
            "Creates augmented reality target boxes over hostile entities, waypoint pins, landing zone guides, and 3D navigation beacons.",
            "Транслятор графических элементов 2D в трехмерный мир по мировым координатам (X, Y, Z).",
            "Входы: 'x', 'y', 'z' (точка привязки в мире), 'gizmos' (вложенный 2D пакет) и 'layer' (слой). Выход: 'gizmos' (пакет 3D графики).",
            "Привязывает 2D элементы к точке в пространстве игры; при движении игрока элементы точно следуют за объектом в мире.",
            "Создает рамки захвата целей поверх мобов, маркеры баз, стрелки направления и навигационные 3D маяки на визоре шлема.");

        reg("gizmos_combine",
            "Об'єднувач кількох окремих графічних пакетів Gizmos (до 4 потоків) в єдину сцену.",
            "Входи: 'g1', 'g2', 'g3', 'g4' (вхідні пакети гізмо). Вихід: 'gizmos' (єдиний скомпільований пакет).",
            "Зливає масиви графічних елементів з усіх підключених входів в один загальний JSON-масив без втрати шарів.",
            "Дозволяє одночасно виводити на екран або шолом приціл, карту радара, шкалу заряду та текстові повідомлення.",
            "Multi-stream graphics multiplexer. Merges up to 4 separate Gizmos streams into a unified display bundle.",
            "Inputs: 'g1', 'g2', 'g3', 'g4' (gizmos input streams). Output: 'gizmos' (combined graphics stream).",
            "Merges graphic arrays from all active inputs into a single coherent JSON packet preserving layer orders.",
            "Allows simultaneously composing reticles, radar maps, fuel gauges, and text alerts onto a single HUD or Screen.",
            "Объединитель нескольких отдельных графических пакетов Gizmos (до 4 потоков) в единую сцену.",
            "Входы: 'g1', 'g2', 'g3', 'g4' (входные пакеты гизмо). Выход: 'gizmos' (единый скомпилированный пакет).",
            "Сливает массивы графических элементов со всех подключенных входов в один общий массив без потери слоев.",
            "Позволяет одновременно выводить на экран или шлем прицел, карту радара, шкалу заряда и текстовые сообщения.");

        reg("gizmos_view",
            "Інтерактивний переглядач графіки прямо на панелі ноди в редакторі схем Node Editor.",
            "Вхід: 'gizmos' (пакет графіки для перегляду). Виходів немає.",
            "Рендерить мініатюрне вікно попереднього перегляду всіх ліній, фігур та тексту, що надходять на вхід, прямо в редакторі нод.",
            "Незамінний інструмент налагодження та проєктування інтерфейсів: дозволяє бачити результат без виходу з комп'ютера.",
            "Interactive in-editor graphics preview node. Displays incoming gizmos on a live canvas on the node plate.",
            "Input: 'gizmos' (graphics stream to inspect). Has no outputs.",
            "Renders an interactive preview canvas of all incoming primitives, shapes, and texts right inside the Node Editor UI.",
            "Indispensable GUI debugging and prototyping tool: inspect your HUD and screen layouts without closing the editor.",
            "Интерактивный просмотрщик графики прямо на панели ноды в редакторе схем Node Editor.",
            "Вход: 'gizmos' (пакет графики для просмотра). Выходов нет.",
            "Отрисовывает миниатюрное окно предпросмотра всех линий, фигур и текста, поступающих на вход, прямо в редакторе.",
            "Незаменимый инструмент отладки интерфейсов: позволяет видеть результат верстки без выхода из компьютера.");

        reg("servo_bearing",
            "Контролер кута орієнтації сервопідшипника (Sable Swivel / Servo Bearing).",
            "Вхід: 'angle' (цільовий кут повороту 0°..360°). Виходи: 'angle' (фізичний кут), 'target' (ціль) та 'is_assembled' (стан збірки).",
            "Плавно приводить прикріплену рухому конструкцію підшипника до цільового кута за рахунок механічного обертання приводу.",
            "Використовується для створення поворотних башт турелей, радіолокаційних радарів, поворотних маніпуляторів та кранів.",
            "Servo Bearing orientation angle controller (Sable Swivel / Servo Bearing block).",
            "Input: 'angle' (commanded target angle 0°..360°). Outputs: 'angle' (physical angle), 'target' (commanded angle), and 'is_assembled' (contraption state).",
            "Smoothly servos the attached physical contraption towards the target angle powered by kinetic rotation.",
            "Used to construct traversing gun turrets, sweeping radar antennae, rotating robotic cranes, and solar trackers.",
            "Контроллер угла ориентации сервоподшипника (Sable Swivel / Servo Bearing).",
            "Вход: 'angle' (целевой угол поворота 0°..360°). Выходы: 'angle' (физический угол), 'target' (цель) и 'is_assembled' (сборка).",
            "Плавно приводит прикрепленную подвижную конструкцию подшипника к целевому углу за счет кинетической энергии.",
            "Применяется для создания поворотных башен турелей, вращающихся радаров, манипуляторов и кранов.");

        reg("servo_rotation",
            "Контролер коефіцієнта швидкості обертання сервомотора (Servo Motor).",
            "Вхід: 'rotation' (коефіцієнт швидкості від -1.0 до 1.0). Виходів немає. Номер сервомотора обирається на ноді.",
            "Задає напрямок і відсоток швидкості обертання Servo Motor: 1.0 = 100% прямої швидкості, 0.0 = зупинка, -1.0 = 100% реверс.",
            "Використовується для точного регулювання швидкості конвеєрів, лебідок, приводів ліфтів та ходових моторів техніки.",
            "Servo Motor rotational velocity ratio controller.",
            "Input: 'rotation' (speed ratio factor from -1.0 to 1.0). Has no outputs. Motor index is set on node.",
            "Commands rotation speed ratio to the linked Servo Motor: 1.0 = 100% forward, 0.0 = stopped, -1.0 = 100% full reverse.",
            "Used for precision conveyor feed control, mechanical winches, elevator drives, and vehicular traction motors.",
            "Контроллер коэффициента скорости вращения сервомотора (Servo Motor).",
            "Вход: 'rotation' (коэффициент скорости от -1.0 до 1.0). Выходов нет. Номер сервомотора настраивается на ноде.",
            "Задает направление и процент скорости вращения Servo Motor: 1.0 = 100% вперед, 0.0 = остановка, -1.0 = 100% реверс.",
            "Применяется для точной регулировки скорости конвейеров, лебедок, приводов лифтов и ходовых моторов техники.");

        reg("servo_control",
            "Контролер коефіцієнта швидкості обертання сервомотора (Servo Motor).",
            "Вхід: 'rotation' (коефіцієнт швидкості від -1.0 до 1.0). Виходів немає. Номер сервомотора обирається на ноді.",
            "Задає напрямок і відсоток швидкості обертання Servo Motor: 1.0 = 100% прямої швидкості, 0.0 = зупинка, -1.0 = 100% реверс.",
            "Використовується для точного регулювання швидкості конвеєрів, лебідок, приводів ліфтів та ходових моторів техніки.",
            "Servo Motor rotational velocity ratio controller.",
            "Input: 'rotation' (speed ratio factor from -1.0 to 1.0). Has no outputs. Motor index is set on node.",
            "Commands rotation speed ratio to the linked Servo Motor: 1.0 = 100% forward, 0.0 = stopped, -1.0 = 100% full reverse.",
            "Used for precision conveyor feed control, mechanical winches, elevator drives, and vehicular traction motors.",
            "Контроллер коэффициента скорости вращения сервомотора (Servo Motor).",
            "Вход: 'rotation' (коэффициент скорости от -1.0 до 1.0). Выходов нет. Номер сервомотора настраивается на ноде.",
            "Задает направление и процент скорости вращения Servo Motor: 1.0 = 100% вперед, 0.0 = остановка, -1.0 = 100% реверс.",
            "Применяется для точной регулировки скорости конвейеров, лебедок, приводов лифтов и ходовых моторов техники.");

        reg("servo_angle",
            "Контролер кута повороту сервомотора (Servo Motor).",
            "Вхід: 'angle' (цільовий кут у градусах 0°..360°). Виходи: 'angle' (поточний фактичний кут 0°..360°) та 'target' (цільовий кут). Номер сервомотора обирається на ноді.",
            "Плавно приводить вал сервомотора до заданого кута найкоротшим шляхом за рахунок кінетичного приводу. Якщо цей вузол застосовано, вузол servo rotation не працює.",
            "Використовується для позиціонування маніпуляторів, поворотних стріл, заслінок та механізмів з фіксованими кутами.",
            "Servo Motor rotation angle controller.",
            "Input: 'angle' (commanded target angle 0°..360°). Outputs: 'angle' (current angle 0°..360°) and 'target' (target angle). Motor index is set on node.",
            "Smoothly rotates the servo motor shaft to the commanded angle along the shortest rotational path using kinetic drive. When applied, servo rotation node does not work.",
            "Used for robotic arm positioning, rotating booms, valves, and mechanisms requiring precise angular stopping.",
            "Контроллер угла поворота сервомотора (Servo Motor).",
            "Вход: 'angle' (целевой угол в градусах 0°..360°). Выходы: 'angle' (текущий угол 0°..360°) и 'target' (целевой угол). Номер сервомотора настраивается на ноде.",
            "Плавно приводит вал сервомотора к заданному углу кратчайшим путем за счет кинетической энергии. Если этот узел применен, узел servo rotation не работает.",
            "Применяется для позиционирования манипуляторов, поворотных стрел, заслонок и механизмов с точной фиксацией угла.");

        reg("cannon_rot",
            "Датчик поточної орієнтації ствола та лафета гармати Create Big Cannons (Cannon Mount).",
            "Не має входів. Виходи: 'pitch' (поточний кут підйому ствола -90°..90°) та 'yaw' (поточний кут повороту лафета -180°..180°).",
            "Зчитує актуальні кути положення гармати безпосередньо з CannonMountBlockEntity через зворотний зв'язок.",
            "Забезпечує зворотний зв'язок контуру керування: дозволяє ПІД-регулятору бачити, куди насправді наведена гармата у цей момент.",
            "Telemetry feedback sensor reporting current elevation pitch and azimuth yaw of a Create Big Cannons Mount.",
            "Has no inputs. Outputs: 'pitch' (current barrel elevation -90°..90°) and 'yaw' (current carriage heading -180°..180°).",
            "Reads actual live physical mount angles directly from CannonMountBlockEntity telemetry.",
            "Provides essential closed-loop feedback: allows PID controllers to track current gun orientation against desired target aim.",
            "Датчик текущей ориентации ствола и лафета орудия Create Big Cannons (Cannon Mount).",
            "Не имеет входов. Выходы: 'pitch' (текущий подъем ствола -90°..90°) и 'yaw' (текущий азимут лафета -180°..180°).",
            "Считывает актуальные углы положения орудия напрямую из CannonMountBlockEntity по каналу телеметрии.",
            "Обеспечивает обратную связь контура управления: позволяет ПИД-регулятору знать реальное положение орудия в этот момент.");

        reg("cannon_info",
            "Повний діагностичний модуль телеметрії гармати Create Big Cannons (CBC).",
            "Не має входів. Виходи: 'is_assembled', 'is_loaded', 'projectile', 'charges', 'barrel_length', 'muzzle_velocity', 'spread', 'pitch', 'yaw'.",
            "Зчитує статус складання, готовність до пострілу, тип снаряда, порохові заряди, довжину ствола та швидкість снаряда.",
            "Використовується для автоматичних автоматів заряджання, перевірки готовності до залпу та передачі початкової швидкості на балістику.",
            "Comprehensive Create Big Cannons (CBC) mount and barrel diagnostics telemetry reader.",
            "Has no inputs. Outputs: 'is_assembled', 'is_loaded', 'projectile', 'charges', 'barrel_length', 'muzzle_velocity', 'spread', 'pitch', 'yaw'.",
            "Inspects mount assembly state, breech loading state, projectile item ID, charge count, barrel length, and projectile muzzle velocity.",
            "Used for automated auto-loaders, fire readiness interlocks, and passing true muzzle velocity directly to ballistic solvers.",
            "Полный диагностический модуль телеметрии орудия Create Big Cannons (CBC).",
            "Не имеет входов. Выходы: 'is_assembled', 'is_loaded', 'projectile', 'charges', 'barrel_length', 'muzzle_velocity', 'spread', 'pitch', 'yaw'.",
            "Считывает статус сборки, готовность к выстрелу, тип снаряда, пороховые заряды, длину ствола и дульную скорость снаряда.",
            "Применяется для автоматов заряжания, проверки готовности к залпу и передачи начальной скорости в баллистический вычислитель.");

        reg("cannon_ballistics",
            "Балістичний обчислювач кута підйому гармати CBC для гарантованого влучання у ціль.",
            "Входи: 'distance' (дистанція), 'dy' (перепад висоти), 'projectile_speed' (швидкість) та 'gravity' (гравітація). Виходи: 'pitch_offset' (кут прицілу), 'time_of_flight' (час польоту) та 'in_range' (досяжність цілі).",
            "Розв'язує фізичне параболічне рівняння балістичної траєкторії снаряда з урахуванням сили тяжіння та швидкості вильоту.",
            "Забезпечує високу точність ураження цілей на відстанях у сотні блоків із першого пострілу для автоматичних батарей та ППО.",
            "Ballistic fire-control computer solving required cannon elevation pitch and projectile flight duration.",
            "Inputs: 'distance' (horizontal distance), 'dy' (altitude delta), 'projectile_speed' (velocity), and 'gravity'. Outputs: 'pitch_offset', 'time_of_flight', 'in_range'.",
            "Solves the exact parabolic projectile motion trajectory equation taking gravity acceleration and muzzle velocity into account.",
            "Guarantees first-round artillery target hits over hundreds of blocks for automated coastal batteries and air-defense turrets.",
            "Баллистический вычислитель угла подъема орудия CBC для гарантированного попадания в цель.",
            "Входы: 'distance' (дистанция), 'dy' (перепад высоты), 'projectile_speed' (скорость) и 'gravity' (гравитация). Выходы: 'pitch_offset' (угол прицела), 'time_of_flight' (время полета) и 'in_range' (досягаемость цели).",
            "Решает параболическое уравнение баллистической траектории снаряда с учетом гравитации и дульной скорости.",
            "Обеспечивает высокую точность поражения целей на дистанциях в сотни блоков с первого выстрела для автоматических батарей и ПВО.");

        reg("bool_viewer",
            "Візуалізатор булевого сигналу зі світлодіодною індикацією на панелі ноди в редакторі.",
            "Вхід: 'value' (булевий сигнал true / false). Виходів немає. Світлодіод світиться зеленим при true і темним при false.",
            "Зчитує логічний стан лінії підключення та миттєво оновлює візуальний стан світлодіода на ноді.",
            "Незамінний інструмент налагодження складних схем: дозволяє наочно бачити спрацьовування датчиків, аварійних тривог та умов.",
            "Boolean status viewer with a bright visual LED indicator right on the node plate in the editor.",
            "Input: 'value' (boolean signal true/false). Has no outputs. LED glows green on true, dims dark on false.",
            "Monitors incoming wire logic traffic and updates its visual indicator immediately on every evaluation cycle.",
            "Indispensable debugging tool: inspect sensor trips, interlock states, and branch conditions visually.",
            "Визуализатор булева сигнала со светодиодной индикацией на панели ноды в редакторе.",
            "Вход: 'value' (булев сигнал true / false). Выходов нет. Светодиод светится зеленым при true и гаснет при false.",
            "Считывает логическое состояние входящей линии и мгновенно обновляет цвет индикатора на ноде.",
            "Незаменимый инструмент отладки сложных схем: позволяет наглядно видеть срабатывание концевиков, тревог и условий.");

        reg("number_viewer",
            "Візуалізатор числових значень із живим відображенням числа на панелі ноди в редакторі.",
            "Вхід: 'value' (числове значення). Виходів немає. Число відображається прямо на пластині ноди.",
            "Зчитує числові дані з підключеного дроту та відображає їх у реальному часі без необхідності відкривати консоль.",
            "Ідеально для спостереження за дистанцією до цілі, кутами повороту турелей, швидкістю механізмів та таймерами.",
            "Live numeric telemetry viewer displaying incoming numbers right on the node plate in the editor.",
            "Input: 'value' (numeric value). Has no outputs. Displays the current value continuously on the node plate.",
            "Reads incoming numeric wire data and displays live values in real time without opening log consoles.",
            "Ideal for tracking target distance, turret traverse angles, mechanism RPM, and elapsed timers.",
            "Визуализатор числовых значений с живым отображением числа на панели ноды в редакторе.",
            "Вход: 'value' (числовое значение). Выходов нет. Число отображается прямо на панели ноды.",
            "Считывает числовые данные из входящего провода и отображает их в реальном времени без открытия консоли.",
            "Идеально для наблюдения за дистанцией до цели, углами поворота турелей, скоростью механизмов и таймерами.");

        reg("text_viewer",
            "Візуалізатор текстових рядків із відображенням тексту на панелі ноди в редакторі.",
            "Вхід: 'value' (текстове повідомлення). Виходів немає. Текст відображається прямо на панелі ноди.",
            "Зчитує текстовий вміст із дроту та показує актуальний рядок символів на пластині ноди (розширюється подвійним кліком).",
            "Застосовується для перевірки повідомлень радіоефіру, перегляду імен захоплених радаром цілей та діагностичних логів.",
            "Live text telemetry viewer displaying incoming strings on the node plate in the editor.",
            "Input: 'value' (text payload). Has no outputs. Displays the current text string continuously on the node plate.",
            "Reads incoming character sequences and renders the active text line directly on the node (expandable via double-click).",
            "Used to inspect incoming radio broadcast messages, verify radar target names, and monitor diagnostic logs.",
            "Визуализатор текстовых строк с отображением текста на панели ноды в редакторе.",
            "Вход: 'value' (текстовое сообщение). Выходов нет. Текст отображается прямо на панели ноды.",
            "Считывает текстовые данные из провода и показывает актуальную строку на пластине ноды (расширяется двойным кликом).",
            "Применяется для проверки сообщений радиоэфира, просмотра имен захваченных радаром целей и диагностических логов.");

    }

    public static PonderDoc getDoc(String type, String lang) {
        if (type == null) {
            return getFallbackDoc("unknown", lang);
        }

        String tLower = type.toLowerCase();
        if (tLower.startsWith("display_board_")) {
            tLower = "display_board";
        }
        if (tLower.equals("servo_control")) {
            tLower = "servo_rotation";
        }
        if (tLower.equals("helmet_audio")) {
            tLower = "helmet_audioset";
        }

        String lLower = (lang == null ? "en" : lang.toLowerCase());

        Map<String, PonderDoc> map = DOCS_EN;
        if (lLower.contains("uk") || lLower.contains("ua")) {
            map = DOCS_UA;
        } else if (lLower.contains("ru")) {
            map = DOCS_RU;
        }

        PonderDoc doc = map.get(tLower);
        if (doc == null) {
            doc = DOCS_EN.get(tLower);
        }
        if (doc == null) {
            doc = DOCS_UA.get(tLower);
        }

        String keyOv = "radiologistics.node_ponder." + tLower + ".overview";
        String keyCn = "radiologistics.node_ponder." + tLower + ".connections";
        String keyAc = "radiologistics.node_ponder." + tLower + ".action";
        String keyAp = "radiologistics.node_ponder." + tLower + ".application";

        try {
            String trOv = net.minecraft.network.chat.Component.translatable(keyOv).getString();
            if (!trOv.equals(keyOv)) {
                String trCn = net.minecraft.network.chat.Component.translatable(keyCn).getString();
                String trAc = net.minecraft.network.chat.Component.translatable(keyAc).getString();
                String trAp = net.minecraft.network.chat.Component.translatable(keyAp).getString();
                return new PonderDoc(
                    trOv,
                    trCn.equals(keyCn) ? (doc != null ? doc.connections() : "") : trCn,
                    trAc.equals(keyAc) ? (doc != null ? doc.action() : "") : trAc,
                    trAp.equals(keyAp) ? (doc != null ? doc.application() : "") : trAp
                );
            }
        } catch (Throwable ignored) {}

        if (doc == null) {
            return getFallbackDoc(type, lLower);
        }
        return doc;
    }

    private static PonderDoc getFallbackDoc(String type, String lang) {
        boolean isUa = lang != null && (lang.contains("uk") || lang.contains("ua"));
        boolean isRu = lang != null && lang.contains("ru");

        String ov = isUa
            ? "Вузол алгоритмічної обробки даних '" + type + "'. Виконує обчислення в реальному часі."
            : (isRu ? "Узел алгоритмической обработки данных '" + type + "'. Выполняет вычисления в реальном времени."
                    : "Algorithmic data processing node '" + type + "'. Executes calculations in real time.");

        String cn = isUa
            ? "Приймає вхідні сигнали на мідних портах зліва та передає обчислені результати на латунних портах справа."
            : (isRu ? "Принимает сигналы на медных портах слева и передает результаты на латунных портах справа."
                    : "Accepts incoming signals on left copper ports and outputs computed results on right brass ports.");

        String ac = isUa
            ? "Кожен такт комп'ютера зчитує вхідні параметри, виконує алгоритмічний крок та миттєво оновлює виходи."
            : (isRu ? "Каждый такт компьютера считывает параметры, вычисляет шаг алгоритма и обновляет выходы."
                    : "Every computer tick reads inputs, executes the algorithmic step, and updates outputs instantly.");

        String ap = isUa
            ? "Інтегрується у логічні схеми керування машинами, лініями передач та автоматичними механізмами Create."
            : (isRu ? "Интегрируется в схемы управления машинами, линиями передач и механизмами Create."
                    : "Integrates into control circuits for vehicles, transmission lines, and Create automation rigs.");

        return new PonderDoc(ov, cn, ac, ap);
    }
}
