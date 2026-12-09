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
import ru.tusur.polyclinic.web.DeleteConfirmation
import ru.tusur.polyclinic.web.isForeignKeyViolation

@Controller
@RequestMapping("/visits/{visitId}/prescriptions")
class PrescriptionController(
    private val visits: VisitRepository,
    private val prescriptions: PrescriptionRepository,
    private val serviceTypes: ServiceTypeRepository,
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
        model: Model,
    ): String {
        model.addAttribute("prescriptionForm", PrescriptionForm())
        return showForm(visits.requireVisit(visitId), null, procedure, model)
    }

    @GetMapping("/{id}/edit")
    fun editPrescription(@PathVariable visitId: Long, @PathVariable id: Long, model: Model): String {
        val visit = visits.requireVisit(visitId)
        val prescription = requirePrescription(visitId, id)
        model.addAttribute("prescriptionForm", PrescriptionForm.from(prescription))
        return showForm(visit, id, prescription.isProcedure, model)
    }

    @PostMapping
    fun createPrescription(
        @PathVariable visitId: Long,
        @RequestParam(defaultValue = "false") procedure: Boolean,
        @Valid @ModelAttribute("prescriptionForm") form: PrescriptionForm,
        errors: BindingResult,
        model: Model,
        redirect: RedirectAttributes,
    ): String = savePrescription(visits.requireVisit(visitId), null, procedure, form, errors, model, redirect)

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
        return savePrescription(visit, id, prescription.isProcedure, form, errors, model, redirect)
    }

    @GetMapping("/{id}/delete")
    fun confirmDelete(@PathVariable visitId: Long, @PathVariable id: Long, model: Model): String {
        val prescription = requirePrescription(visitId, id)
        val subject = if (prescription.isProcedure) prescription.serviceType?.name else prescription.instructions
        model.addAttribute(
            "confirmation",
            DeleteConfirmation(
                title = if (prescription.isProcedure) "Удалить медпроцедуру?" else "Удалить назначение?",
                subject = requireNotNull(subject),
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
        procedure: Boolean,
        form: PrescriptionForm,
        errors: BindingResult,
        model: Model,
        redirect: RedirectAttributes,
    ): String {
        form.validate(procedure, errors)
        val visitId = requireNotNull(visit.id)
        val serviceType = form.serviceTypeId?.let { serviceTypes.findByIdAndCategory(it, serviceCategory(procedure)) }
        if (form.serviceTypeId != null && serviceType == null) {
            errors.rejectValue("serviceTypeId", "prescriptionForm.serviceTypeId.notFound")
        }
        val diagnosisId = form.visitDiagnosisId.takeIf { procedure }
        val diagnosis = diagnosisId?.let { visitDiagnoses.findByIdAndVisit_Id(it, visitId) }
        if (diagnosisId != null && diagnosis == null) {
            errors.rejectValue("visitDiagnosisId", "prescriptionForm.visitDiagnosisId.notFound")
        }
        if (errors.hasErrors()) return showForm(visit, id, procedure, model)

        val prescription = Prescription(
            visit = visit,
            instructions = form.instructions,
            startsOn = form.startsOn.takeUnless { procedure },
            endsOn = form.endsOn.takeUnless { procedure },
            serviceType = serviceType,
            visitDiagnosis = diagnosis,
            prescribedOn = form.prescribedOn.takeIf { procedure },
            performedOn = form.performedOn.takeIf { procedure },
            id = id,
        )
        try {
            prescriptions.saveAndFlush(prescription)
        } catch (error: DataIntegrityViolationException) {
            if (!error.isForeignKeyViolation()) throw error
            errors.reject("prescriptionForm.referencesChanged")
            return showForm(visits.requireVisit(visitId), id, procedure, model)
        }
        redirect.addFlashAttribute("visitStatus", if (procedure) "Медпроцедура сохранена." else "Назначение сохранено.")
        return "redirect:/visits/$visitId"
    }

    private fun requirePrescription(visitId: Long, id: Long): Prescription = prescriptions.findByIdAndVisit_Id(id, visitId)
        ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)

    private fun showForm(visit: Visit, id: Long?, procedure: Boolean, model: Model): String {
        model.addAttribute("visit", visit)
        model.addAttribute("prescriptionId", id)
        model.addAttribute("procedure", procedure)
        model.addAttribute("formTitle", when {
            procedure && id == null -> "Назначить медпроцедуру"
            procedure -> "Редактирование медпроцедуры"
            id == null -> "Новое назначение"
            else -> "Редактирование назначения"
        })
        model.addAttribute("serviceTypes", serviceTypes.findAllByCategoryOrderByNameAsc(serviceCategory(procedure)))
        if (procedure) {
            model.addAttribute("visitDiagnoses", visitDiagnoses.findAllByVisit_IdOrderByIdAsc(requireNotNull(visit.id)))
        }
        return "visits/prescription-form"
    }

    private fun serviceCategory(procedure: Boolean): ServiceCategory =
        if (procedure) ServiceCategory.PROCEDURE else ServiceCategory.ANALYSIS
}
