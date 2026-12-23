package ru.tusur.polyclinic.visit

import org.springframework.validation.BeanPropertyBindingResult
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class PrescriptionFormTest {
    @Test
    fun `a procedure can be saved before it is performed`() {
        val form = PrescriptionForm().apply {
            serviceTypeId = 1L
            visitDiagnosisId = 2L
            prescribedOn = LocalDate.of(2026, 12, 14)
        }

        assertFalse(errors(form, PrescriptionKind.PROCEDURE).hasErrors())
    }

    @Test
    fun `a procedure cannot predate its prescription`() {
        val form = PrescriptionForm().apply {
            serviceTypeId = 1L
            visitDiagnosisId = 2L
            prescribedOn = LocalDate.of(2026, 12, 14)
            performedOn = LocalDate.of(2026, 12, 13)
        }

        assertEquals("prescriptionForm.performedOn.beforeStart", errors(form, PrescriptionKind.PROCEDURE).getFieldError("performedOn")?.code)
    }

    @Test
    fun `a medicine requires its own type and a diagnosis`() {
        val form = PrescriptionForm().apply { prescribedOn = LocalDate.of(2026, 12, 14) }

        assertEquals(
            setOf("serviceTypeId", "visitDiagnosisId"),
            errors(form, PrescriptionKind.MEDICATION).fieldErrors.map { it.field }.toSet(),
        )
    }

    @Test
    fun `a migrated referral can keep its unknown order date`() {
        val form = PrescriptionForm().apply {
            serviceTypeId = 1L
            instructions = "Учебное направление"
            startsOn = LocalDate.of(2026, 12, 14)
            endsOn = LocalDate.of(2026, 12, 17)
        }

        assertFalse(errors(form, PrescriptionKind.ANALYSIS).hasErrors())
    }

    private fun errors(form: PrescriptionForm, kind: PrescriptionKind) =
        BeanPropertyBindingResult(form, "prescriptionForm").also { form.validate(kind, it) }
}
