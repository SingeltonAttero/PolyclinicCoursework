CREATE TABLE patients (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    last_name varchar(50) NOT NULL CHECK (last_name ~ '[^[:space:]]'),
    first_name varchar(50) NOT NULL CHECK (first_name ~ '[^[:space:]]'),
    patronymic varchar(50),
    birth_date date,
    phone varchar(20),
    address varchar(255),
    policy_number varchar(30)
);
