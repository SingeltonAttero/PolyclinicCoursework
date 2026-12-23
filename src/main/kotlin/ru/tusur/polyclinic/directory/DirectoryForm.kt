package ru.tusur.polyclinic.directory

import jakarta.validation.constraints.Size
import org.springframework.validation.BindingResult

class DirectoryForm {
    @field:Size(max = 255, message = "Название должно быть не длиннее 255 символов.")
    var name: String? = null

    var floor: Int? = null

    @field:Size(max = 20, message = "Номер кабинета должен быть не длиннее 20 символов.")
    var number: String? = null

    var departmentId: Long? = null

    @field:Size(max = 255, message = "Описание должно быть не длиннее 255 символов.")
    var description: String? = null

    @field:Size(max = 255, message = "Комментарий должен быть не длиннее 255 символов.")
    var comment: String? = null

    @field:Size(max = 50, message = "Фамилия должна быть не длиннее 50 символов.")
    var lastName: String? = null

    @field:Size(max = 50, message = "Имя должно быть не длиннее 50 символов.")
    var firstName: String? = null

    @field:Size(max = 50, message = "Отчество должно быть не длиннее 50 символов.")
    var patronymic: String? = null

    @field:Size(max = 20, message = "Телефон должен быть не длиннее 20 символов.")
    var phone: String? = null

    var specialtyId: Long? = null
    var roomId: Long? = null

    fun validate(kind: DirectoryKind, errors: BindingResult) {
        fun requireField(field: String, missing: Boolean) {
            if (missing && !errors.hasFieldErrors(field)) errors.rejectValue(field, "directoryForm.$field.required")
        }
        if ((kind == DirectoryKind.DEPARTMENTS || kind == DirectoryKind.SPECIALTIES) && (name?.length ?: 0) > 100 &&
            !errors.hasFieldErrors("name")
        ) {
            errors.rejectValue("name", "directoryForm.name.tooLong")
        }
        when (kind) {
            DirectoryKind.DEPARTMENTS -> {
                requireField("name", name.isNullOrBlank())
                requireField("floor", floor == null)
            }
            DirectoryKind.ROOMS -> {
                requireField("number", number.isNullOrBlank())
                requireField("departmentId", departmentId == null)
            }
            DirectoryKind.SPECIALTIES, DirectoryKind.ANALYSIS_TYPES, DirectoryKind.PROCEDURE_TYPES, DirectoryKind.MEDICATION_TYPES -> {
                requireField("name", name.isNullOrBlank())
                requireField("description", description.isNullOrBlank())
            }
            DirectoryKind.DIAGNOSES -> requireField("name", name.isNullOrBlank())
            DirectoryKind.DOCTORS -> {
                requireField("lastName", lastName.isNullOrBlank())
                requireField("firstName", firstName.isNullOrBlank())
                requireField("specialtyId", specialtyId == null)
                requireField("roomId", roomId == null)
            }
        }
    }
}
