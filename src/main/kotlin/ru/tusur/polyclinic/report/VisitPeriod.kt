package ru.tusur.polyclinic.report

import org.springframework.format.annotation.DateTimeFormat
import org.springframework.validation.BindingResult
import java.time.LocalDate

class VisitPeriod {
    @field:DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    var from: LocalDate? = null

    @field:DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    var to: LocalDate? = null

    fun validate(errors: BindingResult) {
        val fromDate = from
        val toDate = to
        if (!errors.hasFieldErrors("from")) {
            if (fromDate == null) {
                errors.rejectValue("from", "period.from.required")
            } else if (fromDate.year !in 1..9999) {
                errors.rejectValue("from", "period.date.outOfRange")
            }
        }
        if (!errors.hasFieldErrors("to")) {
            if (toDate == null) {
                errors.rejectValue("to", "period.to.required")
            } else if (toDate.year !in 1..9999) {
                errors.rejectValue("to", "period.date.outOfRange")
            }
        }
        if (!errors.hasErrors() && fromDate != null && toDate != null && toDate.isBefore(fromDate)) {
            errors.rejectValue("to", "period.to.beforeFrom")
        }
    }
}
