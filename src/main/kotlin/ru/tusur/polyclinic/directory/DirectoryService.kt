package ru.tusur.polyclinic.directory

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.validation.BindingResult
import org.springframework.web.server.ResponseStatusException
import ru.tusur.polyclinic.doctor.Doctor
import ru.tusur.polyclinic.doctor.DoctorRepository
import ru.tusur.polyclinic.visit.Diagnosis
import ru.tusur.polyclinic.visit.DiagnosisRepository
import ru.tusur.polyclinic.visit.ServiceType
import ru.tusur.polyclinic.visit.ServiceTypeRepository

@Service
class DirectoryService(
    private val departments: DepartmentRepository,
    private val rooms: RoomRepository,
    private val specialties: SpecialtyRepository,
    private val doctors: DoctorRepository,
    private val diagnoses: DiagnosisRepository,
    private val serviceTypes: ServiceTypeRepository,
) {
    fun entries(kind: DirectoryKind): List<DirectoryEntry> = when (kind) {
        DirectoryKind.DEPARTMENTS -> departments.findAllByOrderByNameAscIdAsc().map {
            DirectoryEntry(requireNotNull(it.id), it.name, "Этаж ${it.floor}")
        }
        DirectoryKind.ROOMS -> {
            val roomList = rooms.findAllByOrderByNumberAscIdAsc()
            val departmentNames = departments.findAll().associate { it.id to it.name }
            roomList.map {
                DirectoryEntry(requireNotNull(it.id), "Кабинет ${it.number}", departmentNames[it.departmentId].orEmpty())
            }
        }
        DirectoryKind.SPECIALTIES -> specialties.findAllByOrderByNameAscIdAsc().map {
            DirectoryEntry(requireNotNull(it.id), it.name, it.description)
        }
        DirectoryKind.DIAGNOSES -> diagnoses.findAllByOrderByNameAsc().map {
            DirectoryEntry(requireNotNull(it.id), it.name, it.comment.orEmpty())
        }
        DirectoryKind.SERVICE_TYPES -> serviceTypes.findAllByOrderByCategoryAscNameAsc().map {
            DirectoryEntry(requireNotNull(it.id), it.name, "${it.category.label} · ${it.description}")
        }
        DirectoryKind.DOCTORS -> {
            val doctorList = doctors.findAllByOrderByLastNameAscFirstNameAscPatronymicAscIdAsc()
            val specialtyNames = specialties.findAll().associate { it.id to it.name }
            val roomNames = entries(DirectoryKind.ROOMS).associate { it.id to "${it.title} · ${it.detail}" }
            doctorList.map { doctor ->
                val detail = listOfNotNull(specialtyNames[doctor.specialtyId], roomNames[doctor.roomId], doctor.phone)
                DirectoryEntry(requireNotNull(doctor.id), doctor.fullName, detail.joinToString(" · "))
            }
        }
    }

    fun editForm(kind: DirectoryKind, id: Long): DirectoryForm = DirectoryForm().apply {
        when (kind) {
            DirectoryKind.DEPARTMENTS -> departments.requireRecord(id).let {
                name = it.name
                floor = it.floor
            }
            DirectoryKind.ROOMS -> rooms.requireRecord(id).let {
                number = it.number
                departmentId = it.departmentId
            }
            DirectoryKind.SPECIALTIES -> specialties.requireRecord(id).let {
                name = it.name
                description = it.description
            }
            DirectoryKind.DIAGNOSES -> diagnoses.requireRecord(id).let {
                name = it.name
                comment = it.comment
            }
            DirectoryKind.SERVICE_TYPES -> serviceTypes.requireRecord(id).let {
                name = it.name
                description = it.description
                category = it.category
            }
            DirectoryKind.DOCTORS -> doctors.requireRecord(id).let {
                lastName = it.lastName
                firstName = it.firstName
                patronymic = it.patronymic
                phone = it.phone
                specialtyId = it.specialtyId
                roomId = it.roomId
            }
        }
    }

    fun entry(kind: DirectoryKind, id: Long): DirectoryEntry = entries(kind).firstOrNull { it.id == id }
        ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)

    fun requireExisting(kind: DirectoryKind, id: Long) {
        if (!repository(kind).existsById(id)) throw ResponseStatusException(HttpStatus.NOT_FOUND)
    }

    fun validateReferences(kind: DirectoryKind, form: DirectoryForm, errors: BindingResult) {
        if (kind == DirectoryKind.ROOMS && form.departmentId?.let { !departments.existsById(it) } == true) {
            errors.rejectValue("departmentId", "directoryForm.departmentId.notFound")
        }
        if (kind == DirectoryKind.DOCTORS) {
            if (form.specialtyId?.let { !specialties.existsById(it) } == true) {
                errors.rejectValue("specialtyId", "directoryForm.specialtyId.notFound")
            }
            if (form.roomId?.let { !rooms.existsById(it) } == true) {
                errors.rejectValue("roomId", "directoryForm.roomId.notFound")
            }
        }
    }

    @Transactional
    fun save(kind: DirectoryKind, id: Long?, form: DirectoryForm) {
        when (kind) {
            DirectoryKind.DEPARTMENTS -> departments.save(Department(requireNotNull(form.name), requireNotNull(form.floor), id))
            DirectoryKind.ROOMS -> rooms.save(Room(requireNotNull(form.number), requireNotNull(form.departmentId), id))
            DirectoryKind.SPECIALTIES -> specialties.save(Specialty(requireNotNull(form.name), requireNotNull(form.description), id))
            DirectoryKind.DIAGNOSES -> diagnoses.save(Diagnosis(requireNotNull(form.name), form.comment, id))
            DirectoryKind.SERVICE_TYPES -> serviceTypes.saveAndFlush(
                ServiceType(requireNotNull(form.name), requireNotNull(form.description), requireNotNull(form.category), id),
            )
            DirectoryKind.DOCTORS -> doctors.save(
                Doctor(
                    lastName = requireNotNull(form.lastName),
                    firstName = requireNotNull(form.firstName),
                    patronymic = form.patronymic,
                    phone = form.phone,
                    specialtyId = requireNotNull(form.specialtyId),
                    roomId = requireNotNull(form.roomId),
                    id = id,
                ),
            )
        }
    }

    @Transactional
    fun delete(kind: DirectoryKind, id: Long) {
        val repository = repository(kind)
        repository.requireRecord(id)
        repository.deleteById(id)
        repository.flush()
    }

    private fun repository(kind: DirectoryKind): JpaRepository<*, Long> = when (kind) {
        DirectoryKind.DEPARTMENTS -> departments
        DirectoryKind.ROOMS -> rooms
        DirectoryKind.SPECIALTIES -> specialties
        DirectoryKind.DOCTORS -> doctors
        DirectoryKind.DIAGNOSES -> diagnoses
        DirectoryKind.SERVICE_TYPES -> serviceTypes
    }

    private fun <T : Any> JpaRepository<T, Long>.requireRecord(id: Long): T = findByIdOrNull(id)
        ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
}
