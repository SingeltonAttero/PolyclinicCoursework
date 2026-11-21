package ru.tusur.polyclinic.visit

import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import org.springframework.format.annotation.DateTimeFormat
import java.time.LocalDateTime

class VisitForm {
    @field:NotNull(message = "Выберите пациента.")
    var patientId: Long? = null

    @field:NotNull(message = "Выберите врача.")
    var doctorId: Long? = null

    @field:NotNull(message = "Укажите дату и время приёма.")
    @field:DateTimeFormat(pattern = "uuuu-MM-dd'T'HH:mm")
    var occurredAt: LocalDateTime? = null

    @field:Size(max = 255, message = "Жалобы должны быть не длиннее 255 символов.")
    var complaints: String? = null

    companion object {
        fun from(visit: Visit): VisitForm = VisitForm().apply {
            patientId = visit.patient.id
            doctorId = visit.doctor.id
            occurredAt = visit.occurredAt
            complaints = visit.complaints
        }
    }
}
