INSERT INTO procedure_types (name, description) VALUES
    ('Томография', 'Вид медпроцедуры из учебной модели'),
    ('Рентген', 'Вид медпроцедуры из учебной модели'),
    ('КТ', 'Вид медпроцедуры из учебной модели'),
    ('УЗИ', 'Вид медпроцедуры из учебной модели'),
    ('Осмотр', 'Вид медпроцедуры из учебной модели')
ON CONFLICT (name) DO NOTHING;

INSERT INTO medication_types (name, description)
VALUES ('Учебный препарат', 'Вымышленная позиция для проверки формы назначения.')
ON CONFLICT (name) DO NOTHING;

DO $$
DECLARE
    demo_patient bigint;
    demo_doctor bigint;
    first_visit bigint;
    medication_diagnosis bigint;
    procedure_diagnosis bigint;
    blood_test bigint;
    first_diagnosis bigint;
    second_diagnosis bigint;
    inhalation bigint;
BEGIN
    SELECT id INTO demo_doctor FROM doctors ORDER BY id LIMIT 1;
    SELECT id INTO blood_test FROM analysis_types WHERE name = 'Общий анализ крови';
    SELECT id INTO first_diagnosis FROM diagnoses WHERE name = 'ОРВИ';
    SELECT id INTO second_diagnosis FROM diagnoses WHERE name = 'Бронхит';
    SELECT id INTO inhalation FROM procedure_types WHERE name = 'Ингаляция';
    IF demo_doctor IS NULL OR blood_test IS NULL OR first_diagnosis IS NULL
       OR second_diagnosis IS NULL OR inhalation IS NULL THEN
        RETURN;
    END IF;

    INSERT INTO patients (last_name, first_name)
    VALUES ('Демонстрационный', 'Алексей') RETURNING id INTO demo_patient;

    INSERT INTO visits (patient_id, doctor_id, occurred_at, complaints)
    VALUES (demo_patient, demo_doctor, TIMESTAMP '2026-12-14 10:00', 'Учебный пример первого обращения.')
    RETURNING id INTO first_visit;

    INSERT INTO visit_diagnoses (visit_id, diagnosis_id)
    VALUES (first_visit, first_diagnosis)
    RETURNING id INTO medication_diagnosis;

    INSERT INTO visit_diagnoses (visit_id, diagnosis_id)
    VALUES (first_visit, second_diagnosis)
    RETURNING id INTO procedure_diagnosis;

    INSERT INTO medication_orders (visit_diagnosis_id, medication_type_id, prescribed_on, instructions)
    VALUES (medication_diagnosis, (SELECT id FROM medication_types WHERE name = 'Учебный препарат'),
            DATE '2026-12-14', 'Учебный пример заполнения назначения.');

    INSERT INTO procedure_orders (visit_diagnosis_id, procedure_type_id, prescribed_on, performed_on)
    VALUES (procedure_diagnosis, inhalation,
            DATE '2026-12-14', DATE '2026-12-16');

    INSERT INTO analysis_orders (visit_id, analysis_type_id, ordered_on, instructions)
    VALUES (first_visit, blood_test, DATE '2026-12-14', 'Учебное направление.');

    INSERT INTO performed_analyses (patient_id, analysis_type_id, performed_on, result)
    VALUES (demo_patient, blood_test, DATE '2026-12-15', 'Учебный результат для демонстрации формы.');

    INSERT INTO visits (patient_id, doctor_id, occurred_at, complaints)
    VALUES (demo_patient, demo_doctor, TIMESTAMP '2026-12-17 10:00', 'Учебный пример повторного приёма.');
END $$;
