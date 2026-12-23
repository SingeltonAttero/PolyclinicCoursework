package ru.tusur.polyclinic.visit

import jakarta.validation.Valid
import jakarta.validation.constraints.NotNull
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Controller
import org.springframework.transaction.annotation.Transactional
import org.springframework.ui.Model
import org.springframework.validation.BindingResult
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.servlet.mvc.support.RedirectAttributes
import ru.tusur.polyclinic.web.isForeignKeyViolation

class VisitDiagnosisForm {
    @field:NotNull(message = "Выберите диагноз.")
    var diagnosisId: Long? = null
}

@Controller
@RequestMapping("/visits/{visitId}/diagnoses")
class VisitDiagnosisController(
    private val visits: VisitRepository,
    private val diagnoses: DiagnosisRepository,
    private val visitDiagnoses: VisitDiagnosisRepository,
) {
    @GetMapping("/new")
    fun newDiagnosis(@PathVariable visitId: Long, model: Model): String {
        model.addAttribute("visitDiagnosisForm", VisitDiagnosisForm())
        return showForm(visits.requireVisit(visitId), model)
    }

    @Transactional
    @PostMapping
    fun addDiagnosis(
        @PathVariable visitId: Long,
        @Valid @ModelAttribute("visitDiagnosisForm") form: VisitDiagnosisForm,
        errors: BindingResult,
        model: Model,
        redirect: RedirectAttributes,
    ): String {
        val visit = visits.requireVisit(visitId)
        if (errors.hasErrors()) return showForm(visit, model)

        val diagnosisId = requireNotNull(form.diagnosisId)
        if (!diagnoses.existsById(diagnosisId)) {
            errors.rejectValue("diagnosisId", "visitDiagnosisForm.diagnosisId.notFound")
        } else if (visitDiagnoses.addIfAbsent(visitId, diagnosisId) == 0) {
            errors.rejectValue("diagnosisId", "visitDiagnosisForm.diagnosisId.duplicate")
        }
        if (errors.hasErrors()) return showForm(visit, model)

        redirect.addFlashAttribute("visitStatus", "Диагноз добавлен.")
        return "redirect:/visits/$visitId"
    }

    @PostMapping("/{id}/remove")
    fun removeDiagnosis(@PathVariable visitId: Long, @PathVariable id: Long, redirect: RedirectAttributes): String {
        try {
            if (visitDiagnoses.removeFromVisit(visitId, id) == 0) throw ResponseStatusException(HttpStatus.NOT_FOUND)
        } catch (error: DataIntegrityViolationException) {
            if (!error.isForeignKeyViolation()) throw error
            redirect.addFlashAttribute("visitError", "К диагнозу привязаны лекарства или медпроцедуры. Сначала измените или удалите эти назначения.")
            return "redirect:/visits/$visitId"
        }
        redirect.addFlashAttribute("visitStatus", "Диагноз убран из приёма.")
        return "redirect:/visits/$visitId"
    }

    private fun showForm(visit: Visit, model: Model): String {
        model.addAttribute("visit", visit)
        model.addAttribute("diagnoses", diagnoses.findAllByOrderByNameAsc())
        return "visits/diagnosis-form"
    }
}
