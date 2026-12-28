CREATE TABLE teacher (
    id        SERIAL PRIMARY KEY,
    name      VARCHAR(100) NOT NULL,
    specialty VARCHAR(30)  NOT NULL CHECK (specialty IN ('ACOUSTIC', 'ELECTRIC', 'CLASSICAL'))
);

CREATE TABLE student (
    id       SERIAL PRIMARY KEY,
    name     VARCHAR(100) NOT NULL,
    email    VARCHAR(150) NOT NULL UNIQUE,
    level    VARCHAR(30)  NOT NULL CHECK (level IN ('BEGINNER', 'INTERMEDIATE', 'ADVANCED')),
    is_pupil BOOLEAN      NOT NULL DEFAULT FALSE
);

CREATE TABLE time_slot (
    id               SERIAL PRIMARY KEY,
    teacher_id       INTEGER     NOT NULL REFERENCES teacher (id) ON DELETE CASCADE,
    lesson_type      VARCHAR(30) NOT NULL CHECK (lesson_type IN ('ACOUSTIC', 'ELECTRIC', 'CLASSICAL')),
    start_time       TIMESTAMP   NOT NULL,
    duration_minutes INTEGER     NOT NULL CHECK (duration_minutes > 0)
);

CREATE TABLE booking (
    id         SERIAL PRIMARY KEY,
    student_id INTEGER        NOT NULL REFERENCES student (id) ON DELETE RESTRICT,
    slot_id    INTEGER        NOT NULL REFERENCES time_slot (id) ON DELETE RESTRICT,
    status     VARCHAR(20)    NOT NULL DEFAULT 'CONFIRMED' CHECK (status IN ('CONFIRMED', 'CANCELLED')),
    price      NUMERIC(10, 2) NOT NULL CHECK (price >= 0),
    created_at TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Един час има най-много едно активно записване; отказаните остават като история.
CREATE UNIQUE INDEX uq_booking_active_slot ON booking (slot_id) WHERE status = 'CONFIRMED';

CREATE TABLE waiting_list (
    id         SERIAL PRIMARY KEY,
    slot_id    INTEGER   NOT NULL REFERENCES time_slot (id) ON DELETE CASCADE,
    student_id INTEGER   NOT NULL REFERENCES student (id) ON DELETE CASCADE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (slot_id, student_id)
);

-- Начални данни: приложението няма use case за добавяне на преподаватели и ученици.
INSERT INTO teacher (name, specialty) VALUES
    ('Иван Петров', 'ACOUSTIC'),
    ('Мария Георгиева', 'ELECTRIC'),
    ('Николай Димитров', 'CLASSICAL');

INSERT INTO student (name, email, level, is_pupil) VALUES
    ('Алекс Стоянов', 'alex@example.com', 'BEGINNER', TRUE),
    ('Елена Тодорова', 'elena@example.com', 'INTERMEDIATE', FALSE);

-- Примерни свободни часове спрямо деня, в който се създава базата.
INSERT INTO time_slot (teacher_id, lesson_type, start_time, duration_minutes)
SELECT id, specialty, CURRENT_DATE + INTERVAL '2 days 10 hours', 60 FROM teacher ORDER BY id;

INSERT INTO time_slot (teacher_id, lesson_type, start_time, duration_minutes)
SELECT id, specialty, CURRENT_DATE + INTERVAL '3 days 16 hours', 60 FROM teacher ORDER BY id;
