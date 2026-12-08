package ru.tusur.polyclinic.directory

enum class DirectoryKind(
    val slug: String,
    val title: String,
    val createLabel: String,
    val blockedDeletion: String,
) {
    DEPARTMENTS("departments", "Отделения", "Добавить отделение", "У отделения есть кабинеты, поэтому его нельзя удалить."),
    ROOMS("rooms", "Кабинеты", "Добавить кабинет", "К кабинету привязаны врачи, поэтому его нельзя удалить."),
    SPECIALTIES("specialties", "Специальности", "Добавить специальность", "Эта специальность указана у врачей, поэтому её нельзя удалить."),
    DOCTORS("doctors", "Врачи", "Добавить врача", "У врача есть приёмы, поэтому его нельзя удалить."),
    DIAGNOSES("diagnoses", "Диагнозы", "Добавить диагноз", "Этот диагноз указан в приёмах, поэтому его нельзя удалить."),
    SERVICE_TYPES("analysis-types", "Виды анализов и медпроцедур", "Добавить вид анализа или медпроцедуры",
        "Эта запись указана в назначениях, поэтому её нельзя удалить."),
}

data class DirectoryEntry(val id: Long, val title: String, val detail: String)
