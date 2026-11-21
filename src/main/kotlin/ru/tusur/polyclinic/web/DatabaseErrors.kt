package ru.tusur.polyclinic.web

import org.springframework.dao.DataIntegrityViolationException
import java.sql.SQLException

internal fun DataIntegrityViolationException.isForeignKeyViolation(): Boolean =
    (mostSpecificCause as? SQLException)?.sqlState == "23503"
