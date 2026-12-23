package ru.tusur.polyclinic.patient

import jakarta.validation.Valid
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
import ru.tusur.polyclinic.analysis.PerformedAnalysisRepository
import ru.tusur.polyclinic.visit.VisitRepository
import ru.tusur.polyclinic.web.DeleteConfirmation
import ru.tusur.polyclinic.web.isForeignKeyViolation
import java.time.LocalDate

@Controller
@RequestMapping("/patients")
class PatientController(
    private val patients: PatientRepository,
    private val visits: VisitRepository,
    private val analyses: PerformedAnalysisRepository,
) {
    @InitBinder("patientForm")
    fun bindPatientForm(binder: WebDataBinder) {
        binder.registerCustomEditor(String::class.java, StringTrimmerEditor(true))
    }

    @GetMapping
    fun directory(@RequestParam(defaultValue = "") surname: String, model: Model): String {
        val prefix = surname.trim()
        model.addAttribute("surname", prefix)
        model.addAttribute("patients", patients.findAllByLastNameStartingWithIgnoreCase(prefix, patientNameOrder))
        return "patients/list"
    }

    @GetMapping("/new")
    fun newPatient(model: Model): String {
        model.addAttribute("patientForm", PatientForm())
        return "patients/form"
    }

    @PostMapping
    fun createPatient(
        @Valid @ModelAttribute("patientForm") form: PatientForm,
        errors: BindingResult,
        redirect: RedirectAttributes,
    ): String {
        if (hasInvalidFields(form, errors)) {
            return "patients/form"
        }

        val patient = patients.save(form.toPatient())
        redirect.addFlashAttribute("patientStatus", "Карточка сохранена.")
        return "redirect:/patients/${patient.id}"
    }

    @GetMapping("/{id}")
    fun patient(@PathVariable id: Long, model: Model): String {
        model.addAttribute("patient", findPatient(id))
        model.addAttribute("visits", visits.findAllByPatient_IdOrderByOccurredAtDescIdDesc(id))
        model.addAttribute("analyses", analyses.findAllByPatientIdOrderByPerformedOnDescIdDesc(id))
        return "patients/card"
    }

    @GetMapping("/{id}/edit")
    fun editPatient(@PathVariable id: Long, model: Model): String {
        model.addAttribute("patientId", id)
        model.addAttribute("patientForm", PatientForm.from(findPatient(id)))
        return "patients/form"
    }

    @Transactional
    @PostMapping("/{id}/edit")
    fun updatePatient(
        @PathVariable id: Long,
        @Valid @ModelAttribute("patientForm") form: PatientForm,
        errors: BindingResult,
        model: Model,
        redirect: RedirectAttributes,
    ): String {
        findPatient(id)
        if (hasInvalidFields(form, errors)) {
            model.addAttribute("patientId", id)
            return "patients/form"
        }

        patients.save(form.toPatient(id))
        redirect.addFlashAttribute("patientStatus", "Изменения сохранены.")
        return "redirect:/patients/$id"
    }

    @GetMapping("/{id}/delete")
    fun confirmDelete(@PathVariable id: Long, model: Model): String {
        val patient = findPatient(id)
        model.addAttribute(
            "confirmation",
            DeleteConfirmation("Удалить пациента?", patient.fullName, "/patients/$id/delete", "/patients/$id"),
        )
        return "delete-confirmation"
    }

    @PostMapping("/{id}/delete")
    fun deletePatient(@PathVariable id: Long, redirect: RedirectAttributes): String {
        try {
            if (patients.deletePatient(id) == 0) throw ResponseStatusException(HttpStatus.NOT_FOUND)
        } catch (error: DataIntegrityViolationException) {
            if (!error.isForeignKeyViolation()) throw error
            redirect.addFlashAttribute("patientError", "У пациента есть приёмы или результаты анализов, поэтому карточку нельзя удалить.")
            return "redirect:/patients/$id"
        }
        redirect.addFlashAttribute("patientStatus", "Карточка пациента удалена.")
        return "redirect:/patients"
    }

    private fun findPatient(id: Long): Patient = patients.findByIdOrNull(id)
        ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)

    private fun hasInvalidFields(form: PatientForm, errors: BindingResult): Boolean {
        if (form.birthDate?.isBefore(LocalDate.of(1, 1, 1)) == true) {
            errors.rejectValue("birthDate", "patient.birthDate.beforeCommonEra")
        }
        return errors.hasErrors()
    }
}
