package ru.tusur.polyclinic.doctor

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

interface DoctorVisitTotal {
    val doctorId: Long
    val fullName: String
    val visitCount: Long
}

interface DoctorRepository : JpaRepository<Doctor, Long> {
    fun findAllByOrderByLastNameAscFirstNameAscPatronymicAscIdAsc(): List<Doctor>

    @Query(
        value = """
            SELECT doctor.id AS "doctorId",
                   concat_ws(' ', doctor.last_name, doctor.first_name, doctor.patronymic) AS "fullName",
                   count(visit.id) AS "visitCount"
            FROM doctors doctor
            LEFT JOIN visits visit ON visit.doctor_id = doctor.id
            GROUP BY doctor.id, doctor.last_name, doctor.first_name, doctor.patronymic
            ORDER BY count(visit.id) DESC, doctor.last_name, doctor.first_name, doctor.patronymic, doctor.id
        """,
        nativeQuery = true,
    )
    fun countVisitsByDoctor(): List<DoctorVisitTotal>
}
