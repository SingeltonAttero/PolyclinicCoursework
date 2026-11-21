package ru.tusur.polyclinic.visit

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.springframework.format.annotation.DateTimeFormat
import java.time.LocalDate

class PrescriptionForm {
    @field:NotBlank(message = "Укажите текст назначения.")
    @field:Size(max = 255, message = "Текст назначения должен быть не длиннее 255 символов.")
    var instructions: String? = null

    @field:DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    var startsOn: LocalDate? = null

    @field:DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    var endsOn: LocalDate? = null

    var analysisTypeId: Long? = null

    companion object {
        fun from(prescription: Prescription): PrescriptionForm = PrescriptionForm().apply {
            instructions = prescription.instructions
            startsOn = prescription.startsOn
            endsOn = prescription.endsOn
            analysisTypeId = prescription.analysisType?.id
        }
    }
}
