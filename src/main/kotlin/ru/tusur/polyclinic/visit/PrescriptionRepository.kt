package ru.tusur.polyclinic.visit

import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import java.sql.ResultSet
import java.time.LocalDate

@Repository
class PrescriptionRepository(private val jdbc: JdbcClient) {
    fun findForVisit(visitId: Long): List<Prescription> = findForVisits(listOf(visitId))

    fun findForVisits(visitIds: Collection<Long>): List<Prescription> {
        if (visitIds.isEmpty()) return emptyList()
        return jdbc.sql("SELECT * FROM visit_assignments WHERE visit_id IN (:visitIds) ORDER BY id")
            .param("visitIds", visitIds).query { row, _ -> row.toPrescription() }.list()
    }

    fun find(visitId: Long, id: Long): Prescription? =
        jdbc.sql("SELECT * FROM visit_assignments WHERE visit_id = :visitId AND id = :id")
            .param("visitId", visitId).param("id", id).query { row, _ -> row.toPrescription() }.optional().orElse(null)

    fun save(visitId: Long, id: Long?, kind: PrescriptionKind, form: PrescriptionForm): Boolean {
        val sql = when (kind) {
            PrescriptionKind.RECOMMENDATION -> if (id == null) """
                INSERT INTO visit_recommendations (visit_id, instructions, starts_on, ends_on)
                VALUES (:visitId, :instructions, :startsOn, :endsOn)
            """ else """
                UPDATE visit_recommendations SET instructions = :instructions, starts_on = :startsOn, ends_on = :endsOn
                WHERE id = :id AND visit_id = :visitId
            """
            PrescriptionKind.ANALYSIS -> if (id == null) """
                INSERT INTO analysis_orders (visit_id, analysis_type_id, ordered_on, starts_on, ends_on, instructions)
                VALUES (:visitId, :typeId, :orderedOn, :startsOn, :endsOn, :instructions)
            """ else """
                UPDATE analysis_orders SET analysis_type_id = :typeId, ordered_on = :orderedOn,
                    starts_on = :startsOn, ends_on = :endsOn, instructions = :instructions
                WHERE id = :id AND visit_id = :visitId
            """
            PrescriptionKind.MEDICATION -> if (id == null) """
                INSERT INTO medication_orders (visit_diagnosis_id, medication_type_id, prescribed_on, instructions)
                SELECT id, :typeId, :orderedOn, :instructions FROM visit_diagnoses
                WHERE id = :diagnosisId AND visit_id = :visitId
            """ else """
                UPDATE medication_orders AS entry SET visit_diagnosis_id = chosen.id,
                    medication_type_id = :typeId, prescribed_on = :orderedOn, instructions = :instructions
                FROM visit_diagnoses AS chosen, visit_diagnoses AS previous
                WHERE entry.id = :id AND entry.visit_diagnosis_id = previous.id AND previous.visit_id = :visitId
                    AND chosen.id = :diagnosisId AND chosen.visit_id = :visitId
            """
            PrescriptionKind.PROCEDURE -> if (id == null) """
                INSERT INTO procedure_orders (visit_diagnosis_id, procedure_type_id, prescribed_on, performed_on, comment)
                SELECT id, :typeId, :orderedOn, :performedOn, :instructions FROM visit_diagnoses
                WHERE id = :diagnosisId AND visit_id = :visitId
            """ else """
                UPDATE procedure_orders AS entry SET visit_diagnosis_id = chosen.id,
                    procedure_type_id = :typeId, prescribed_on = :orderedOn, performed_on = :performedOn, comment = :instructions
                FROM visit_diagnoses AS chosen, visit_diagnoses AS previous
                WHERE entry.id = :id AND entry.visit_diagnosis_id = previous.id AND previous.visit_id = :visitId
                    AND chosen.id = :diagnosisId AND chosen.visit_id = :visitId
            """
        }
        return jdbc.sql(sql).params(
            mapOf(
                "visitId" to visitId,
                "id" to id,
                "instructions" to form.instructions,
                "startsOn" to form.startsOn,
                "endsOn" to form.endsOn,
                "typeId" to form.serviceTypeId,
                "orderedOn" to form.prescribedOn,
                "diagnosisId" to form.visitDiagnosisId,
                "performedOn" to form.performedOn,
            ),
        ).update() == 1
    }

    fun delete(visitId: Long, id: Long, kind: PrescriptionKind): Boolean {
        val sql = when (kind) {
            PrescriptionKind.RECOMMENDATION -> "DELETE FROM visit_recommendations WHERE id = :id AND visit_id = :visitId"
            PrescriptionKind.ANALYSIS -> "DELETE FROM analysis_orders WHERE id = :id AND visit_id = :visitId"
            PrescriptionKind.MEDICATION -> """
                DELETE FROM medication_orders AS entry USING visit_diagnoses AS d
                WHERE entry.id = :id AND entry.visit_diagnosis_id = d.id AND d.visit_id = :visitId
            """
            PrescriptionKind.PROCEDURE -> """
                DELETE FROM procedure_orders AS entry USING visit_diagnoses AS d
                WHERE entry.id = :id AND entry.visit_diagnosis_id = d.id AND d.visit_id = :visitId
            """
        }
        return jdbc.sql(sql).param("visitId", visitId).param("id", id).update() == 1
    }

    private fun ResultSet.toPrescription() = Prescription(
        id = getLong("id"),
        visitId = getLong("visit_id"),
        kind = PrescriptionKind.valueOf(getString("kind")),
        instructions = getString("instructions"),
        startsOn = getObject("starts_on", LocalDate::class.java),
        endsOn = getObject("ends_on", LocalDate::class.java),
        typeId = getObject("type_id", Long::class.javaObjectType),
        typeName = getString("type_name"),
        visitDiagnosisId = getObject("visit_diagnosis_id", Long::class.javaObjectType),
        diagnosisName = getString("diagnosis_name"),
        orderedOn = getObject("ordered_on", LocalDate::class.java),
        performedOn = getObject("performed_on", LocalDate::class.java),
        legacy = getBoolean("legacy"),
    )
}
