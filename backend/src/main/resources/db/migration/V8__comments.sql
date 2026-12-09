-- V8__comments.sql
-- Σχόλιο σε κάθε πίνακα και κάθε στήλη, με τους κανόνες του Captain (sql/31_tds_column_comments.sql):
--   PK            'Primary key'
--   FK            'FK -> <ΠΙΝΑΚΑΣ>. <τι σημαίνει>'
--   πεδίο λίστας  'FK -> CODE_LIST_VALUES. List: <CODE> (<περιγραφή>). Values: <UCODE>, ...'
--   σημαία        '... (1: YES, 0: NO)'
--   οι υπόλοιπες  τι κάνει η στήλη στην πράξη
-- Οι νέοι πίνακες (V3, V4) και τα audit πεδία (V4, V6) πήραν το σχόλιό τους όταν φτιάχτηκαν·
-- εδώ μένουν οι στήλες του V1.
--
-- Η MySQL δεν έχει «COMMENT ON COLUMN»: το σχόλιο μπαίνει με MODIFY, που ξαναγράφει ΟΛΟ τον
-- ορισμό της στήλης. Οι ορισμοί είναι αντιγραμμένοι από το V1 / V5 / V6 χωρίς καμία αλλαγή·
-- το MigrationTest ελέγχει ότι τύποι, NULL και defaults έμειναν ίδιοι.

ALTER TABLE users
    COMMENT = 'Identity of every person who uses GalAxis, and the system user (id 0); login data lives in USER_CREDENTIALS, contact data in USER_DETAILS',
    MODIFY COLUMN id        BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Primary key; internal, never shown outside the server',
    MODIFY COLUMN uuid      BINARY(16)   NOT NULL COMMENT 'Public identifier used in the API, URLs and the JWT subject; read it with BIN_TO_UUID(uuid)',
    MODIFY COLUMN firstname VARCHAR(100) NOT NULL COMMENT 'First name as the user typed it',
    MODIFY COLUMN lastname  VARCHAR(100) NOT NULL COMMENT 'Last name as the user typed it';

ALTER TABLE companies
    COMMENT = 'Hiring companies; job postings and recruiters belong to a company, not to a person',
    MODIFY COLUMN id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    MODIFY COLUMN name        VARCHAR(150) NOT NULL COMMENT 'Company name, unique; shown on postings and on the home page planets',
    MODIFY COLUMN description TEXT         NULL COMMENT 'What the company does, shown at the centre of the companies orbit',
    MODIFY COLUMN website     VARCHAR(255) NULL COMMENT 'Company website; its domain also gives the logo on the home page';

ALTER TABLE recruiter_profiles
    COMMENT = 'Links a recruiter to the one company they hire for',
    MODIFY COLUMN id         BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    MODIFY COLUMN user_id    BIGINT NOT NULL COMMENT 'FK -> USERS. The recruiter (one profile per user)',
    MODIFY COLUMN company_id BIGINT NOT NULL COMMENT 'FK -> COMPANIES. The company the recruiter hires for';

ALTER TABLE job_postings
    COMMENT = 'Job postings of the companies: the catalogue candidates search and apply to',
    MODIFY COLUMN id                   BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    MODIFY COLUMN uuid                 BINARY(16)   NOT NULL COMMENT 'Public identifier used in the API and URLs',
    MODIFY COLUMN version              BIGINT       NOT NULL DEFAULT 0 COMMENT 'Optimistic lock counter: when two recruiters offer the last opening at once, the second gets HTTP 409',
    MODIFY COLUMN title                VARCHAR(200) NOT NULL COMMENT 'Job title shown in the catalogue',
    MODIFY COLUMN description          TEXT         NOT NULL COMMENT 'Full description of the role',
    MODIFY COLUMN company_id           BIGINT       NOT NULL COMMENT 'FK -> COMPANIES. The company that hires; any of its recruiters manages the posting',
    MODIFY COLUMN category_id          BIGINT       NOT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: JOB_CATEGORY (Job categories: the developer specialisations). Values: CAT_BACKEND, CAT_FRONTEND, CAT_FULL_STACK, ... (the admin adds more)',
    MODIFY COLUMN author_id            BIGINT       NOT NULL COMMENT 'FK -> USERS. Recruiter who wrote the posting; information only, the posting belongs to the company',
    MODIFY COLUMN location             VARCHAR(100) NULL COMMENT 'City of the job; empty when the job is not tied to a place',
    MODIFY COLUMN work_mode_id         BIGINT       NOT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: WORK_MODE (Where the work of a job posting happens). Values: WM_ON_SITE, WM_HYBRID, WM_REMOTE',
    MODIFY COLUMN employment_type_id   BIGINT       NOT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: EMPLOYMENT_TYPE (Contract type of a job posting). Values: ET_FULL_TIME, ET_PART_TIME, ET_INTERNSHIP',
    MODIFY COLUMN salary_min           INT          NULL COMMENT 'Lowest gross yearly salary in euro; empty if not disclosed',
    MODIFY COLUMN salary_max           INT          NULL COMMENT 'Highest gross yearly salary in euro; empty if not disclosed',
    MODIFY COLUMN openings             INT          NOT NULL COMMENT 'How many people will be hired; the posting fills itself when hires reach this number',
    MODIFY COLUMN application_deadline DATE         NULL COMMENT 'Last day applications are accepted, inclusive, in Greek time; empty = no deadline',
    MODIFY COLUMN status_id            BIGINT       NOT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: JOB_STATUS (Lifecycle status of a job posting). Values: JOB_DRAFT, JOB_OPEN, JOB_FILLED, JOB_CLOSED';

ALTER TABLE applications
    COMMENT = 'Applications of candidates to job postings, one per candidate and posting, with the CV file',
    MODIFY COLUMN id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    MODIFY COLUMN uuid            BINARY(16)   NOT NULL COMMENT 'Public identifier used in the API and URLs',
    MODIFY COLUMN posting_id      BIGINT       NOT NULL COMMENT 'FK -> JOB_POSTINGS. The posting applied to',
    MODIFY COLUMN candidate_id    BIGINT       NOT NULL COMMENT 'FK -> USERS. The candidate who applied',
    MODIFY COLUMN company_id      BIGINT       NOT NULL COMMENT 'FK -> COMPANIES. Copy of the posting company, so «applications of my company» needs no join',
    MODIFY COLUMN status_id       BIGINT       NOT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: APPLICATION_STATUS (Hiring pipeline status of an application). Values: APPL_SUBMITTED, APPL_SCREENING, APPL_INTERVIEW, APPL_OFFERED, APPL_HIRED, APPL_DECLINED, APPL_REJECTED, APPL_WITHDRAWN',
    MODIFY COLUMN cover_letter    TEXT         NULL COMMENT 'Optional message of the candidate, up to 5000 characters',
    MODIFY COLUMN cv_file_name    VARCHAR(255) NOT NULL COMMENT 'Original file name of the CV, used when it is downloaded',
    MODIFY COLUMN cv_content_type VARCHAR(100) NULL COMMENT 'MIME type of the CV; always application/pdf',
    MODIFY COLUMN cv_size_bytes   BIGINT       NOT NULL COMMENT 'Size of the CV in bytes, at most 5 MB',
    MODIFY COLUMN cv_storage_path VARCHAR(500) NOT NULL COMMENT 'Where the CV file lives on disk, relative to the upload folder';

ALTER TABLE application_status_changes
    COMMENT = 'History of every application: one row per status change, never updated',
    MODIFY COLUMN id             BIGINT        NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    MODIFY COLUMN application_id BIGINT        NOT NULL COMMENT 'FK -> APPLICATIONS. The application that changed',
    MODIFY COLUMN from_status_id BIGINT        NULL COMMENT 'FK -> CODE_LIST_VALUES. List: APPLICATION_STATUS (Hiring pipeline status of an application). Values: APPL_SUBMITTED, APPL_SCREENING, APPL_INTERVIEW, APPL_OFFERED, APPL_HIRED, APPL_DECLINED, APPL_REJECTED, APPL_WITHDRAWN. Empty on the first row (the submission)',
    MODIFY COLUMN to_status_id   BIGINT        NOT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: APPLICATION_STATUS (Hiring pipeline status of an application). Values: APPL_SUBMITTED, APPL_SCREENING, APPL_INTERVIEW, APPL_OFFERED, APPL_HIRED, APPL_DECLINED, APPL_REJECTED, APPL_WITHDRAWN',
    MODIFY COLUMN changed_by_id  BIGINT        NULL COMMENT 'FK -> USERS. Who made the change; empty when the system made it, e.g. rejection because the posting was filled',
    MODIFY COLUMN changed_at     DATETIME(6)   NOT NULL COMMENT 'When the change happened (UTC)',
    MODIFY COLUMN comment        VARCHAR(1000) NULL COMMENT 'Note for the candidate; required when the application is rejected';

ALTER TABLE interviews
    COMMENT = 'Interview rounds of an application, numbered from 1',
    MODIFY COLUMN id              BIGINT        NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    MODIFY COLUMN application_id  BIGINT        NOT NULL COMMENT 'FK -> APPLICATIONS. The application interviewed',
    MODIFY COLUMN round_number    INT           NOT NULL COMMENT 'Round of the interview: 1, 2, 3... in the order they were scheduled',
    MODIFY COLUMN scheduled_at    DATETIME(6)   NOT NULL COMMENT 'When the interview takes place (UTC)',
    MODIFY COLUMN location        VARCHAR(255)  NULL COMMENT 'Room, address or video call link',
    MODIFY COLUMN notes           VARCHAR(2000) NULL COMMENT 'Instructions for the candidate',
    MODIFY COLUMN scheduled_by_id BIGINT        NOT NULL COMMENT 'FK -> USERS. Recruiter who scheduled the round';
