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
import ru.tusur.polyclinic.visit.AnalysisType
import ru.tusur.polyclinic.visit.AnalysisTypeRepository
import ru.tusur.polyclinic.visit.ClinicalCatalogRepository
import ru.tusur.polyclinic.visit.MedicationType
import ru.tusur.polyclinic.visit.MedicationTypeRepository
import ru.tusur.polyclinic.visit.ProcedureType
import ru.tusur.polyclinic.visit.ProcedureTypeRepository

@Service
class DirectoryService(
    private val departments: DepartmentRepository,
    private val rooms: RoomRepository,
    private val specialties: SpecialtyRepository,
    private val doctors: DoctorRepository,
    private val diagnoses: DiagnosisRepository,
    private val analysisTypes: AnalysisTypeRepository,
    private val procedureTypes: ProcedureTypeRepository,
    private val medicationTypes: MedicationTypeRepository,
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
        DirectoryKind.ANALYSIS_TYPES, DirectoryKind.PROCEDURE_TYPES, DirectoryKind.MEDICATION_TYPES ->
            clinicalCatalog(kind).findAllByOrderByNameAsc().map {
                DirectoryEntry(requireNotNull(it.id), it.name, it.description)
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
            DirectoryKind.ANALYSIS_TYPES, DirectoryKind.PROCEDURE_TYPES, DirectoryKind.MEDICATION_TYPES ->
                clinicalCatalog(kind).requireRecord(id).let {
                    name = it.name
                    description = it.description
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
            DirectoryKind.ANALYSIS_TYPES ->
                analysisTypes.save(AnalysisType(requireNotNull(form.name), requireNotNull(form.description), id))
            DirectoryKind.PROCEDURE_TYPES ->
                procedureTypes.save(ProcedureType(requireNotNull(form.name), requireNotNull(form.description), id))
            DirectoryKind.MEDICATION_TYPES ->
                medicationTypes.save(MedicationType(requireNotNull(form.name), requireNotNull(form.description), id))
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
        DirectoryKind.ANALYSIS_TYPES, DirectoryKind.PROCEDURE_TYPES, DirectoryKind.MEDICATION_TYPES -> clinicalCatalog(kind)
    }

    fun contains(kind: DirectoryKind, id: Long): Boolean = repository(kind).existsById(id)

    private fun clinicalCatalog(kind: DirectoryKind): ClinicalCatalogRepository<*> = when (kind) {
        DirectoryKind.ANALYSIS_TYPES -> analysisTypes
        DirectoryKind.PROCEDURE_TYPES -> procedureTypes
        DirectoryKind.MEDICATION_TYPES -> medicationTypes
        else -> error("Expected a clinical catalog")
    }

    private fun <T : Any> JpaRepository<T, Long>.requireRecord(id: Long): T = findByIdOrNull(id)
        ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
}
