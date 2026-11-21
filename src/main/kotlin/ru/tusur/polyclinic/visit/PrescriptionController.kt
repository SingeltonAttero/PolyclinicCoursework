package ru.tusur.polyclinic.visit

import jakarta.validation.Valid
import org.springframework.beans.propertyeditors.StringTrimmerEditor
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
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.servlet.mvc.support.RedirectAttributes
import ru.tusur.polyclinic.web.DeleteConfirmation

@Controller
@RequestMapping("/visits/{visitId}/prescriptions")
class PrescriptionController(
    private val visits: VisitRepository,
    private val prescriptions: PrescriptionRepository,
    private val analysisTypes: AnalysisTypeRepository,
) {
    @InitBinder("prescriptionForm")
    fun bindPrescriptionForm(binder: WebDataBinder) {
        binder.registerCustomEditor(String::class.java, StringTrimmerEditor(true))
    }

    @GetMapping("/new")
    fun newPrescription(@PathVariable visitId: Long, model: Model): String {
        model.addAttribute("prescriptionForm", PrescriptionForm())
        return showForm(visits.requireVisit(visitId), null, model)
    }

    @GetMapping("/{id}/edit")
    fun editPrescription(@PathVariable visitId: Long, @PathVariable id: Long, model: Model): String {
        val visit = visits.requireVisit(visitId)
        model.addAttribute("prescriptionForm", PrescriptionForm.from(requirePrescription(visitId, id)))
        return showForm(visit, id, model)
    }

    @Transactional
    @PostMapping
    fun createPrescription(
        @PathVariable visitId: Long,
        @Valid @ModelAttribute("prescriptionForm") form: PrescriptionForm,
        errors: BindingResult,
        model: Model,
        redirect: RedirectAttributes,
    ): String = savePrescription(visits.requireVisit(visitId), null, form, errors, model, redirect)

    @Transactional
    @PostMapping("/{id}/edit")
    fun updatePrescription(
        @PathVariable visitId: Long,
        @PathVariable id: Long,
        @Valid @ModelAttribute("prescriptionForm") form: PrescriptionForm,
        errors: BindingResult,
        model: Model,
        redirect: RedirectAttributes,
    ): String {
        val visit = visits.requireVisit(visitId)
        requirePrescription(visitId, id)
        return savePrescription(visit, id, form, errors, model, redirect)
    }

    @GetMapping("/{id}/delete")
    fun confirmDelete(@PathVariable visitId: Long, @PathVariable id: Long, model: Model): String {
        val prescription = requirePrescription(visitId, id)
        model.addAttribute(
            "confirmation",
            DeleteConfirmation(
                title = "Удалить назначение?",
                subject = prescription.instructions,
                action = "/visits/$visitId/prescriptions/$id/delete",
                cancelUrl = "/visits/$visitId",
                context = "Приём № $visitId",
            ),
        )
        return "delete-confirmation"
    }

    @PostMapping("/{id}/delete")
    fun deletePrescription(@PathVariable visitId: Long, @PathVariable id: Long, redirect: RedirectAttributes): String {
        if (prescriptions.deleteFromVisit(visitId, id) == 0) throw ResponseStatusException(HttpStatus.NOT_FOUND)
        redirect.addFlashAttribute("visitStatus", "Назначение удалено.")
        return "redirect:/visits/$visitId"
    }

    private fun savePrescription(
        visit: Visit,
        id: Long?,
        form: PrescriptionForm,
        errors: BindingResult,
        model: Model,
        redirect: RedirectAttributes,
    ): String {
        val analysisType = form.analysisTypeId?.let { analysisTypes.findByIdOrNull(it) }
        if (form.analysisTypeId != null && analysisType == null) {
            errors.rejectValue("analysisTypeId", "prescriptionForm.analysisTypeId.notFound")
        }
        val startsOn = form.startsOn
        val endsOn = form.endsOn
        if (startsOn != null && startsOn.year !in 1..9999) {
            errors.rejectValue("startsOn", "prescriptionForm.date.outOfRange")
        }
        if (endsOn != null && endsOn.year !in 1..9999) {
            errors.rejectValue("endsOn", "prescriptionForm.date.outOfRange")
        } else if (startsOn != null && endsOn != null && endsOn.isBefore(startsOn)) {
            errors.rejectValue("endsOn", "prescriptionForm.endsOn.beforeStart")
        }
        if (errors.hasErrors()) return showForm(visit, id, model)

        prescriptions.save(Prescription(visit, requireNotNull(form.instructions), startsOn, endsOn, analysisType, id))
        redirect.addFlashAttribute("visitStatus", "Назначение сохранено.")
        return "redirect:/visits/${visit.id}"
    }

    private fun requirePrescription(visitId: Long, id: Long): Prescription = prescriptions.findByIdAndVisit_Id(id, visitId)
        ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)

    private fun showForm(visit: Visit, id: Long?, model: Model): String {
        model.addAttribute("visit", visit)
        model.addAttribute("prescriptionId", id)
        model.addAttribute("analysisTypes", analysisTypes.findAllByOrderByNameAsc())
        return "visits/prescription-form"
    }
}
