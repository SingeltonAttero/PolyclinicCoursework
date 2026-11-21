CREATE TABLE diagnoses (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name varchar(255) NOT NULL UNIQUE,
    comment varchar(255)
);

CREATE TABLE visit_diagnoses (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    visit_id bigint NOT NULL REFERENCES visits (id),
    diagnosis_id bigint NOT NULL REFERENCES diagnoses (id),
    UNIQUE (visit_id, diagnosis_id)
);

CREATE TABLE analysis_types (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name varchar(255) NOT NULL UNIQUE,
    description varchar(255) NOT NULL
);

CREATE TABLE prescriptions (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    visit_id bigint NOT NULL REFERENCES visits (id),
    instructions varchar(255) NOT NULL CHECK (instructions ~ '[^[:space:]]'),
    starts_on date,
    ends_on date,
    analysis_type_id bigint REFERENCES analysis_types (id),
    CHECK (ends_on >= starts_on)
);

CREATE INDEX visit_diagnoses_diagnosis_idx ON visit_diagnoses (diagnosis_id);
CREATE INDEX prescriptions_visit_idx ON prescriptions (visit_id, id);
CREATE INDEX prescriptions_analysis_type_idx ON prescriptions (analysis_type_id);
