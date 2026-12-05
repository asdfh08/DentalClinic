-- Демонстрационные данные из КР №1 (врачи и записи). Даты относительно момента миграции.
-- urgency_score/urgency_level рассчитаны по тем же правилам, что и UrgencyCalculator.

INSERT INTO dentists (code, full_name, phone, specialization, cabinet, branch) VALUES
    ('DOC-001', 'Морозов Пётр Андреевич',   '+79007654321', 'THERAPIST',      101, 'Центральный'),
    ('DOC-002', 'Волкова Елена Дмитриевна', '+79007654322', 'ORTHODONTIST',   102, 'Центральный'),
    ('DOC-003', 'Зайцев Никита Романович',  '+79007654323', 'SURGEON',        103, 'Северный'),
    ('DOC-004', 'Соколова Ирина Павловна',  '+79007654324', 'IMPLANTOLOGIST', 104, 'Северный');

INSERT INTO appointments
    (code, patient_full_name, patient_phone, patient_email, dentist_id, appointment_time,
     procedure_type, status, price, pain_level, first_visit, urgency_level, urgency_score, complaint)
SELECT v.code, v.patient, v.phone, v.email, d.id, (CURRENT_DATE + v.day_offset) + v.slot,
       v.proc, v.status, v.price, v.pain, v.first_visit, v.urg, v.score, v.complaint
FROM (VALUES
    ('APT-DEMO-001', 'Иванов Алексей Сергеевич',  '+79001234501', 'alexey.ivanov@mail.ru',     'DOC-001', -14, TIME '10:00', 'CARIES_TREATMENT', 'COMPLETED', 7500.00,  6, FALSE, 'MEDIUM',   2, 'Боль при накусывании на верхний левый зуб'),
    ('APT-DEMO-002', 'Петрова Мария Ивановна',    '+79001234502', 'maria.petrova@mail.ru',     'DOC-001', -12, TIME '11:30', 'HYGIENE',          'COMPLETED', 5000.00,  0, FALSE, 'LOW',      0, 'Плановая чистка, налёт и кровоточивость дёсен'),
    ('APT-DEMO-003', 'Сидоров Дмитрий Павлович',  '+79001234503', 'd.sidorov@yandex.ru',       'DOC-002', -10, TIME '09:30', 'ROOT_CANAL',       'COMPLETED', 14000.00, 9, TRUE,  'CRITICAL', 5, 'Острая пульсирующая боль, отёк'),
    ('APT-DEMO-004', 'Кузнецова Анна Викторовна', '+79001234504', 'anna.kuznetsova@gmail.com', 'DOC-003',  -8, TIME '15:00', 'EXTRACTION',      'COMPLETED', 6000.00,  5, FALSE, 'HIGH',     3, 'Разрушенный зуб мудрости'),
    ('APT-DEMO-005', 'Смирнов Игорь Олегович',    '+79001234505', NULL,                        'DOC-002',  -6, TIME '12:00', 'CONSULTATION',     'CANCELLED', 1500.00,  0, FALSE, 'LOW',      0, 'Пациент отменил визит'),
    ('APT-DEMO-006', 'Фёдорова Ольга Николаевна', '+79001234506', 'olga.fedorova@mail.ru',     'DOC-004',  -5, TIME '16:00', 'BRACES',           'NO_SHOW',   60000.00, 0, TRUE,  'LOW',      0, 'Консультация по установке брекет-системы'),
    ('APT-DEMO-007', 'Петрова Мария Ивановна',    '+79001234502', 'maria.petrova@mail.ru',     'DOC-002',   1, TIME '09:00', 'CONSULTATION',     'CONFIRMED', 1500.00,  0, FALSE, 'LOW',      0, 'Консультация по выравниванию зубов'),
    ('APT-DEMO-008', 'Сидоров Дмитрий Павлович',  '+79001234503', 'd.sidorov@yandex.ru',       'DOC-001',   1, TIME '10:30', 'CARIES_TREATMENT', 'CREATED',   7500.00,  2, FALSE, 'MEDIUM',   1, 'Тёмное пятно на переднем зубе'),
    ('APT-DEMO-009', 'Кузнецова Анна Викторовна', '+79001234504', 'anna.kuznetsova@gmail.com', 'DOC-004',   2, TIME '11:00', 'IMPLANTATION',     'CONFIRMED', 45000.00, 0, FALSE, 'MEDIUM',   1, 'Установка импланта вместо удалённого зуба'),
    ('APT-DEMO-010', 'Фёдорова Ольга Николаевна', '+79001234506', 'olga.fedorova@mail.ru',     'DOC-001',   3, TIME '09:30', 'ROOT_CANAL',       'CREATED',   14500.00, 7, FALSE, 'HIGH',     4, 'Ноющая боль в нижнем правом зубе')
) AS v(code, patient, phone, email, dcode, day_offset, slot, proc, status, price, pain, first_visit, urg, score, complaint)
JOIN dentists d ON d.code = v.dcode;

INSERT INTO appointment_tag (appointment_id, tag)
SELECT id, 'срочно' FROM appointments WHERE code IN ('APT-DEMO-003', 'APT-DEMO-010');
INSERT INTO appointment_tag (appointment_id, tag)
SELECT id, 'страховка' FROM appointments WHERE code IN ('APT-DEMO-001', 'APT-DEMO-009');
INSERT INTO appointment_tag (appointment_id, tag)
SELECT id, 'повторный' FROM appointments WHERE code = 'APT-DEMO-007';

INSERT INTO appointment_notes (appointment_id, author_name, text, pinned)
SELECT id, 'Система', 'Пациент просил позвонить за день до приёма.', TRUE
FROM appointments WHERE code = 'APT-DEMO-009';
