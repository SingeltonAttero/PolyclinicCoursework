ALTER TABLE analysis_types RENAME TO service_types;
ALTER TABLE service_types RENAME CONSTRAINT analysis_types_name_key TO service_types_name_key;
ALTER TABLE service_types RENAME CONSTRAINT analysis_types_pkey TO service_types_pkey;
ALTER TABLE service_types
    ADD COLUMN category varchar(20) NOT NULL DEFAULT 'ANALYSIS',
    ADD CONSTRAINT service_types_category_check CHECK (category IN ('ANALYSIS', 'PROCEDURE')),
    ADD CONSTRAINT service_types_id_category_key UNIQUE (id, category);
ALTER TABLE service_types ALTER COLUMN category DROP DEFAULT;

ALTER TABLE visit_diagnoses ADD CONSTRAINT visit_diagnoses_visit_id_id_key UNIQUE (visit_id, id);

ALTER TABLE prescriptions RENAME COLUMN analysis_type_id TO service_type_id;
ALTER INDEX prescriptions_analysis_type_idx RENAME TO prescriptions_service_type_idx;
ALTER TABLE prescriptions
    DROP CONSTRAINT prescriptions_analysis_type_id_fkey,
    ALTER COLUMN instructions DROP NOT NULL,
    ADD COLUMN visit_diagnosis_id bigint,
    ADD COLUMN prescribed_on date,
    ADD COLUMN performed_on date,
    ADD COLUMN service_category varchar(20) GENERATED ALWAYS AS (
        CASE WHEN visit_diagnosis_id IS NULL THEN 'ANALYSIS' ELSE 'PROCEDURE' END
    ) STORED,
    ADD CONSTRAINT prescriptions_service_type_fkey
        FOREIGN KEY (service_type_id, service_category) REFERENCES service_types (id, category),
    ADD CONSTRAINT prescriptions_visit_diagnosis_fkey
        FOREIGN KEY (visit_id, visit_diagnosis_id) REFERENCES visit_diagnoses (visit_id, id),
    ADD CONSTRAINT prescriptions_fields_check CHECK (
        (visit_diagnosis_id IS NULL AND instructions IS NOT NULL AND prescribed_on IS NULL AND performed_on IS NULL)
        OR
        (visit_diagnosis_id IS NOT NULL AND service_type_id IS NOT NULL AND prescribed_on IS NOT NULL
            AND starts_on IS NULL AND ends_on IS NULL AND (performed_on IS NULL OR performed_on >= prescribed_on))
    );

CREATE INDEX prescriptions_visit_diagnosis_idx ON prescriptions (visit_id, visit_diagnosis_id)
    WHERE visit_diagnosis_id IS NOT NULL;

INSERT INTO service_types (name, description, category)
VALUES ('Ингаляция', 'Учебный пример медицинской процедуры', 'PROCEDURE'),
       ('Перевязка', 'Учебный пример медицинской процедуры', 'PROCEDURE')
ON CONFLICT (name) DO NOTHING;
