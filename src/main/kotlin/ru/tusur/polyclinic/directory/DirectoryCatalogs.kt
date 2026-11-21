package ru.tusur.polyclinic.directory

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.JpaRepository

@Entity
@Table(name = "departments")
class Department(
    @Column(nullable = false, length = 100)
    val name: String,
    @Column(nullable = false)
    val floor: Int,
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
)

interface DepartmentRepository : JpaRepository<Department, Long> {
    fun findAllByOrderByNameAscIdAsc(): List<Department>
}

@Entity
@Table(name = "rooms")
class Room(
    @Column(name = "room_number", nullable = false, length = 20)
    val number: String,
    @Column(name = "department_id", nullable = false)
    val departmentId: Long,
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
)

interface RoomRepository : JpaRepository<Room, Long> {
    fun findAllByOrderByNumberAscIdAsc(): List<Room>
}

@Entity
@Table(name = "specialties")
class Specialty(
    @Column(nullable = false, length = 100)
    val name: String,
    @Column(nullable = false, length = 255)
    val description: String,
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
)

interface SpecialtyRepository : JpaRepository<Specialty, Long> {
    fun findAllByOrderByNameAscIdAsc(): List<Specialty>
}
