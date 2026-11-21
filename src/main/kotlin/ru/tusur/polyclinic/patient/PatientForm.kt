package ru.tusur.polyclinic.patient

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.PastOrPresent
import jakarta.validation.constraints.Size
import org.springframework.format.annotation.DateTimeFormat
import java.time.LocalDate

class PatientForm {
    @field:NotBlank(message = "Укажите фамилию.")
    @field:Size(max = 50, message = "Фамилия должна быть не длиннее 50 символов.")
    var lastName: String? = null

    @field:NotBlank(message = "Укажите имя.")
    @field:Size(max = 50, message = "Имя должно быть не длиннее 50 символов.")
    var firstName: String? = null

    @field:Size(max = 50, message = "Отчество должно быть не длиннее 50 символов.")
    var patronymic: String? = null

    @field:DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @field:PastOrPresent(message = "Дата рождения не может быть в будущем.")
    var birthDate: LocalDate? = null

    @field:Size(max = 20, message = "Телефон должен быть не длиннее 20 символов.")
    var phone: String? = null

    @field:Size(max = 255, message = "Адрес должен быть не длиннее 255 символов.")
    var address: String? = null

    @field:Size(max = 30, message = "Номер полиса должен быть не длиннее 30 символов.")
    var policyNumber: String? = null

    fun toPatient(id: Long? = null): Patient = Patient(
        lastName = requireNotNull(lastName),
        firstName = requireNotNull(firstName),
        patronymic = patronymic,
        birthDate = birthDate,
        phone = phone,
        address = address,
        policyNumber = policyNumber,
        id = id,
    )

    companion object {
        fun from(patient: Patient): PatientForm = PatientForm().apply {
            lastName = patient.lastName
            firstName = patient.firstName
            patronymic = patient.patronymic
            birthDate = patient.birthDate
            phone = patient.phone
            address = patient.address
            policyNumber = patient.policyNumber
        }
    }
}
