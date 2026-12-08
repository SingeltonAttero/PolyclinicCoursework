package ru.tusur.polyclinic.directory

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
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.servlet.mvc.support.RedirectAttributes
import ru.tusur.polyclinic.visit.ServiceCategory
import ru.tusur.polyclinic.web.DeleteConfirmation
import ru.tusur.polyclinic.web.isForeignKeyViolation
import java.sql.SQLException

@Controller
@RequestMapping("/directories")
class DirectoryController(private val directory: DirectoryService) {
    @ModelAttribute("directories")
    fun directories(): List<DirectoryKind> = DirectoryKind.entries

    @InitBinder("directoryForm")
    fun bindDirectoryForm(binder: WebDataBinder) {
        binder.registerCustomEditor(String::class.java, StringTrimmerEditor(true))
    }

    @GetMapping
    fun index(): String = "directories/index"

    @GetMapping("/{slug}")
    fun list(@PathVariable slug: String, model: Model): String {
        val kind = findKind(slug)
        model.addAttribute("kind", kind)
        model.addAttribute("entries", directory.entries(kind))
        return "directories/list"
    }

    @GetMapping("/{slug}/new")
    fun newEntry(@PathVariable slug: String, model: Model): String {
        val kind = findKind(slug)
        model.addAttribute("directoryForm", DirectoryForm())
        return showForm(kind, null, model)
    }

    @GetMapping("/{slug}/{id}/edit")
    fun editEntry(@PathVariable slug: String, @PathVariable id: Long, model: Model): String {
        val kind = findKind(slug)
        model.addAttribute("directoryForm", directory.editForm(kind, id))
        return showForm(kind, id, model)
    }

    @PostMapping("/{slug}")
    fun createEntry(
        @PathVariable slug: String,
        @Valid @ModelAttribute("directoryForm") form: DirectoryForm,
        errors: BindingResult,
        model: Model,
        redirect: RedirectAttributes,
    ): String = saveEntry(findKind(slug), null, form, errors, model, redirect)

    @PostMapping("/{slug}/{id}/edit")
    fun updateEntry(
        @PathVariable slug: String,
        @PathVariable id: Long,
        @Valid @ModelAttribute("directoryForm") form: DirectoryForm,
        errors: BindingResult,
        model: Model,
        redirect: RedirectAttributes,
    ): String {
        val kind = findKind(slug)
        directory.requireExisting(kind, id)
        return saveEntry(kind, id, form, errors, model, redirect)
    }

    @GetMapping("/{slug}/{id}/delete")
    fun confirmDelete(@PathVariable slug: String, @PathVariable id: Long, model: Model): String {
        val kind = findKind(slug)
        val entry = directory.entry(kind, id)
        model.addAttribute(
            "confirmation",
            DeleteConfirmation(
                title = "Удалить запись?",
                subject = entry.title,
                action = "/directories/$slug/$id/delete",
                cancelUrl = "/directories/$slug",
                detail = entry.detail.ifEmpty { null },
                context = "Справочник «${kind.title}»",
            ),
        )
        return "delete-confirmation"
    }

    @PostMapping("/{slug}/{id}/delete")
    fun deleteEntry(@PathVariable slug: String, @PathVariable id: Long, redirect: RedirectAttributes): String {
        val kind = findKind(slug)
        try {
            directory.delete(kind, id)
            redirect.addFlashAttribute("directoryStatus", "Запись удалена.")
        } catch (error: DataIntegrityViolationException) {
            if (!error.isForeignKeyViolation()) throw error
            redirect.addFlashAttribute("directoryError", kind.blockedDeletion)
        }
        return "redirect:/directories/$slug"
    }

    private fun saveEntry(
        kind: DirectoryKind,
        id: Long?,
        form: DirectoryForm,
        errors: BindingResult,
        model: Model,
        redirect: RedirectAttributes,
    ): String {
        form.validate(kind, errors)
        directory.validateReferences(kind, form, errors)
        if (errors.hasErrors()) return showForm(kind, id, model)

        try {
            directory.save(kind, id, form)
        } catch (error: DataIntegrityViolationException) {
            val duplicateName = (error.mostSpecificCause as? SQLException)?.sqlState == "23505"
            when {
                kind == DirectoryKind.SERVICE_TYPES && error.isForeignKeyViolation() ->
                    errors.rejectValue("category", "directoryForm.category.inUse")
                duplicateName && (kind == DirectoryKind.DIAGNOSES || kind == DirectoryKind.SERVICE_TYPES) ->
                    errors.rejectValue("name", "directoryForm.name.duplicate")
                else -> throw error
            }
            return showForm(kind, id, model)
        }
        redirect.addFlashAttribute("directoryStatus", "Запись сохранена.")
        return "redirect:/directories/${kind.slug}"
    }

    private fun showForm(kind: DirectoryKind, id: Long?, model: Model): String {
        model.addAttribute("kind", kind)
        model.addAttribute("entryId", id)
        if (kind == DirectoryKind.SERVICE_TYPES) {
            model.addAttribute("categories", ServiceCategory.entries)
        }
        if (kind == DirectoryKind.ROOMS) {
            model.addAttribute("departments", directory.entries(DirectoryKind.DEPARTMENTS))
        }
        if (kind == DirectoryKind.DOCTORS) {
            model.addAttribute("specialties", directory.entries(DirectoryKind.SPECIALTIES))
            model.addAttribute("rooms", directory.entries(DirectoryKind.ROOMS))
        }
        return "directories/form"
    }

    private fun findKind(slug: String): DirectoryKind = DirectoryKind.entries.firstOrNull { it.slug == slug }
        ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
}
