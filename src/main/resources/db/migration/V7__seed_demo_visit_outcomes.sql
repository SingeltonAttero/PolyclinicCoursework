INSERT INTO diagnoses (name, comment) VALUES
    ('Головная боль', 'Жалоба, зафиксированная в учебном приёме'),
    ('Ушиб запястья', 'Травма запястья в учебном приёме'),
    ('Утомляемость', 'Жалоба, зафиксированная в учебном приёме'),
    ('Профилактический осмотр', 'Учебный приём без жалоб')
ON CONFLICT (name) DO NOTHING;

WITH demo_outcomes (
    occurred_at, doctor_last_name, diagnosis_name, instructions, analysis_name, duration_days
) AS (VALUES
    (TIMESTAMP '2026-11-02 09:15', 'Ларионова', 'ОРВИ',
        'Повторный приём для обсуждения динамики жалоб.', NULL, 5),
    (TIMESTAMP '2026-11-03 10:40', 'Ершов', 'Бронхит',
        'Подготовить результаты анализа к повторной консультации.', 'Общий анализ крови', 7),
    (TIMESTAMP '2026-11-04 11:20', 'Савельев', 'Тахикардия',
        'Записать время и длительность эпизодов сердцебиения для повторного приёма.', NULL, 7),
    (TIMESTAMP '2026-11-05 14:10', 'Рябова', 'Головная боль',
        'Записать частоту и длительность эпизодов головной боли для следующей консультации.', NULL, 7),
    (TIMESTAMP '2026-11-09 12:30', 'Зорин', 'Ушиб запястья',
        'Контрольный осмотр запястья.', NULL, 5),
    (TIMESTAMP '2026-11-10 09:45', 'Мельникова', 'ОРВИ',
        'Обсудить динамику жалоб на повторном приёме.', NULL, 5),
    (TIMESTAMP '2026-11-12 13:30', 'Ларионова', 'Утомляемость',
        'Подготовить результаты анализа к контрольной консультации.', 'Общий анализ крови', 7),
    (TIMESTAMP '2026-11-13 15:00', 'Ершов', 'Профилактический осмотр',
        'Внести итог планового осмотра в учебную карточку.', NULL, NULL)
), demo_visits AS (
    SELECT DISTINCT ON (outcome.occurred_at, outcome.doctor_last_name)
        visit.id, outcome.occurred_at::date AS starts_on, outcome.diagnosis_name,
        outcome.instructions, outcome.analysis_name, outcome.duration_days
    FROM demo_outcomes AS outcome
    JOIN visits AS visit ON visit.occurred_at = outcome.occurred_at
    JOIN doctors AS doctor ON doctor.id = visit.doctor_id AND doctor.last_name = outcome.doctor_last_name
    ORDER BY outcome.occurred_at, outcome.doctor_last_name, visit.id
), added_diagnoses AS (
    INSERT INTO visit_diagnoses (visit_id, diagnosis_id)
    SELECT visit.id, diagnosis.id
    FROM demo_visits AS visit
    JOIN diagnoses AS diagnosis ON diagnosis.name = visit.diagnosis_name
    WHERE NOT EXISTS (SELECT 1 FROM visit_diagnoses AS linked WHERE linked.visit_id = visit.id)
    ON CONFLICT (visit_id, diagnosis_id) DO NOTHING
)
INSERT INTO prescriptions (visit_id, instructions, starts_on, ends_on, analysis_type_id)
SELECT visit.id, visit.instructions, visit.starts_on, visit.starts_on + visit.duration_days, analysis.id
FROM demo_visits AS visit
LEFT JOIN analysis_types AS analysis ON analysis.name = visit.analysis_name
WHERE NOT EXISTS (SELECT 1 FROM prescriptions AS saved WHERE saved.visit_id = visit.id);
