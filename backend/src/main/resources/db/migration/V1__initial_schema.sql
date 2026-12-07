-- V1__initial_schema.sql
-- MySQL 8 / InnoDB / utf8mb4_0900_ai_ci
-- Το σχήμα βγαίνει από το domain model (docs/01-domain-model.md §4).
-- Το Hibernate τρέχει με ddl-auto=validate: αν entity και πίνακας διαφωνούν, η εφαρμογή δεν ξεκινά.

-- =========================
-- Δεδομένα αναφοράς
-- =========================
CREATE TABLE universities (
    id   BIGINT       NOT NULL AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL,
    CONSTRAINT pk_universities PRIMARY KEY (id),
    CONSTRAINT uk_universities_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE departments (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    name          VARCHAR(150) NOT NULL,
    university_id BIGINT       NOT NULL,
    CONSTRAINT pk_departments PRIMARY KEY (id),
    CONSTRAINT uk_departments_university_name UNIQUE (university_id, name),
    CONSTRAINT fk_departments_university FOREIGN KEY (university_id) REFERENCES universities (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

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
    active     TINYINT(1)   NOT NULL DEFAULT 1,
    created_at DATETIME     NOT NULL,
    updated_at DATETIME     NOT NULL,
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uk_users_uuid UNIQUE (uuid),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT ck_users_role CHECK (role IN ('STUDENT', 'PROFESSOR', 'ADMIN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE student_profiles (
    id                  BIGINT      NOT NULL AUTO_INCREMENT,
    user_id             BIGINT      NOT NULL,
    registration_number VARCHAR(20) NOT NULL,
    department_id       BIGINT      NOT NULL,
    created_at          DATETIME    NOT NULL,
    updated_at          DATETIME    NOT NULL,
    CONSTRAINT pk_student_profiles PRIMARY KEY (id),
    CONSTRAINT uk_student_profiles_user UNIQUE (user_id),
    CONSTRAINT uk_student_profiles_registration_number UNIQUE (registration_number),
    CONSTRAINT fk_student_profiles_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_student_profiles_department FOREIGN KEY (department_id) REFERENCES departments (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE professor_profiles (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    user_id       BIGINT      NOT NULL,
    academic_rank VARCHAR(30) NOT NULL,
    department_id BIGINT      NOT NULL,
    created_at    DATETIME    NOT NULL,
    updated_at    DATETIME    NOT NULL,
    CONSTRAINT pk_professor_profiles PRIMARY KEY (id),
    CONSTRAINT uk_professor_profiles_user UNIQUE (user_id),
    CONSTRAINT fk_professor_profiles_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_professor_profiles_department FOREIGN KEY (department_id) REFERENCES departments (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- =========================
-- Topics
-- =========================
CREATE TABLE thesis_topics (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    uuid           BINARY(16)   NOT NULL,
    title          VARCHAR(200) NOT NULL,
    description    TEXT         NOT NULL,
    supervisor_id  BIGINT       NOT NULL,
    proposed_by_id BIGINT       NULL,
    department_id  BIGINT       NOT NULL,
    academic_year  VARCHAR(9)   NOT NULL,
    max_students   INT          NOT NULL,
    origin         VARCHAR(20)  NOT NULL,
    status         VARCHAR(20)  NOT NULL,
    created_at     DATETIME     NOT NULL,
    updated_at     DATETIME     NOT NULL,
    CONSTRAINT pk_thesis_topics PRIMARY KEY (id),
    CONSTRAINT uk_thesis_topics_uuid UNIQUE (uuid),
    CONSTRAINT fk_thesis_topics_supervisor FOREIGN KEY (supervisor_id) REFERENCES users (id),
    CONSTRAINT fk_thesis_topics_proposed_by FOREIGN KEY (proposed_by_id) REFERENCES users (id),
    CONSTRAINT fk_thesis_topics_department FOREIGN KEY (department_id) REFERENCES departments (id),
    CONSTRAINT ck_thesis_topics_max_students CHECK (max_students >= 1),
    CONSTRAINT ck_thesis_topics_origin CHECK (origin IN ('CATALOGUE', 'STUDENT_PROPOSAL')),
    CONSTRAINT ck_thesis_topics_status CHECK (status IN ('DRAFT', 'OPEN', 'ASSIGNED', 'ARCHIVED')),
    -- ο κατάλογος ψάχνεται πάντα ανά κατάσταση και τμήμα
    INDEX idx_thesis_topics_status_department (status, department_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- =========================
-- Supervision (το aggregate Thesis)
-- =========================
CREATE TABLE theses (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    uuid            BINARY(16)    NOT NULL,
    student_id      BIGINT        NOT NULL,
    supervisor_id   BIGINT        NOT NULL,
    topic_id        BIGINT        NOT NULL,
    status          VARCHAR(20)   NOT NULL,
    request_message VARCHAR(1000) NULL,
    grade           DECIMAL(4, 2) NULL,
    created_at      DATETIME      NOT NULL,
    updated_at      DATETIME      NOT NULL,
    CONSTRAINT pk_theses PRIMARY KEY (id),
    CONSTRAINT uk_theses_uuid UNIQUE (uuid),
    CONSTRAINT fk_theses_student FOREIGN KEY (student_id) REFERENCES users (id),
    CONSTRAINT fk_theses_supervisor FOREIGN KEY (supervisor_id) REFERENCES users (id),
    CONSTRAINT fk_theses_topic FOREIGN KEY (topic_id) REFERENCES thesis_topics (id),
    CONSTRAINT ck_theses_status CHECK (status IN
        ('REQUESTED', 'IN_PROGRESS', 'UNDER_REVIEW', 'COMPLETED', 'REJECTED', 'WITHDRAWN')),
    CONSTRAINT ck_theses_grade CHECK (grade IS NULL OR (grade >= 5 AND grade <= 10)),
    -- «έχει ο φοιτητής ενεργή πτυχιακή;» / «πόσες θέσεις έμειναν στο θέμα;» / «τι επιβλέπω;»
    INDEX idx_theses_student_status (student_id, status),
    INDEX idx_theses_topic_status (topic_id, status),
    INDEX idx_theses_supervisor_status (supervisor_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE thesis_status_changes (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    thesis_id     BIGINT        NOT NULL,
    from_status   VARCHAR(20)   NULL,
    to_status     VARCHAR(20)   NOT NULL,
    changed_by_id BIGINT        NOT NULL,
    changed_at    DATETIME(6)   NOT NULL,
    comment       VARCHAR(1000) NULL,
    CONSTRAINT pk_thesis_status_changes PRIMARY KEY (id),
    CONSTRAINT fk_thesis_status_changes_thesis FOREIGN KEY (thesis_id) REFERENCES theses (id) ON DELETE CASCADE,
    CONSTRAINT fk_thesis_status_changes_changed_by FOREIGN KEY (changed_by_id) REFERENCES users (id),
    INDEX idx_thesis_status_changes_thesis (thesis_id, changed_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE thesis_submissions (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    thesis_id       BIGINT        NOT NULL,
    version         INT           NOT NULL,
    file_name       VARCHAR(255)  NOT NULL,
    content_type    VARCHAR(100)  NULL,
    size_bytes      BIGINT        NOT NULL,
    storage_path    VARCHAR(500)  NOT NULL,
    student_comment VARCHAR(1000) NULL,
    submitted_at    DATETIME(6)   NOT NULL,
    review_comment  VARCHAR(2000) NULL,
    CONSTRAINT pk_thesis_submissions PRIMARY KEY (id),
    CONSTRAINT uk_thesis_submissions_version UNIQUE (thesis_id, version),
    CONSTRAINT fk_thesis_submissions_thesis FOREIGN KEY (thesis_id) REFERENCES theses (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
