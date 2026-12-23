package ru.tusur.polyclinic.visit

import jakarta.validation.Valid
import org.springframework.beans.propertyeditors.StringTrimmerEditor
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Controller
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
import ru.tusur.polyclinic.directory.DirectoryService
import ru.tusur.polyclinic.web.DeleteConfirmation
import ru.tusur.polyclinic.web.isForeignKeyViolation

@Controller
@RequestMapping("/visits/{visitId}/prescriptions")
class PrescriptionController(
    private val visits: VisitRepository,
    private val prescriptions: PrescriptionRepository,
    private val directories: DirectoryService,
    private val visitDiagnoses: VisitDiagnosisRepository,
) {
    @InitBinder("prescriptionForm")
    fun bindPrescriptionForm(binder: WebDataBinder) {
        binder.registerCustomEditor(String::class.java, StringTrimmerEditor(true))
    }

    @GetMapping("/new")
    fun newPrescription(
        @PathVariable visitId: Long,
        @RequestParam(defaultValue = "false") procedure: Boolean,
        @RequestParam(required = false) kind: PrescriptionKind?,
        model: Model,
    ): String {
        model.addAttribute("prescriptionForm", PrescriptionForm())
        return showForm(visits.requireVisit(visitId), null, requestedKind(kind, procedure), model)
    }

    @GetMapping("/{id}/edit")
    fun editPrescription(@PathVariable visitId: Long, @PathVariable id: Long, model: Model): String {
        val visit = visits.requireVisit(visitId)
        val prescription = requirePrescription(visitId, id)
        model.addAttribute("prescriptionForm", PrescriptionForm.from(prescription))
        return showForm(visit, id, prescription.kind, model)
    }

    @PostMapping
    fun createPrescription(
        @PathVariable visitId: Long,
        @RequestParam(defaultValue = "false") procedure: Boolean,
        @RequestParam(required = false) kind: PrescriptionKind?,
        @Valid @ModelAttribute("prescriptionForm") form: PrescriptionForm,
        errors: BindingResult,
        model: Model,
        redirect: RedirectAttributes,
    ): String = savePrescription(
        visits.requireVisit(visitId), null, requestedKind(kind, procedure, form.serviceTypeId), form, errors, model, redirect,
    )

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
        val prescription = requirePrescription(visitId, id)
        return savePrescription(visit, id, prescription.kind, form, errors, model, redirect)
    }

    @GetMapping("/{id}/delete")
    fun confirmDelete(@PathVariable visitId: Long, @PathVariable id: Long, model: Model): String {
        val prescription = requirePrescription(visitId, id)
        model.addAttribute(
            "confirmation",
            DeleteConfirmation(
                title = if (prescription.isProcedure) "Удалить медпроцедуру?" else "Удалить назначение?",
                subject = prescription.subject,
                action = "/visits/$visitId/prescriptions/$id/delete",
                cancelUrl = "/visits/$visitId",
                context = "Приём № $visitId",
            ),
        )
        return "delete-confirmation"
    }

    @PostMapping("/{id}/delete")
    fun deletePrescription(@PathVariable visitId: Long, @PathVariable id: Long, redirect: RedirectAttributes): String {
        val prescription = requirePrescription(visitId, id)
        if (!prescriptions.delete(visitId, id, prescription.kind)) throw ResponseStatusException(HttpStatus.NOT_FOUND)
        redirect.addFlashAttribute("visitStatus", "Назначение удалено.")
        return "redirect:/visits/$visitId"
    }

    private fun savePrescription(
        visit: Visit,
        id: Long?,
        kind: PrescriptionKind,
        form: PrescriptionForm,
        errors: BindingResult,
        model: Model,
        redirect: RedirectAttributes,
    ): String {
        form.validate(kind, errors)
        val visitId = requireNotNull(visit.id)
        val typeId = form.serviceTypeId
        val catalog = kind.catalog
        if (catalog != null && typeId != null && !directories.contains(catalog, typeId)) {
            errors.rejectValue("serviceTypeId", "prescriptionForm.serviceTypeId.notFound")
        }
        val diagnosisId = form.visitDiagnosisId
        if (kind.diagnosisRequired && diagnosisId != null && visitDiagnoses.findByIdAndVisit_Id(diagnosisId, visitId) == null) {
            errors.rejectValue("visitDiagnosisId", "prescriptionForm.visitDiagnosisId.notFound")
        }
        if (errors.hasErrors()) return showForm(visit, id, kind, model)

        try {
            if (!prescriptions.save(visitId, id, kind, form)) {
                errors.reject("prescriptionForm.referencesChanged")
            }
        } catch (error: DataIntegrityViolationException) {
            if (!error.isForeignKeyViolation()) throw error
            errors.reject("prescriptionForm.referencesChanged")
        }
        if (errors.hasErrors()) return showForm(visits.requireVisit(visitId), id, kind, model)

        redirect.addFlashAttribute("visitStatus", kind.savedMessage)
        return "redirect:/visits/$visitId"
    }

    private fun requirePrescription(visitId: Long, id: Long): Prescription = prescriptions.find(visitId, id)
        ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)

    private fun showForm(visit: Visit, id: Long?, kind: PrescriptionKind, model: Model): String {
        model.addAttribute("visit", visit)
        model.addAttribute("prescriptionId", id)
        model.addAttribute("kind", kind)
        model.addAttribute("formTitle", if (id == null) kind.createLabel else kind.editLabel)
        kind.catalog?.let { model.addAttribute("serviceTypes", directories.entries(it)) }
        if (kind.diagnosisRequired) {
            model.addAttribute("visitDiagnoses", visitDiagnoses.findAllByVisit_IdOrderByIdAsc(requireNotNull(visit.id)))
        }
        return "visits/prescription-form"
    }

    private fun requestedKind(kind: PrescriptionKind?, procedure: Boolean, serviceTypeId: Long? = null): PrescriptionKind =
        kind ?: when {
            procedure -> PrescriptionKind.PROCEDURE
            serviceTypeId != null -> PrescriptionKind.ANALYSIS
            else -> PrescriptionKind.RECOMMENDATION
        }
}
