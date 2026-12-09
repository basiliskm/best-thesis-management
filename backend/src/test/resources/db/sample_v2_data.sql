INSERT INTO categories (name) VALUES ('Ανάπτυξη Παιχνιδιών'), ('Embedded');

INSERT INTO users (id, uuid, email, password, firstname, lastname, role, active, created_at, updated_at) VALUES
 (1, UUID_TO_BIN(UUID()), 'admin@galaxis.local', '$2a$10$abcdefghijklmnopqrstuuadminhash000000000000000000000', 'System', 'Administrator', 'ADMIN', TRUE, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),
 (2, UUID_TO_BIN(UUID()), 'maria@skroutz.gr', '$2a$10$hash2', 'Μαρία', 'Παπά', 'RECRUITER', TRUE, '2026-12-02 10:00:00', '2026-12-02 11:00:00'),
 (3, UUID_TO_BIN(UUID()), 'maria@example.com', '$2a$10$hash3', 'Maria', 'Dev', 'CANDIDATE', TRUE, '2026-12-03 10:00:00', '2026-12-03 10:00:00'),
 (4, UUID_TO_BIN(UUID()), 'jo@x.gr', '$2a$10$hash4', 'Jo', 'Short', 'CANDIDATE', FALSE, '2026-12-03 12:00:00', '2026-12-04 10:00:00'),
 (5, UUID_TO_BIN(UUID()), 'νίκος@example.gr', '$2a$10$hash5', 'Νίκος', 'Greek', 'CANDIDATE', TRUE, '2026-12-05 10:00:00', '2026-12-05 10:00:00');

INSERT INTO companies (id, name, description, website, created_at, updated_at) VALUES
 (1, 'Skroutz', 'E-commerce', 'https://www.skroutz.gr', '2026-12-02 09:00:00', '2026-12-02 09:00:00');
INSERT INTO recruiter_profiles (user_id, company_id, created_at, updated_at) VALUES (2, 1, '2026-12-02 10:00:00', '2026-12-02 10:00:00');

INSERT INTO job_postings (id, uuid, version, title, description, company_id, category_id, created_by_id, location, work_mode, employment_type, salary_min, salary_max, openings, application_deadline, status, created_at, updated_at) VALUES
 (1, UUID_TO_BIN(UUID()), 3, 'Backend Engineer', 'Java', 1, 1, 2, 'Athens', 'HYBRID', 'FULL_TIME', 30000, 45000, 1, NULL, 'OPEN', '2026-12-02 12:00:00', '2026-12-03 12:00:00'),
 (2, UUID_TO_BIN(UUID()), 0, 'Game Dev', 'Unity', 1, 12, 2, NULL, 'REMOTE', 'INTERNSHIP', NULL, NULL, 2, '2026-12-31', 'DRAFT', '2026-12-02 13:00:00', '2026-12-02 13:00:00'),
 (3, UUID_TO_BIN(UUID()), 1, 'Embedded', 'C', 1, 13, 2, 'Patras', 'ON_SITE', 'PART_TIME', 20000, NULL, 1, NULL, 'FILLED', '2026-12-02 14:00:00', '2026-12-06 14:00:00'),
 (4, UUID_TO_BIN(UUID()), 0, 'Old', 'x', 1, 6, 2, NULL, 'REMOTE', 'FULL_TIME', NULL, NULL, 1, NULL, 'CLOSED', '2026-12-02 15:00:00', '2026-12-02 15:00:00');

INSERT INTO applications (id, uuid, posting_id, candidate_id, company_id, status, cover_letter, cv_file_name, cv_content_type, cv_size_bytes, cv_storage_path, created_at, updated_at) VALUES
 (1, UUID_TO_BIN(UUID()), 1, 3, 1, 'INTERVIEW', 'Hi', 'cv.pdf', 'application/pdf', 1000, 'a/1.pdf', '2026-12-03 13:00:00', '2026-12-04 13:00:00'),
 (2, UUID_TO_BIN(UUID()), 3, 5, 1, 'HIRED', NULL, 'cv.pdf', 'application/pdf', 2000, 'a/2.pdf', '2026-12-05 13:00:00', '2026-12-06 13:00:00'),
 (3, UUID_TO_BIN(UUID()), 3, 3, 1, 'REJECTED', NULL, 'cv.pdf', 'application/pdf', 3000, 'a/3.pdf', '2026-12-05 14:00:00', '2026-12-06 13:00:00');

INSERT INTO application_status_changes (application_id, from_status, to_status, changed_by_id, changed_at, comment) VALUES
 (1, NULL, 'SUBMITTED', 3, '2026-12-03 13:00:00.123456', NULL),
 (1, 'SUBMITTED', 'SCREENING', 2, '2026-12-03 15:00:00', NULL),
 (1, 'SCREENING', 'INTERVIEW', 2, '2026-12-04 13:00:00', NULL),
 (2, NULL, 'SUBMITTED', 5, '2026-12-05 13:00:00', NULL),
 (2, 'SUBMITTED', 'OFFERED', 2, '2026-12-06 12:00:00', 'Welcome'),
 (2, 'OFFERED', 'HIRED', 5, '2026-12-06 13:00:00', NULL),
 (3, NULL, 'SUBMITTED', 3, '2026-12-05 14:00:00', NULL),
 (3, 'SUBMITTED', 'REJECTED', NULL, '2026-12-06 13:00:00', NULL);

INSERT INTO interviews (application_id, round_number, scheduled_at, location, notes, scheduled_by_id) VALUES
 (1, 1, '2026-12-10 10:00:00', 'Zoom', NULL, 2);
