package ru.tusur.polyclinic.report

import org.springframework.beans.factory.annotation.Value
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.validation.BindingResult
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.server.ResponseStatusException
import ru.tusur.polyclinic.doctor.DoctorRepository
import ru.tusur.polyclinic.patient.PatientRepository
import ru.tusur.polyclinic.visit.Visit
import ru.tusur.polyclinic.visit.VisitRepository
import java.time.LocalDate
import java.time.ZoneId

@Controller
class VisitReportController(
    private val visits: VisitRepository,
    private val patients: PatientRepository,
    private val doctors: DoctorRepository,
    @Value("\${clinic.time-zone}") timeZone: String,
) {
    private val clinicZone = ZoneId.of(timeZone)

    @GetMapping("/visits")
    fun search(
        @ModelAttribute("period") period: VisitPeriod,
        errors: BindingResult,
        @RequestParam(defaultValue = "false") search: Boolean,
        model: Model,
    ): String {
        if (search || period.from != null || period.to != null || errors.hasErrors()) {
            model.addAttribute("matches", findVisits(period, errors))
        }
        return "visits/search"
    }

    @GetMapping("/reports/visits")
    fun visitReport(@ModelAttribute("period") period: VisitPeriod, errors: BindingResult, model: Model): String {
        val matches = findVisits(period, errors) ?: return "visits/search"
        model.addAttribute("matches", matches)
        model.addAttribute("formedOn", LocalDate.now(clinicZone))
        return "reports/visits"
    }

    @GetMapping("/reports/patients/{id}")
    fun patientReport(@PathVariable id: Long, model: Model): String {
        val patient = patients.findByIdOrNull(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
        model.addAttribute("patient", patient)
        model.addAttribute("visits", visits.findAllByPatient_IdOrderByOccurredAtDescIdDesc(id))
        model.addAttribute("formedOn", LocalDate.now(clinicZone))
        return "reports/patient"
    }

    @GetMapping("/reports/doctor-visits")
    fun doctorVisits(model: Model): String {
        model.addAttribute("doctorTotals", doctors.countVisitsByDoctor())
        return "reports/doctor-visits"
    }

    private fun findVisits(period: VisitPeriod, errors: BindingResult): List<Visit>? {
        period.validate(errors)
        if (errors.hasErrors()) return null

        val start = requireNotNull(period.from).atStartOfDay()
        val endExclusive = requireNotNull(period.to).plusDays(1).atStartOfDay()
        return visits.findForPeriod(start, endExclusive)
    }
}
