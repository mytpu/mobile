package com.example.mytpu

import java.util.Calendar

data class DemoPair(
    val start: String, val end: String, val subject: String, val kind: String,
    val room: String, val building: String, val teacher: String? = null
)

data class DemoDeadline(val title: String, val subject: String, val due: String, val tone: String, val source: String)
data class DemoInbox(val source: String, val who: String, val text: String, val time: String, val unread: Boolean)
data class DemoMark(val subject: String, val form: String, val value: Int, val whenText: String)
data class DemoRequest(val number: String, val title: String, val place: String, val status: String, val updated: String)
data class DemoService(val id: String, val title: String, val subtitle: String, val url: String, val gateway: Boolean)
data class DemoQuickAction(val title: String, val prompt: String)
data class DemoAccessApp(val title: String, val scope: String, val status: String)
data class DemoNotification(val id: String, val service: String, val title: String, val text: String, val time: String, val unread: Boolean)
data class DemoBuilding(val title: String, val kind: String, val address: String)

object SiteDemoData {
    val timetable: List<List<DemoPair>> = listOf(
        listOf(
            DemoPair("08:45", "10:20", "Математический анализ", "лекция", "403", "10", "Иванова М. П."),
            DemoPair("10:35", "12:10", "Физика", "практика", "218", "9", "Петров С. А."),
            DemoPair("12:40", "14:15", "Программирование", "лабораторная", "112", "10", "Ким А. В."),
            DemoPair("14:30", "16:05", "История России", "лекция", "301", "8", "Сидорова Е. Н."),
        ),
        listOf(
            DemoPair("10:35", "12:10", "Программирование", "лекция", "201", "10", "Ким А. В."),
            DemoPair("12:40", "14:15", "Английский язык", "практика", "405", "10", "Смирнова О. В."),
            DemoPair("14:30", "16:05", "Математический анализ", "практика", "403", "10", "Иванова М. П."),
        ),
        listOf(
            DemoPair("08:45", "10:20", "Физика", "лекция", "А-2", "9", "Петров С. А."),
            DemoPair("10:35", "12:10", "Экономика", "практика", "214", "8", "Кузнецов Д. И."),
            DemoPair("12:40", "14:15", "Физическая культура", "практика", "спортзал", "11"),
            DemoPair("14:30", "16:05", "Программирование", "лабораторная", "112", "10", "Ким А. В."),
        ),
        listOf(
            DemoPair("10:35", "12:10", "Математический анализ", "лекция", "403", "10", "Иванова М. П."),
            DemoPair("12:40", "14:15", "Философия", "лекция", "302", "8", "Григорьев П. Л."),
            DemoPair("14:30", "16:05", "Английский язык", "практика", "405", "10", "Смирнова О. В."),
        ),
        listOf(
            DemoPair("08:45", "10:20", "Физика", "лабораторная", "Л-4", "9", "Петров С. А."),
            DemoPair("10:35", "12:10", "История России", "практика", "301", "8", "Сидорова Е. Н."),
            DemoPair("12:40", "14:15", "Экономика", "лекция", "214", "8", "Кузнецов Д. И."),
        ),
        listOf(DemoPair("10:35", "12:10", "Физическая культура", "практика", "спортзал", "11")),
    )

    val deadlines = listOf(
        DemoDeadline("Лабораторная № 4: сортировки", "Программирование", "сегодня, 23:59", "warn", "Moodle"),
        DemoDeadline("Задача 12: пределы функций", "Математический анализ", "завтра, 12:00", "warn", "Moodle"),
        DemoDeadline("Эссе «Реформы Александра II»", "История России", "пятница, 18:00", "neutral", "Moodle"),
        DemoDeadline("Отчёт по практике в Л-4", "Физика", "25 ноября", "neutral", "Почта"),
    )

    val inbox = listOf(
        DemoInbox("moodle", "Программирование", "Открыта лабораторная № 4, дедлайн сегодня в 23:59", "09:12", true),
        DemoInbox("mail", "Деканат ИШИТР", "Заседание старост в среду, 14:30, ауд. 210", "08:40", true),
        DemoInbox("help", "help.tpu.ru", "Заявка № 41028 переведена в статус «в работе»", "вчера", false),
        DemoInbox("moodle", "Математический анализ", "Добавлен разбор задачи 11", "вчера", false),
    )

    val marks = listOf(
        DemoMark("Программирование", "защита лабы", 5, "12 ноября"),
        DemoMark("Физика", "контрольная", 4, "11 ноября"),
        DemoMark("Математический анализ", "коллоквиум", 5, "7 ноября"),
        DemoMark("Английский язык", "устный ответ", 4, "5 ноября"),
    )

    val requests = listOf(
        DemoRequest("41028", "Не открывается курс в Moodle", "help.tpu.ru · LMS", "в работе", "сегодня"),
        DemoRequest("40877", "Нет доступа к сетевой папке кафедры", "help.tpu.ru · Сеть", "ждёт ответа", "вчера"),
        DemoRequest("40510", "Дубликат оценки в зачётке", "help.tpu.ru · Учёба", "решено", "3 ноября"),
    )

    val services = listOf(
        DemoService("lk", "Личный кабинет", "Успеваемость, зачётка, справки", "https://lk.tpu.ru", false),
        DemoService("rasp", "Расписание", "Пары, аудитории, преподаватели", "https://rasp.tpu.ru", true),
        DemoService("moodle", "LMS", "Moodle: курсы, задания, дедлайны", "https://lms.tpu.ru", false),
        DemoService("codelab", "CodeLab", "Единый Git в сети Политеха", "https://codelab.tpu.ru", false),
        DemoService("mail", "Почта", "Письма от деканата и преподавателей", "https://mail.tpu.ru", false),
        DemoService("help", "Заявки", "help.tpu.ru: проблемы с сервисами", "https://help.tpu.ru", false),
        DemoService("docs", "Инструкции", "База знаний Политеха", "https://devdocs.tpu.ru", true),
    )

    val quickActions = listOf(
        DemoQuickAction("Где проходит пара", "Где находится аудитория 403?"),
        DemoQuickAction("Найти группу", "Найди в расписании группу 8К31"),
        DemoQuickAction("Инструкция по Moodle", "Как записаться на курс в Moodle?"),
        DemoQuickAction("Что с заявкой", "Что означает статус «ждёт ответа» в help.tpu.ru?"),
    )

    val accessApps = listOf(
        DemoAccessApp("Помощник «Мой ТПУ»", "документы, расписание", "подключено"),
        DemoAccessApp("Календарь ТПУ", "расписание", "по запросу"),
        DemoAccessApp("Внешний клиент по MCP", "документы", "нет доступа"),
    )

    val notifications = listOf(
        DemoNotification("nt-1", "moodle", "Дедлайн сегодня", "Лабораторная № 4 по программированию закрывается в 23:59", "09:12", true),
        DemoNotification("nt-2", "help", "Заявка в работе", "№ 41028 «Не открывается курс в Moodle» — назначена исполнителю", "08:55", true),
        DemoNotification("nt-3", "mail", "Письмо от деканата", "Заседание старост в среду, 14:30, ауд. 210", "08:40", true),
        DemoNotification("nt-4", "rasp", "Изменение в расписании", "Физика в пятницу перенесена из Л-4 в Л-2", "вчера", false),
    )

    val buildings = CAMPUS_BUILDINGS_3D
        .map { DemoBuilding(it.title, it.kind, it.address) }
        .sortedBy { it.title }

    fun todayPairs(): List<DemoPair> {
        val day = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        return timetable.getOrElse((day + 5) % 7) { emptyList() }
    }
}
