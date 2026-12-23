package ru.tusur.polyclinic.analysis

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import org.springframework.beans.propertyeditors.StringTrimmerEditor
import org.springframework.beans.factory.annotation.Value
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.repository.findByIdOrNull
import org.springframework.format.annotation.DateTimeFormat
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
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.servlet.mvc.support.RedirectAttributes
import ru.tusur.polyclinic.directory.DirectoryKind
import ru.tusur.polyclinic.directory.DirectoryService
import ru.tusur.polyclinic.patient.PatientRepository
import ru.tusur.polyclinic.visit.AnalysisTypeRepository
import ru.tusur.polyclinic.web.DeleteConfirmation
import ru.tusur.polyclinic.web.isForeignKeyViolation
import java.time.LocalDate
import java.time.ZoneId

class PerformedAnalysisForm {
    @field:NotNull(message = "Выберите вид анализа.")
    var analysisTypeId: Long? = null

    @field:NotNull(message = "Укажите дату проведения.")
    @field:DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    var performedOn: LocalDate? = null

    @field:NotBlank(message = "Введите результат анализа.")
    @field:Size(max = 255, message = "Результат должен быть не длиннее 255 символов.")
    var result: String? = null
}

@Controller
@RequestMapping("/patients/{patientId}/analyses")
class PerformedAnalysisController(
    private val patients: PatientRepository,
    private val analyses: PerformedAnalysisRepository,
    private val types: AnalysisTypeRepository,
    private val directories: DirectoryService,
    @Value("\${clinic.time-zone}") timeZone: String,
) {
    private val clinicZone = ZoneId.of(timeZone)

    @InitBinder("analysisForm")
    fun bindForm(binder: WebDataBinder) {
        binder.registerCustomEditor(String::class.java, StringTrimmerEditor(true))
    }

    @GetMapping("/new")
    fun newAnalysis(@PathVariable patientId: Long, model: Model): String {
        model.addAttribute("analysisForm", PerformedAnalysisForm())
        return showForm(patientId, null, model)
    }

    @GetMapping("/{id}/edit")
    fun editAnalysis(@PathVariable patientId: Long, @PathVariable id: Long, model: Model): String {
        val record = requireAnalysis(patientId, id)
        model.addAttribute("analysisForm", PerformedAnalysisForm().apply {
            analysisTypeId = record.analysisType.id
            performedOn = record.performedOn
            result = record.result
        })
        return showForm(patientId, id, model)
    }

    @PostMapping
    fun create(
        @PathVariable patientId: Long,
        @Valid @ModelAttribute("analysisForm") form: PerformedAnalysisForm,
        errors: BindingResult,
        model: Model,
        redirect: RedirectAttributes,
    ): String = save(patientId, null, form, errors, model, redirect)

    @PostMapping("/{id}/edit")
    fun update(
        @PathVariable patientId: Long,
        @PathVariable id: Long,
        @Valid @ModelAttribute("analysisForm") form: PerformedAnalysisForm,
        errors: BindingResult,
        model: Model,
        redirect: RedirectAttributes,
    ): String {
        requireAnalysis(patientId, id)
        return save(patientId, id, form, errors, model, redirect)
    }

    @GetMapping("/{id}/delete")
    fun confirmDelete(@PathVariable patientId: Long, @PathVariable id: Long, model: Model): String {
        val record = requireAnalysis(patientId, id)
        model.addAttribute(
            "confirmation",
            DeleteConfirmation(
                "Удалить результат анализа?",
                record.analysisType.name,
                "/patients/$patientId/analyses/$id/delete",
                "/patients/$patientId",
                record.result,
            ),
        )
        return "delete-confirmation"
    }

    @PostMapping("/{id}/delete")
    fun delete(@PathVariable patientId: Long, @PathVariable id: Long, redirect: RedirectAttributes): String {
        if (analyses.deleteForPatient(id, patientId) == 0) throw ResponseStatusException(HttpStatus.NOT_FOUND)
        redirect.addFlashAttribute("patientStatus", "Результат анализа удалён.")
        return "redirect:/patients/$patientId"
    }

    private fun save(
        patientId: Long,
        id: Long?,
        form: PerformedAnalysisForm,
        errors: BindingResult,
        model: Model,
        redirect: RedirectAttributes,
    ): String {
        requirePatient(patientId)
        val type = form.analysisTypeId?.let(types::findByIdOrNull)
        if (type == null && !errors.hasFieldErrors("analysisTypeId")) {
            errors.rejectValue("analysisTypeId", "analysisForm.analysisTypeId.notFound")
        }
        val date = form.performedOn
        if (date != null && (date.year < 1 || date.isAfter(LocalDate.now(clinicZone)))) {
            errors.rejectValue("performedOn", "analysisForm.performedOn.invalid")
        }
        if (errors.hasErrors()) return showForm(patientId, id, model)

        val selectedType = requireNotNull(type)
        val performedOn = requireNotNull(date)
        val result = requireNotNull(form.result)
        try {
            if (id == null) {
                analyses.saveAndFlush(PerformedAnalysis(patientId, selectedType, performedOn, result))
            } else if (analyses.updateForPatient(id, patientId, selectedType, performedOn, result) == 0) {
                throw ResponseStatusException(HttpStatus.NOT_FOUND)
            }
        } catch (error: DataIntegrityViolationException) {
            if (!error.isForeignKeyViolation()) throw error
            errors.reject("analysisForm.referencesChanged")
            return showForm(patientId, id, model)
        }
        redirect.addFlashAttribute("patientStatus", "Результат анализа сохранён.")
        return "redirect:/patients/$patientId"
    }

    private fun showForm(patientId: Long, id: Long?, model: Model): String {
        model.addAttribute("patient", requirePatient(patientId))
        model.addAttribute("analysisId", id)
        model.addAttribute("analysisTypes", directories.entries(DirectoryKind.ANALYSIS_TYPES))
        return "patients/analysis-form"
    }

    private fun requirePatient(id: Long) = patients.findByIdOrNull(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)

    private fun requireAnalysis(patientId: Long, id: Long) =
        analyses.findByIdAndPatientId(id, patientId) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
}
