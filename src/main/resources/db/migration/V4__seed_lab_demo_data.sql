WITH demo_departments AS (
    INSERT INTO departments (name, floor)
    VALUES
        ('Терапевтическое отделение', 1),
        ('Хирургическое отделение', 2),
        ('Педиатрическое отделение', 1),
        ('Кардиологическое отделение', 3),
        ('Неврологическое отделение', 2)
    RETURNING id, name
), demo_rooms AS (
    INSERT INTO rooms (room_number, department_id)
    SELECT room.room_number, department.id
    FROM (VALUES
        ('101', 'Терапевтическое отделение'),
        ('102', 'Терапевтическое отделение'),
        ('201', 'Хирургическое отделение'),
        ('103', 'Педиатрическое отделение'),
        ('301', 'Кардиологическое отделение'),
        ('202', 'Неврологическое отделение')
    ) AS room(room_number, department_name)
    JOIN demo_departments AS department ON department.name = room.department_name
    RETURNING id, room_number
), lab_specialties (name, description) AS (VALUES
    ('Терапевт', 'Первичный приём взрослых пациентов'),
    ('Хирург', 'Консультации по хирургическим заболеваниям'),
    ('Педиатр', 'Приём детей и подростков'),
    ('Кардиолог', 'Приём по заболеваниям сердца и сосудов'),
    ('Невролог', 'Приём по заболеваниям нервной системы'),
    ('Отоларинголог', 'Приём по заболеваниям уха, горла и носа')
), existing_specialties AS (
    SELECT DISTINCT ON (specialty.name) specialty.id, specialty.name
    FROM specialties AS specialty
    JOIN lab_specialties USING (name)
    ORDER BY specialty.name, specialty.id
), added_specialties AS (
    INSERT INTO specialties (name, description)
    SELECT lab.name, lab.description
    FROM lab_specialties AS lab
    WHERE NOT EXISTS (SELECT 1 FROM existing_specialties AS existing WHERE existing.name = lab.name)
    RETURNING id, name
), demo_specialties AS (
    SELECT id, name FROM existing_specialties
    UNION ALL
    SELECT id, name FROM added_specialties
), lab_doctors (lab_id, last_name, first_name, patronymic, room_number, specialty_name) AS (VALUES
    (1, 'Ларионова', 'Светлана', 'Михайловна', '101', 'Терапевт'),
    (2, 'Ершов', 'Константин', 'Викторович', '102', 'Терапевт'),
    (3, 'Зорин', 'Артём', 'Павлович', '201', 'Хирург'),
    (4, 'Мельникова', 'Дарья', 'Алексеевна', '103', 'Педиатр'),
    (5, 'Савельев', 'Роман', 'Николаевич', '301', 'Кардиолог'),
    (6, 'Рябова', 'Ольга', 'Петровна', '202', 'Невролог')
), demo_doctors AS (
    INSERT INTO doctors (last_name, first_name, patronymic, room_id, specialty_id)
    SELECT lab.last_name, lab.first_name, lab.patronymic, room.id, specialty.id
    FROM lab_doctors AS lab
    JOIN demo_rooms AS room USING (room_number)
    JOIN demo_specialties AS specialty ON specialty.name = lab.specialty_name
    RETURNING id, last_name, first_name, patronymic
), lab_patients (lab_id, last_name, first_name, patronymic, birth_date, phone, address, policy_number) AS (VALUES
    (1, 'Климова', 'Марина', 'Олеговна', DATE '1987-04-16', '+7 000 000-10-01', 'Учебный квартал, д. 12, кв. 4', '0000000000000101'),
    (2, 'Климов', 'Андрей', 'Ильич', DATE '1984-09-07', '+7 000 000-10-02', 'Учебный квартал, д. 12, кв. 4', '0000000000000102'),
    (3, 'Власова', 'Ирина', 'Сергеевна', DATE '1961-02-23', '+7 000 000-10-03', 'Демонстрационный проспект, д. 8, кв. 16', '0000000000000103'),
    (4, 'Серов', 'Павел', 'Андреевич', DATE '1974-06-28', '+7 000 000-10-04', 'Учебный квартал, д. 3, кв. 21', '0000000000000104'),
    (5, 'Фомина', 'Екатерина', 'Игоревна', DATE '1999-11-12', '+7 000 000-10-05', 'Демонстрационный проспект, д. 5, кв. 9', '0000000000000105'),
    (6, 'Руднева', 'Софья', 'Кирилловна', DATE '2016-08-04', NULL, 'Учебный квартал, д. 9, кв. 11', '0000000000000106'),
    (7, 'Громов', 'Максим', 'Денисович', DATE '1993-03-21', '+7 000 000-10-07', 'Демонстрационный проспект, д. 15, кв. 6', '0000000000000107'),
    (8, 'Назарова', 'Алёна', 'Дмитриевна', DATE '2002-12-02', NULL, NULL, '0000000000000108')
), demo_patients AS (
    INSERT INTO patients (last_name, first_name, patronymic, birth_date, phone, address, policy_number)
    SELECT last_name, first_name, patronymic, birth_date, phone, address, policy_number
    FROM lab_patients
    RETURNING id, last_name, first_name, patronymic
), lab_visits (patient_lab_id, doctor_lab_id, occurred_at, complaints) AS (VALUES
    (1, 1, TIMESTAMP '2026-11-02 09:15', 'Боль в горле и слабость'),
    (2, 2, TIMESTAMP '2026-11-03 10:40', 'Кашель после простуды'),
    (3, 5, TIMESTAMP '2026-11-04 11:20', 'Периодическое учащённое сердцебиение'),
    (4, 6, TIMESTAMP '2026-11-05 14:10', 'Головная боль после рабочего дня'),
    (5, 3, TIMESTAMP '2026-11-09 12:30', 'Боль в запястье после падения'),
    (6, 4, TIMESTAMP '2026-11-10 09:45', 'Насморк и повышенная температура'),
    (7, 1, TIMESTAMP '2026-11-12 13:30', 'Утомляемость в течение недели'),
    (8, 2, TIMESTAMP '2026-11-13 15:00', NULL)
)
INSERT INTO visits (patient_id, doctor_id, occurred_at, complaints)
SELECT patient.id, doctor.id, visit.occurred_at, visit.complaints
FROM lab_visits AS visit
JOIN lab_patients AS lab_patient ON lab_patient.lab_id = visit.patient_lab_id
JOIN demo_patients AS patient USING (last_name, first_name, patronymic)
JOIN lab_doctors AS lab_doctor ON lab_doctor.lab_id = visit.doctor_lab_id
JOIN demo_doctors AS doctor
    ON doctor.last_name = lab_doctor.last_name
    AND doctor.first_name = lab_doctor.first_name
    AND doctor.patronymic = lab_doctor.patronymic;
