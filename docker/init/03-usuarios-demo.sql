-- =============================================================
-- USUARIOS DE DEMOSTRACIÓN — ms-clasificator (ADR-016)
-- Se ejecuta DESPUÉS de 01-schema.sql y 02-data.sql (orden alfabético en docker-entrypoint-initdb.d).
-- Local: mysql -u root -p --default-character-set=utf8mb4 db-clasificator < docker/init/03-usuarios-demo.sql
--
-- Crea los dos médicos y los dos pacientes fijos, con sus historias clínicas de ejemplo.
-- user_id es el _id de Mongo de los usuarios fijos de ms-security (docker/init/mongo-init.js,
-- ADR-026 de ms-security). Cambiar un _id exige cambiarlo en los dos scripts.
--   6b22fe2235a4f33640000003  médico    Felipe Buitrago Carmona
--   6b22fe2235a4f33640000004  médico    Jacobo Quintero Ramirez
--   6b22fe2235a4f33640000005  paciente  Felipe Buitrago Carmona (cuenta +paciente)
--   6b22fe2235a4f33640000006  paciente  Jacobo Quintero Ramirez (cuenta +paciente)
-- Los administradores (…0001 y …0002) no tienen fila en MySQL.
--
-- Datos clínicos ficticios. Sin imágenes médicas: necesitan archivos en MinIO y se suben desde el front.
-- Idempotente: INSERT IGNORE donde hay clave única y WHERE NOT EXISTS en historias, datos y diagnósticos.
-- Los ids de catálogo (áreas, datos primitivos, diagnósticos) se buscan por código o nombre.
-- =============================================================

SET NAMES utf8mb4;  -- bug #29: sin esto los nombres con tildes no coinciden con el catálogo

-- =============================================================
-- 1. MÉDICOS
-- =============================================================

INSERT IGNORE INTO doctor (code, user_id) VALUES
('MED-FBC-01', '6b22fe2235a4f33640000003'),  -- Felipe Buitrago Carmona
('MED-JQR-01', '6b22fe2235a4f33640000004');  -- Jacobo Quintero Ramirez

-- Áreas: Felipe en Neuroimagen y Neumología; Jacobo en Cardiología General y Oftalmología
INSERT IGNORE INTO doctor_area (doctor_id, evaluation_area_id)
SELECT d.id, a.id
FROM (
    SELECT '6b22fe2235a4f33640000003' AS user_id, 'NEURO'   AS code_area UNION ALL
    SELECT '6b22fe2235a4f33640000003',            'PULMON'               UNION ALL
    SELECT '6b22fe2235a4f33640000004',            'CARDIO'               UNION ALL
    SELECT '6b22fe2235a4f33640000004',            'OFTALMO'
) v
JOIN doctor d          ON d.user_id = v.user_id
JOIN evaluation_area a ON a.code_area = v.code_area;

-- doctors_count lo mantiene DoctorAreaService al asignar y quitar áreas; aquí se recalcula
-- desde doctor_area para que quede igual que si las asignaciones se hubieran hecho por la API.
UPDATE evaluation_area a
SET a.doctors_count = (SELECT COUNT(*) FROM doctor_area da WHERE da.evaluation_area_id = a.id);

-- =============================================================
-- 2. PACIENTES
-- Documento: TI|CC + 6 a 11 dígitos (PatientCreateDTO). Sexo: valor de PatientSex.
-- =============================================================

INSERT IGNORE INTO patient (document, dob, sex, user_id) VALUES
('CC9000000005', '2002-03-14 00:00:00', 'MALE', '6b22fe2235a4f33640000005'),  -- Felipe Buitrago Carmona
('CC9000000006', '2001-08-22 00:00:00', 'MALE', '6b22fe2235a4f33640000006');  -- Jacobo Quintero Ramirez

-- =============================================================
-- 3. HISTORIAS CLÍNICAS
-- Cada historia se identifica por paciente + fecha de visita.
-- =============================================================

CREATE TEMPORARY TABLE demo_historia (
    user_id         VARCHAR(255) NOT NULL,
    visit_date      DATETIME(6)  NOT NULL,
    chief_complaint VARCHAR(255) NOT NULL
);

INSERT INTO demo_historia (user_id, visit_date, chief_complaint) VALUES
-- Felipe (paciente)
('6b22fe2235a4f33640000005', '2026-03-10 09:30:00', 'Tos productiva y fiebre de tres días de evolución'),
('6b22fe2235a4f33640000005', '2026-06-18 10:00:00', 'Disnea y sibilancias nocturnas tras exposición a polvo'),
('6b22fe2235a4f33640000005', '2026-10-05 08:15:00', 'Dolor lumbar irradiado a la pierna izquierda'),
-- Jacobo (paciente)
('6b22fe2235a4f33640000006', '2026-02-20 07:45:00', 'Control por cifras de presión arterial elevadas'),
('6b22fe2235a4f33640000006', '2026-05-12 11:20:00', 'Palpitaciones y sensación de latido irregular'),
('6b22fe2235a4f33640000006', '2026-09-03 09:00:00', 'Fiebre, malestar general y congestión nasal');

INSERT INTO clinical_record (patient_id, visit_date, chief_complaint)
SELECT p.id, h.visit_date, h.chief_complaint
FROM demo_historia h
JOIN patient p ON p.user_id = h.user_id
WHERE NOT EXISTS (
    SELECT 1 FROM clinical_record cr
    WHERE cr.patient_id = p.id AND cr.visit_date = h.visit_date
);

-- ── Datos clínicos (patient_datum.description guarda el valor; tipo según primitive_datum) ──
CREATE TEMPORARY TABLE demo_dato (
    user_id    VARCHAR(255) NOT NULL,
    visit_date DATETIME(6)  NOT NULL,
    dato       VARCHAR(255) NOT NULL,
    valor      VARCHAR(255) NOT NULL
);

INSERT INTO demo_dato (user_id, visit_date, dato, valor) VALUES
-- Felipe · 2026-03-10 · cuadro respiratorio febril
('6b22fe2235a4f33640000005', '2026-03-10 09:30:00', 'Frecuencia Cardíaca',             '98'),
('6b22fe2235a4f33640000005', '2026-03-10 09:30:00', 'Presión Arterial Sistólica',      '118'),
('6b22fe2235a4f33640000005', '2026-03-10 09:30:00', 'Presión Arterial Diastólica',     '76'),
('6b22fe2235a4f33640000005', '2026-03-10 09:30:00', 'Temperatura Corporal',            '38.6'),
('6b22fe2235a4f33640000005', '2026-03-10 09:30:00', 'Saturación de Oxígeno (SpO2)',    '93'),
('6b22fe2235a4f33640000005', '2026-03-10 09:30:00', 'Frecuencia Respiratoria',         '22'),
('6b22fe2235a4f33640000005', '2026-03-10 09:30:00', 'Leucocitos (Glóbulos Blancos)',   '14500'),
('6b22fe2235a4f33640000005', '2026-03-10 09:30:00', 'Hemoglobina',                     '15.1'),
-- Felipe · 2026-06-18 · control de asma
('6b22fe2235a4f33640000005', '2026-06-18 10:00:00', 'Frecuencia Cardíaca',             '84'),
('6b22fe2235a4f33640000005', '2026-06-18 10:00:00', 'Presión Arterial Sistólica',      '120'),
('6b22fe2235a4f33640000005', '2026-06-18 10:00:00', 'Presión Arterial Diastólica',     '78'),
('6b22fe2235a4f33640000005', '2026-06-18 10:00:00', 'Saturación de Oxígeno (SpO2)',    '96'),
('6b22fe2235a4f33640000005', '2026-06-18 10:00:00', 'Frecuencia Respiratoria',         '18'),
('6b22fe2235a4f33640000005', '2026-06-18 10:00:00', 'Peso Corporal',                   '72.5'),
('6b22fe2235a4f33640000005', '2026-06-18 10:00:00', 'Talla',                           '1.76'),
('6b22fe2235a4f33640000005', '2026-06-18 10:00:00', 'Índice de Masa Corporal (IMC)',   '23.4'),
-- Felipe · 2026-10-05 · lumbalgia
('6b22fe2235a4f33640000005', '2026-10-05 08:15:00', 'Frecuencia Cardíaca',             '76'),
('6b22fe2235a4f33640000005', '2026-10-05 08:15:00', 'Presión Arterial Sistólica',      '122'),
('6b22fe2235a4f33640000005', '2026-10-05 08:15:00', 'Presión Arterial Diastólica',     '80'),
('6b22fe2235a4f33640000005', '2026-10-05 08:15:00', 'Temperatura Corporal',            '36.7'),
('6b22fe2235a4f33640000005', '2026-10-05 08:15:00', 'Creatinina Sérica',               '0.9'),
-- Jacobo · 2026-02-20 · control de hipertensión
('6b22fe2235a4f33640000006', '2026-02-20 07:45:00', 'Frecuencia Cardíaca',             '80'),
('6b22fe2235a4f33640000006', '2026-02-20 07:45:00', 'Presión Arterial Sistólica',      '148'),
('6b22fe2235a4f33640000006', '2026-02-20 07:45:00', 'Presión Arterial Diastólica',     '94'),
('6b22fe2235a4f33640000006', '2026-02-20 07:45:00', 'Peso Corporal',                   '84'),
('6b22fe2235a4f33640000006', '2026-02-20 07:45:00', 'Talla',                           '1.78'),
('6b22fe2235a4f33640000006', '2026-02-20 07:45:00', 'Índice de Masa Corporal (IMC)',   '26.5'),
('6b22fe2235a4f33640000006', '2026-02-20 07:45:00', 'Glucosa en Ayunas',               '98'),
('6b22fe2235a4f33640000006', '2026-02-20 07:45:00', 'Colesterol Total',                '232'),
('6b22fe2235a4f33640000006', '2026-02-20 07:45:00', 'Colesterol LDL',                  '152'),
('6b22fe2235a4f33640000006', '2026-02-20 07:45:00', 'Colesterol HDL',                  '41'),
('6b22fe2235a4f33640000006', '2026-02-20 07:45:00', 'Triglicéridos',                   '190'),
-- Jacobo · 2026-05-12 · palpitaciones
('6b22fe2235a4f33640000006', '2026-05-12 11:20:00', 'Frecuencia Cardíaca',             '118'),
('6b22fe2235a4f33640000006', '2026-05-12 11:20:00', 'Presión Arterial Sistólica',      '136'),
('6b22fe2235a4f33640000006', '2026-05-12 11:20:00', 'Presión Arterial Diastólica',     '86'),
('6b22fe2235a4f33640000006', '2026-05-12 11:20:00', 'Saturación de Oxígeno (SpO2)',    '97'),
('6b22fe2235a4f33640000006', '2026-05-12 11:20:00', 'Potasio Sérico',                  '4.1'),
('6b22fe2235a4f33640000006', '2026-05-12 11:20:00', 'TSH (Hormona Estimulante de Tiroides)', '2.3'),
('6b22fe2235a4f33640000006', '2026-05-12 11:20:00', 'Troponina I',                     '0.01'),
('6b22fe2235a4f33640000006', '2026-05-12 11:20:00', 'Fracción de Eyección (FE)',       '55'),
-- Jacobo · 2026-09-03 · síndrome gripal
('6b22fe2235a4f33640000006', '2026-09-03 09:00:00', 'Temperatura Corporal',            '38.9'),
('6b22fe2235a4f33640000006', '2026-09-03 09:00:00', 'Frecuencia Cardíaca',             '102'),
('6b22fe2235a4f33640000006', '2026-09-03 09:00:00', 'Saturación de Oxígeno (SpO2)',    '95'),
('6b22fe2235a4f33640000006', '2026-09-03 09:00:00', 'Frecuencia Respiratoria',         '20'),
('6b22fe2235a4f33640000006', '2026-09-03 09:00:00', 'Leucocitos (Glóbulos Blancos)',   '9800');

INSERT INTO patient_datum (clinical_record_id, primitive_datum_id, description)
SELECT cr.id, pd.id, v.valor
FROM demo_dato v
JOIN patient p          ON p.user_id = v.user_id
JOIN clinical_record cr ON cr.patient_id = p.id AND cr.visit_date = v.visit_date
JOIN primitive_datum pd ON pd.name = v.dato
WHERE NOT EXISTS (
    SELECT 1 FROM patient_datum x
    WHERE x.clinical_record_id = cr.id AND x.primitive_datum_id = pd.id
);

-- ── Diagnósticos (CIE-10 del catálogo medical_diagnostic, por código) ──
CREATE TEMPORARY TABLE demo_diagnostico (
    user_id    VARCHAR(255) NOT NULL,
    visit_date DATETIME(6)  NOT NULL,
    codigo     VARCHAR(255) NOT NULL
);

INSERT INTO demo_diagnostico (user_id, visit_date, codigo) VALUES
('6b22fe2235a4f33640000005', '2026-03-10 09:30:00', 'J18'),    -- Neumonía, no especificada
('6b22fe2235a4f33640000005', '2026-06-18 10:00:00', 'J45.0'),  -- Asma predominantemente alérgica
('6b22fe2235a4f33640000005', '2026-10-05 08:15:00', 'M54.4'),  -- Lumbago con ciática
('6b22fe2235a4f33640000006', '2026-02-20 07:45:00', 'I10'),    -- Hipertensión esencial (primaria)
('6b22fe2235a4f33640000006', '2026-05-12 11:20:00', 'I48'),    -- Fibrilación y aleteo auricular
('6b22fe2235a4f33640000006', '2026-05-12 11:20:00', 'I10'),
('6b22fe2235a4f33640000006', '2026-09-03 09:00:00', 'J11.1');  -- Influenza con otras manifestaciones respiratorias

INSERT INTO diagnosis (clinical_record_id, medical_diagnostic_id)
SELECT cr.id, md.id
FROM demo_diagnostico v
JOIN patient p             ON p.user_id = v.user_id
JOIN clinical_record cr    ON cr.patient_id = p.id AND cr.visit_date = v.visit_date
JOIN medical_diagnostic md ON md.diagnostic_code = v.codigo AND md.active = 1
WHERE NOT EXISTS (
    SELECT 1 FROM diagnosis x
    WHERE x.clinical_record_id = cr.id AND x.medical_diagnostic_id = md.id
);

DROP TEMPORARY TABLE demo_historia;
DROP TEMPORARY TABLE demo_dato;
DROP TEMPORARY TABLE demo_diagnostico;
