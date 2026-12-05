-- =====================================================================
--  КР №3. Схема серверной базы «Запись пациента на стоматологический приём».
--  Основана на базе из КР №1 (patients/dentists/appointments), но с UUID,
--  безопасностью, архивом, тегами, заметками и журналом аудита.
-- =====================================================================

-- ---------- Пользователи и роли ----------
CREATE TABLE roles (
    code  VARCHAR(30)  PRIMARY KEY,
    title VARCHAR(100) NOT NULL
);

INSERT INTO roles (code, title) VALUES
    ('ASSISTANT', 'Ассистент (просмотр)'),
    ('REGISTRAR', 'Регистратор (редактирование)'),
    ('ADMIN',     'Администратор');

CREATE TABLE users (
    id                   UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    email                VARCHAR(255) NOT NULL,
    full_name            VARCHAR(120) NOT NULL,
    password_hash        VARCHAR(100) NOT NULL,
    active               BOOLEAN      NOT NULL DEFAULT TRUE,
    must_change_password BOOLEAN      NOT NULL DEFAULT TRUE,
    failed_attempts      INTEGER      NOT NULL DEFAULT 0,
    locked_until         TIMESTAMPTZ,
    last_login_at        TIMESTAMPTZ,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version              BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT chk_users_email_lower CHECK (email = lower(email)),
    CONSTRAINT chk_users_failed_attempts CHECK (failed_attempts >= 0)
);

CREATE TABLE user_roles (
    user_id   UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role_code VARCHAR(30) NOT NULL REFERENCES roles (code),
    PRIMARY KEY (user_id, role_code)
);

CREATE TABLE refresh_sessions (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash  VARCHAR(64)  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    expires_at  TIMESTAMPTZ  NOT NULL,
    revoked_at  TIMESTAMPTZ,
    user_agent  VARCHAR(255),
    ip_address  VARCHAR(64),
    CONSTRAINT uq_refresh_sessions_hash UNIQUE (token_hash)
);
CREATE INDEX idx_refresh_sessions_user ON refresh_sessions (user_id);
CREATE INDEX idx_refresh_sessions_expires ON refresh_sessions (expires_at);

-- ---------- Справочник: врачи ----------
CREATE TABLE dentists (
    id             UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    code           VARCHAR(20)  NOT NULL,
    full_name      VARCHAR(120) NOT NULL,
    phone          VARCHAR(20)  NOT NULL,
    specialization VARCHAR(30)  NOT NULL,
    cabinet        INTEGER      NOT NULL,
    branch         VARCHAR(120) NOT NULL,
    active         BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version        BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uq_dentists_code UNIQUE (code),
    CONSTRAINT uq_dentists_phone UNIQUE (phone),
    CONSTRAINT chk_dentists_name CHECK (char_length(trim(full_name)) >= 3),
    CONSTRAINT chk_dentists_cabinet CHECK (cabinet BETWEEN 1 AND 500),
    CONSTRAINT chk_dentists_specialization CHECK (specialization IN
        ('THERAPIST', 'SURGEON', 'ORTHODONTIST', 'ORTHOPEDIST', 'IMPLANTOLOGIST',
         'PERIODONTIST', 'PEDIATRIC', 'HYGIENIST', 'GENERAL'))
);
CREATE INDEX idx_dentists_name_lower ON dentists (lower(full_name));
CREATE INDEX idx_dentists_active ON dentists (active);

-- ---------- Основная сущность: запись на приём ----------
CREATE TABLE appointments (
    id                UUID           PRIMARY KEY DEFAULT gen_random_uuid(),
    code              VARCHAR(32)    NOT NULL,
    patient_full_name VARCHAR(120)   NOT NULL,
    patient_phone     VARCHAR(20)    NOT NULL,
    patient_email     VARCHAR(120),
    dentist_id        UUID           NOT NULL REFERENCES dentists (id) ON DELETE RESTRICT,
    appointment_time  TIMESTAMP      NOT NULL,
    procedure_type    VARCHAR(30)    NOT NULL,
    status            VARCHAR(20)    NOT NULL DEFAULT 'CREATED',
    price             NUMERIC(10, 2) NOT NULL,
    pain_level        INTEGER        NOT NULL DEFAULT 0,
    first_visit       BOOLEAN        NOT NULL DEFAULT FALSE,
    urgency_level     VARCHAR(20)    NOT NULL DEFAULT 'LOW',
    urgency_score     INTEGER        NOT NULL DEFAULT 0,
    complaint         VARCHAR(500),
    archived          BOOLEAN        NOT NULL DEFAULT FALSE,
    archived_at       TIMESTAMPTZ,
    created_at        TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ    NOT NULL DEFAULT now(),
    version           BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT uq_appointments_code UNIQUE (code),
    CONSTRAINT chk_appointments_name CHECK (char_length(trim(patient_full_name)) >= 3),
    CONSTRAINT chk_appointments_status CHECK (status IN
        ('CREATED', 'CONFIRMED', 'COMPLETED', 'CANCELLED', 'NO_SHOW')),
    CONSTRAINT chk_appointments_procedure CHECK (procedure_type IN
        ('CONSULTATION', 'HYGIENE', 'CARIES_TREATMENT', 'ROOT_CANAL',
         'EXTRACTION', 'IMPLANTATION', 'BRACES')),
    CONSTRAINT chk_appointments_urgency CHECK (urgency_level IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    CONSTRAINT chk_appointments_price CHECK (price >= 0 AND price <= 500000),
    CONSTRAINT chk_appointments_pain CHECK (pain_level BETWEEN 0 AND 10)
);

-- Врач не может быть занят двумя активными приёмами с одинаковым началом.
CREATE UNIQUE INDEX uq_appointments_dentist_slot
    ON appointments (dentist_id, appointment_time)
    WHERE archived = FALSE AND status IN ('CREATED', 'CONFIRMED');

CREATE INDEX idx_appointments_dentist ON appointments (dentist_id);
CREATE INDEX idx_appointments_time ON appointments (appointment_time);
CREATE INDEX idx_appointments_status ON appointments (status);
CREATE INDEX idx_appointments_archived ON appointments (archived);
CREATE INDEX idx_appointments_urgency ON appointments (urgency_score);
CREATE INDEX idx_appointments_patient_name_lower ON appointments (lower(patient_full_name));
CREATE INDEX idx_appointments_patient_phone ON appointments (patient_phone);
CREATE INDEX idx_appointments_complaint_lower ON appointments (lower(complaint));

-- ---------- Теги ----------
CREATE TABLE appointment_tag (
    appointment_id UUID        NOT NULL REFERENCES appointments (id) ON DELETE CASCADE,
    tag            VARCHAR(40) NOT NULL,
    PRIMARY KEY (appointment_id, tag),
    CONSTRAINT chk_appointment_tag_lower CHECK (tag = lower(tag))
);
CREATE INDEX idx_appointment_tag_tag ON appointment_tag (tag);

-- ---------- Заметки ----------
CREATE TABLE appointment_notes (
    id             UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    appointment_id UUID          NOT NULL REFERENCES appointments (id) ON DELETE CASCADE,
    author_id      UUID          REFERENCES users (id) ON DELETE SET NULL,
    author_name    VARCHAR(120)  NOT NULL,
    text           VARCHAR(2000) NOT NULL,
    pinned         BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX idx_notes_appointment ON appointment_notes (appointment_id);

-- ---------- Журнал аудита ----------
-- Без внешних ключей: записи аудита должны переживать удаление объектов.
CREATE TABLE audit_events (
    id             UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id        UUID,
    username       VARCHAR(255) NOT NULL,
    event_type     VARCHAR(40)  NOT NULL,
    entity_type    VARCHAR(40),
    entity_id      UUID,
    description    VARCHAR(500) NOT NULL,
    correlation_id VARCHAR(64),
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_audit_created ON audit_events (created_at DESC);
CREATE INDEX idx_audit_event_type ON audit_events (event_type);
CREATE INDEX idx_audit_entity_type ON audit_events (entity_type);
CREATE INDEX idx_audit_username_lower ON audit_events (lower(username));
