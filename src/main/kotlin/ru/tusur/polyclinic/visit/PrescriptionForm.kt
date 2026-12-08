package ru.tusur.polyclinic.visit

import jakarta.validation.constraints.Size
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.validation.BindingResult
import java.time.LocalDate

class PrescriptionForm {
    @field:Size(max = 255, message = "Текст назначения должен быть не длиннее 255 символов.")
    var instructions: String? = null

    @field:DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    var startsOn: LocalDate? = null

    @field:DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    var endsOn: LocalDate? = null

    var serviceTypeId: Long? = null
    var visitDiagnosisId: Long? = null

    @field:DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    var prescribedOn: LocalDate? = null

    @field:DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    var performedOn: LocalDate? = null

    fun validate(procedure: Boolean, errors: BindingResult) {
        fun requireField(field: String, missing: Boolean) {
            if (missing && !errors.hasFieldErrors(field)) errors.rejectValue(field, "prescriptionForm.$field.required")
        }
        if (procedure) {
            requireField("serviceTypeId", serviceTypeId == null)
            requireField("visitDiagnosisId", visitDiagnosisId == null)
            requireField("prescribedOn", prescribedOn == null)
            validateDates("prescribedOn", prescribedOn, "performedOn", performedOn, errors)
        } else {
            requireField("instructions", instructions.isNullOrBlank())
            validateDates("startsOn", startsOn, "endsOn", endsOn, errors)
        }
    }

    private fun validateDates(startField: String, start: LocalDate?, endField: String, end: LocalDate?, errors: BindingResult) {
        if (start != null && start.year !in 1..9999) {
            errors.rejectValue(startField, "prescriptionForm.date.outOfRange")
        }
        if (end != null && end.year !in 1..9999) {
            errors.rejectValue(endField, "prescriptionForm.date.outOfRange")
        } else if (start != null && end != null && end.isBefore(start) && !errors.hasFieldErrors(startField)) {
            errors.rejectValue(endField, "prescriptionForm.$endField.beforeStart")
        }
    }

    companion object {
        fun from(prescription: Prescription): PrescriptionForm = PrescriptionForm().apply {
            instructions = prescription.instructions
            startsOn = prescription.startsOn
            endsOn = prescription.endsOn
            serviceTypeId = prescription.serviceType?.id
            visitDiagnosisId = prescription.visitDiagnosis?.id
            prescribedOn = prescription.prescribedOn
            performedOn = prescription.performedOn
        }
    }
}
