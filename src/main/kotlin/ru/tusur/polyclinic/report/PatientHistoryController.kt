package ru.tusur.polyclinic.report

import org.springframework.beans.factory.annotation.Value
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Controller
import org.springframework.transaction.annotation.Isolation
import org.springframework.transaction.annotation.Transactional
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.server.ResponseStatusException
import ru.tusur.polyclinic.analysis.PerformedAnalysisRepository
import ru.tusur.polyclinic.patient.PatientRepository
import ru.tusur.polyclinic.patient.patientNameOrder
import ru.tusur.polyclinic.visit.Prescription
import ru.tusur.polyclinic.visit.PrescriptionRepository
import ru.tusur.polyclinic.visit.Visit
import ru.tusur.polyclinic.visit.VisitDiagnosisRepository
import ru.tusur.polyclinic.visit.VisitRepository
import java.time.LocalDate
import java.time.ZoneId

internal data class PatientHistoryVisit(
    val visit: Visit,
    val diagnosisNames: List<String>,
    val prescriptions: List<Prescription>,
    val procedures: List<Prescription>,
)

@Controller
@RequestMapping("/reports/patients")
class PatientHistoryController(
    private val patients: PatientRepository,
    private val visits: VisitRepository,
    private val visitDiagnoses: VisitDiagnosisRepository,
    private val prescriptions: PrescriptionRepository,
    private val analyses: PerformedAnalysisRepository,
    @Value("\${clinic.time-zone}") timeZone: String,
) {
    private val clinicZone = ZoneId.of(timeZone)

    @GetMapping
    fun selectPatient(
        @RequestParam(required = false) surname: String?,
        @RequestParam(required = false) patientId: Long?,
        model: Model,
    ): String {
        if (patientId != null) return "redirect:/reports/patients/$patientId"

        val prefix = surname?.trim()
        model.addAttribute("surname", prefix)
        if (prefix != null) {
            model.addAttribute("matches", patients.findAllByLastNameStartingWithIgnoreCase(prefix, patientNameOrder))
        }
        return "reports/select-patient"
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    @GetMapping("/{id}")
    fun patientReport(@PathVariable id: Long, model: Model): String {
        val patient = patients.findByIdOrNull(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
        val patientVisits = visits.findAllByPatient_IdOrderByOccurredAtDescIdDesc(id)
        model.addAttribute("patient", patient)
        model.addAttribute("history", if (patientVisits.isEmpty()) emptyList() else historyFor(patientVisits))
        model.addAttribute("analyses", analyses.findAllByPatientIdOrderByPerformedOnDescIdDesc(id))
        model.addAttribute("formedOn", LocalDate.now(clinicZone))
        return "reports/patient"
    }

    private fun historyFor(patientVisits: List<Visit>): List<PatientHistoryVisit> {
        val visitIds = patientVisits.map { requireNotNull(it.id) }
        val diagnosesByVisit = visitDiagnoses.findAllByVisit_IdInOrderByIdAsc(visitIds)
            .groupBy({ it.visit.id }, { it.diagnosis.name })
        val prescriptionsByVisit = prescriptions.findForVisits(visitIds)
            .groupBy { it.visitId }

        return patientVisits.map { visit ->
            val (procedures, otherPrescriptions) = prescriptionsByVisit[visit.id].orEmpty().partition { it.isProcedure }
            PatientHistoryVisit(visit, diagnosesByVisit[visit.id].orEmpty(), otherPrescriptions, procedures)
        }
    }
}
