CREATE TABLE departments (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name varchar(100) NOT NULL,
    floor integer NOT NULL
);

CREATE TABLE rooms (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    room_number varchar(20) NOT NULL,
    department_id bigint NOT NULL REFERENCES departments (id)
);

CREATE TABLE specialties (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name varchar(100) NOT NULL,
    description varchar(255) NOT NULL
);

CREATE TABLE doctors (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    last_name varchar(50) NOT NULL CHECK (last_name ~ '[^[:space:]]'),
    first_name varchar(50) NOT NULL CHECK (first_name ~ '[^[:space:]]'),
    patronymic varchar(50),
    phone varchar(20),
    specialty_id bigint NOT NULL REFERENCES specialties (id),
    room_id bigint NOT NULL REFERENCES rooms (id)
);

CREATE TABLE visits (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    patient_id bigint NOT NULL REFERENCES patients (id),
    doctor_id bigint NOT NULL REFERENCES doctors (id),
    occurred_at timestamp(0) without time zone NOT NULL,
    complaints varchar(255)
);

CREATE INDEX visits_patient_history_idx ON visits (patient_id, occurred_at DESC, id DESC);
CREATE INDEX visits_doctor_idx ON visits (doctor_id);
