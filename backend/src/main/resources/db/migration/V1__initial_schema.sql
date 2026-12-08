-- V1__initial_schema.sql
-- MySQL 8 / InnoDB / utf8mb4_0900_ai_ci
-- Το σχήμα βγαίνει από το domain model (docs/01-domain-model.md §4).
-- Το Hibernate τρέχει με ddl-auto=validate: αν entity και πίνακας διαφωνούν, η εφαρμογή δεν ξεκινά.

-- =========================
-- Identity & Access
-- =========================
CREATE TABLE users (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    uuid       BINARY(16)   NOT NULL,
    email      VARCHAR(150) NOT NULL,
    password   VARCHAR(255) NOT NULL,
    firstname  VARCHAR(100) NOT NULL,
    lastname   VARCHAR(100) NOT NULL,
    role       VARCHAR(20)  NOT NULL,
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at DATETIME     NOT NULL,
    updated_at DATETIME     NOT NULL,
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uk_users_uuid UNIQUE (uuid),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT ck_users_role CHECK (role IN ('CANDIDATE', 'RECRUITER', 'ADMIN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- =========================
-- Catalogue: δεδομένα αναφοράς
-- =========================
CREATE TABLE companies (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(150) NOT NULL,
    description TEXT         NULL,
    website     VARCHAR(255) NULL,
    created_at  DATETIME     NOT NULL,
    updated_at  DATETIME     NOT NULL,
    CONSTRAINT pk_companies PRIMARY KEY (id),
    CONSTRAINT uk_companies_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE categories (
    id   BIGINT       NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    CONSTRAINT pk_categories PRIMARY KEY (id),
    CONSTRAINT uk_categories_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Ένας recruiter, μία εταιρεία (§3.1)
CREATE TABLE recruiter_profiles (
    id         BIGINT   NOT NULL AUTO_INCREMENT,
    user_id    BIGINT   NOT NULL,
    company_id BIGINT   NOT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT pk_recruiter_profiles PRIMARY KEY (id),
    CONSTRAINT uk_recruiter_profiles_user UNIQUE (user_id),
    CONSTRAINT fk_recruiter_profiles_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_recruiter_profiles_company FOREIGN KEY (company_id) REFERENCES companies (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- =========================
-- Catalogue: αγγελίες (το aggregate JobPosting)
-- =========================
CREATE TABLE job_postings (
    id                   BIGINT       NOT NULL AUTO_INCREMENT,
    uuid                 BINARY(16)   NOT NULL,
    -- optimistic locking: δύο ταυτόχρονες προτάσεις για την τελευταία θέση (§3.6)
    version              BIGINT       NOT NULL DEFAULT 0,
    title                VARCHAR(200) NOT NULL,
    description          TEXT         NOT NULL,
    company_id           BIGINT       NOT NULL,
    category_id          BIGINT       NOT NULL,
    created_by_id        BIGINT       NOT NULL,
    location             VARCHAR(100) NULL,
    work_mode            VARCHAR(20)  NOT NULL,
    employment_type      VARCHAR(20)  NOT NULL,
    salary_min           INT          NULL,
    salary_max           INT          NULL,
    openings             INT          NOT NULL,
    application_deadline DATE         NULL,
    status               VARCHAR(20)  NOT NULL,
    created_at           DATETIME     NOT NULL,
    updated_at           DATETIME     NOT NULL,
    CONSTRAINT pk_job_postings PRIMARY KEY (id),
    CONSTRAINT uk_job_postings_uuid UNIQUE (uuid),
    CONSTRAINT fk_job_postings_company FOREIGN KEY (company_id) REFERENCES companies (id),
    CONSTRAINT fk_job_postings_category FOREIGN KEY (category_id) REFERENCES categories (id),
    CONSTRAINT fk_job_postings_created_by FOREIGN KEY (created_by_id) REFERENCES users (id),
    CONSTRAINT ck_job_postings_openings CHECK (openings >= 1),
    CONSTRAINT ck_job_postings_salary CHECK (
        (salary_min IS NULL OR salary_min >= 0)
        AND (salary_max IS NULL OR salary_max >= 0)
        AND (salary_min IS NULL OR salary_max IS NULL OR salary_min <= salary_max)),
    CONSTRAINT ck_job_postings_work_mode CHECK (work_mode IN ('ON_SITE', 'HYBRID', 'REMOTE')),
    CONSTRAINT ck_job_postings_employment_type CHECK (employment_type IN ('FULL_TIME', 'PART_TIME', 'INTERNSHIP')),
    CONSTRAINT ck_job_postings_status CHECK (status IN ('DRAFT', 'OPEN', 'FILLED', 'CLOSED')),
    -- ο κατάλογος ψάχνεται πάντα ανά κατάσταση και κατηγορία· ο recruiter ανά εταιρεία
    INDEX idx_job_postings_status_category (status, category_id),
    INDEX idx_job_postings_company_status (company_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- =========================
-- Hiring (το aggregate Application)
-- =========================
CREATE TABLE applications (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    uuid            BINARY(16)   NOT NULL,
    posting_id      BIGINT       NOT NULL,
    candidate_id    BIGINT       NOT NULL,
    -- αντίγραφο της εταιρείας της αγγελίας: «οι αιτήσεις της εταιρείας μου» χωρίς join
    company_id      BIGINT       NOT NULL,
    status          VARCHAR(20)  NOT NULL,
    cover_letter    TEXT         NULL,
    -- το βιογραφικό (StoredFile): ένα ανά αίτηση, άρα στήλες και όχι πίνακας
    cv_file_name    VARCHAR(255) NOT NULL,
    cv_content_type VARCHAR(100) NULL,
    cv_size_bytes   BIGINT       NOT NULL,
    cv_storage_path VARCHAR(500) NOT NULL,
    created_at      DATETIME     NOT NULL,
    updated_at      DATETIME     NOT NULL,
    CONSTRAINT pk_applications PRIMARY KEY (id),
    CONSTRAINT uk_applications_uuid UNIQUE (uuid),
    -- μία αίτηση ανά αγγελία, για πάντα (§3.5)
    CONSTRAINT uk_applications_posting_candidate UNIQUE (posting_id, candidate_id),
    CONSTRAINT fk_applications_posting FOREIGN KEY (posting_id) REFERENCES job_postings (id),
    CONSTRAINT fk_applications_candidate FOREIGN KEY (candidate_id) REFERENCES users (id),
    CONSTRAINT fk_applications_company FOREIGN KEY (company_id) REFERENCES companies (id),
    CONSTRAINT ck_applications_status CHECK (status IN
        ('SUBMITTED', 'SCREENING', 'INTERVIEW', 'OFFERED', 'HIRED', 'DECLINED', 'REJECTED', 'WITHDRAWN')),
    -- προσλήψεις και ανοιχτές προτάσεις ανά αγγελία / pipeline / «οι αιτήσεις μου»
    INDEX idx_applications_posting_status (posting_id, status),
    INDEX idx_applications_candidate_status (candidate_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE application_status_changes (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    application_id BIGINT        NOT NULL,
    from_status    VARCHAR(20)   NULL,
    to_status      VARCHAR(20)   NOT NULL,
    -- κενό στις αυτόματες αλλαγές («από το σύστημα»)
    changed_by_id  BIGINT        NULL,
    changed_at     DATETIME(6)   NOT NULL,
    comment        VARCHAR(1000) NULL,
    CONSTRAINT pk_application_status_changes PRIMARY KEY (id),
    CONSTRAINT fk_application_status_changes_application
        FOREIGN KEY (application_id) REFERENCES applications (id) ON DELETE CASCADE,
    CONSTRAINT fk_application_status_changes_changed_by FOREIGN KEY (changed_by_id) REFERENCES users (id),
    INDEX idx_application_status_changes_application (application_id, changed_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE interviews (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    application_id  BIGINT        NOT NULL,
    round_number    INT           NOT NULL,
    scheduled_at    DATETIME(6)   NOT NULL,
    -- αίθουσα, διεύθυνση ή link βιντεοκλήσης
    location        VARCHAR(255)  NULL,
    notes           VARCHAR(2000) NULL,
    scheduled_by_id BIGINT        NOT NULL,
    CONSTRAINT pk_interviews PRIMARY KEY (id),
    CONSTRAINT uk_interviews_round UNIQUE (application_id, round_number),
    CONSTRAINT fk_interviews_application FOREIGN KEY (application_id) REFERENCES applications (id) ON DELETE CASCADE,
    CONSTRAINT fk_interviews_scheduled_by FOREIGN KEY (scheduled_by_id) REFERENCES users (id),
    CONSTRAINT ck_interviews_round CHECK (round_number >= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
