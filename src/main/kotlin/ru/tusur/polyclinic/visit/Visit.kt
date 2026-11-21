package ru.tusur.polyclinic.visit

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import ru.tusur.polyclinic.doctor.Doctor
import ru.tusur.polyclinic.patient.Patient
import java.time.LocalDateTime

@Entity
@Table(name = "visits")
class Visit(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    val patient: Patient,
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "doctor_id", nullable = false)
    val doctor: Doctor,
    @Column(name = "occurred_at", nullable = false)
    val occurredAt: LocalDateTime,
    @Column(length = 255)
    val complaints: String?,
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
)
