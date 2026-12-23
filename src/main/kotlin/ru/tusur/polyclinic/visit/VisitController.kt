package ru.tusur.polyclinic.visit

import jakarta.validation.Valid
import org.springframework.beans.factory.annotation.Value
import org.springframework.beans.propertyeditors.StringTrimmerEditor
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Controller
import org.springframework.transaction.annotation.Transactional
import org.springframework.ui.Model
import org.springframework.validation.BindingResult
import org.springframework.web.bind.WebDataBinder
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.InitBinder
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.servlet.mvc.support.RedirectAttributes
import ru.tusur.polyclinic.doctor.DoctorRepository
import ru.tusur.polyclinic.patient.PatientRepository
import ru.tusur.polyclinic.patient.patientNameOrder
import ru.tusur.polyclinic.web.DeleteConfirmation
import ru.tusur.polyclinic.web.isForeignKeyViolation
import java.time.LocalDateTime
import java.time.ZoneId

@Controller
@RequestMapping("/visits")
class VisitController(
    private val visits: VisitRepository,
    private val patients: PatientRepository,
    private val doctors: DoctorRepository,
    private val visitDiagnoses: VisitDiagnosisRepository,
    private val prescriptions: PrescriptionRepository,
    @Value("\${clinic.time-zone}") timeZone: String,
) {
    private val clinicZone = ZoneId.of(timeZone)

    @InitBinder("visitForm")
    fun bindVisitForm(binder: WebDataBinder) {
        binder.registerCustomEditor(String::class.java, StringTrimmerEditor(true))
    }

    @GetMapping("/new")
    fun newVisit(@RequestParam(required = false) patientId: Long?, model: Model): String {
        if (patientId != null && !patients.existsById(patientId)) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND)
        }
        model.addAttribute("visitForm", VisitForm().apply { this.patientId = patientId })
        return showForm(null, model)
    }

    @Transactional
    @PostMapping
    fun createVisit(
        @Valid @ModelAttribute("visitForm") form: VisitForm,
        errors: BindingResult,
        model: Model,
        redirect: RedirectAttributes,
    ): String = saveVisit(null, form, errors, model, redirect)

    @GetMapping("/{id}/edit")
    fun editVisit(@PathVariable id: Long, model: Model): String {
        model.addAttribute("visitForm", VisitForm.from(visits.requireVisit(id)))
        return showForm(id, model)
    }

    @Transactional
    @PostMapping("/{id}/edit")
    fun updateVisit(
        @PathVariable id: Long,
        @Valid @ModelAttribute("visitForm") form: VisitForm,
        errors: BindingResult,
        model: Model,
        redirect: RedirectAttributes,
    ): String {
        visits.requireVisit(id)
        return saveVisit(id, form, errors, model, redirect)
    }

    private fun saveVisit(
        id: Long?,
        form: VisitForm,
        errors: BindingResult,
        model: Model,
        redirect: RedirectAttributes,
    ): String {
        val patient = form.patientId?.let { patients.findByIdOrNull(it) }
        val doctor = form.doctorId?.let { doctors.findByIdOrNull(it) }
        if (form.patientId != null && patient == null) {
            errors.rejectValue("patientId", "visitForm.patientId.notFound")
        }
        if (form.doctorId != null && doctor == null) {
            errors.rejectValue("doctorId", "visitForm.doctorId.notFound")
        }
        val occurredAt = form.occurredAt
        if (occurredAt != null && (occurredAt.year < 1 || occurredAt.isAfter(LocalDateTime.now(clinicZone)))) {
            errors.rejectValue("occurredAt", "visitForm.occurredAt.outOfRange")
        }
        if (errors.hasErrors()) {
            return showForm(id, model)
        }

        val visit = visits.save(
            Visit(requireNotNull(patient), requireNotNull(doctor), requireNotNull(occurredAt), form.complaints, id),
        )
        redirect.addFlashAttribute("visitStatus", "Приём сохранён.")
        return "redirect:/visits/${visit.id}"
    }

    @GetMapping("/{id}")
    fun visit(@PathVariable id: Long, model: Model): String {
        model.addAttribute("visit", visits.requireVisit(id))
        model.addAttribute("diagnoses", visitDiagnoses.findAllByVisit_IdOrderByIdAsc(id))
        val assignments = prescriptions.findForVisit(id)
        model.addAttribute("recommendations", assignments.filter { it.kind == PrescriptionKind.RECOMMENDATION })
        model.addAttribute("analysisOrders", assignments.filter { it.kind == PrescriptionKind.ANALYSIS })
        model.addAttribute("medications", assignments.filter { it.kind == PrescriptionKind.MEDICATION })
        model.addAttribute("procedures", assignments.filter { it.kind == PrescriptionKind.PROCEDURE })
        return "visits/card"
    }

    @GetMapping("/{id}/delete")
    fun confirmDelete(@PathVariable id: Long, model: Model): String {
        val visit = visits.requireVisit(id)
        model.addAttribute(
            "confirmation",
            DeleteConfirmation("Удалить приём?", "Приём № $id", "/visits/$id/delete", "/visits/$id", visit.patient.fullName),
        )
        return "delete-confirmation"
    }

    @PostMapping("/{id}/delete")
    fun deleteVisit(@PathVariable id: Long, redirect: RedirectAttributes): String {
        val patientId = visits.requireVisit(id).patient.id
        try {
            if (visits.deleteVisit(id) == 0) throw ResponseStatusException(HttpStatus.NOT_FOUND)
        } catch (error: DataIntegrityViolationException) {
            if (!error.isForeignKeyViolation()) throw error
            redirect.addFlashAttribute("visitError", "В приёме есть диагнозы или назначения. Уберите их перед удалением приёма.")
            return "redirect:/visits/$id"
        }
        redirect.addFlashAttribute("patientStatus", "Приём удалён.")
        return "redirect:/patients/$patientId"
    }

    private fun showForm(id: Long?, model: Model): String {
        model.addAttribute("visitId", id)
        model.addAttribute("patients", patients.findAll(patientNameOrder))
        model.addAttribute("doctors", doctors.findAllByOrderByLastNameAscFirstNameAscPatronymicAscIdAsc())
        return "visits/form"
    }
}
