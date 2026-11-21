WITH department AS (
    INSERT INTO departments (name, floor)
    VALUES ('Учебное отделение', 1)
    RETURNING id
), demo_rooms AS (
    INSERT INTO rooms (room_number, department_id)
    SELECT numbers.room_number, department.id
    FROM department CROSS JOIN (VALUES ('101'), ('102')) AS numbers(room_number)
    RETURNING id, room_number
), demo_specialties AS (
    INSERT INTO specialties (name, description)
    VALUES
        ('Терапевт', 'Первичный приём взрослых пациентов'),
        ('Невролог', 'Приём по заболеваниям нервной системы')
    RETURNING id, name
)
INSERT INTO doctors (last_name, first_name, patronymic, room_id, specialty_id)
SELECT demo.last_name, demo.first_name, demo.patronymic, room.id, specialty.id
FROM (VALUES
    ('Примеров', 'Алексей', 'Учебный', '101', 'Терапевт'),
    ('Демонстрационная', 'Анна', 'Учебная', '102', 'Невролог')
) AS demo(last_name, first_name, patronymic, room_number, specialty_name)
JOIN demo_rooms AS room USING (room_number)
JOIN demo_specialties AS specialty ON specialty.name = demo.specialty_name;
