package ru.tusur.polyclinic.visit

import ru.tusur.polyclinic.directory.DirectoryKind
import java.time.LocalDate

enum class PrescriptionKind(
    val createLabel: String,
    val editLabel: String,
    val savedMessage: String,
    val catalog: DirectoryKind? = null,
    val diagnosisRequired: Boolean = false,
) {
    RECOMMENDATION("Добавить рекомендацию", "Редактировать рекомендацию", "Рекомендация сохранена."),
    ANALYSIS("Направить на анализ", "Редактировать направление", "Направление сохранено.", DirectoryKind.ANALYSIS_TYPES),
    MEDICATION("Назначить лекарство", "Редактировать лекарственное назначение", "Лекарственное назначение сохранено.",
        DirectoryKind.MEDICATION_TYPES, diagnosisRequired = true),
    PROCEDURE("Назначить медпроцедуру", "Редактировать медпроцедуру", "Медпроцедура сохранена.",
        DirectoryKind.PROCEDURE_TYPES, diagnosisRequired = true),
}

data class Prescription(
    val id: Long,
    val visitId: Long,
    val kind: PrescriptionKind,
    val instructions: String?,
    val startsOn: LocalDate?,
    val endsOn: LocalDate?,
    val typeId: Long?,
    val typeName: String?,
    val visitDiagnosisId: Long?,
    val diagnosisName: String?,
    val orderedOn: LocalDate?,
    val performedOn: LocalDate?,
    val legacy: Boolean,
) {
    val subject: String get() = typeName ?: requireNotNull(instructions)
    val isProcedure: Boolean get() = kind == PrescriptionKind.PROCEDURE
}
