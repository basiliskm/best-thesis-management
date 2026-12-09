-- V3__code_lists.sql
-- Όλες οι λίστες της εφαρμογής σε δύο πίνακες, όπως το CODE_LIST / CODE_LIST_VALUES του BeST
-- (docs/02-identity-and-audit.md). Ο κώδικας ψάχνει μια τιμή ΜΟΝΟ με το ucode, ποτέ με το id
-- ή την περιγραφή. Μια τιμή που χρησιμοποιείται δεν σβήνεται: αποσύρεται με active = 0.
--
-- Τα audit πεδία μπαίνουν εδώ, αλλά τα FK τους προς users μπαίνουν στο V6: ο χρήστης system
-- (id 0) δεν υπάρχει ακόμη. Τα γεμίζουν οι triggers του V7 και το backend.

CREATE TABLE code_list (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    code        VARCHAR(30)  NOT NULL COMMENT 'Stable list key the code uses, upper-case English, e.g. APP_ROLES',
    description VARCHAR(200) NOT NULL COMMENT 'What the list holds',
    created     DATETIME(6)  NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was created (UTC)',
    created_by  BIGINT       NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who created the row; 0 = system',
    updated     DATETIME(6)  NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was last changed (UTC)',
    updated_by  BIGINT       NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who last changed the row; 0 = system',
    CONSTRAINT pk_code_list PRIMARY KEY (id),
    CONSTRAINT uk_code_list_code UNIQUE (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='One row per list of values used by the application (roles, statuses, categories...)';

CREATE TABLE code_list_values (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    cl_code       VARCHAR(30)  NOT NULL COMMENT 'FK -> CODE_LIST. The list this value belongs to',
    -- μοναδικό σε ΟΛΕΣ τις λίστες, γι' αυτό κάθε λίστα έχει δικό της πρόθεμα (ROLE_, ACC_, JOB_...)
    ucode         VARCHAR(50)  NOT NULL COMMENT 'Stable value key the code searches by, unique across all lists, e.g. ROLE_ADMIN',
    description   VARCHAR(200) NOT NULL COMMENT 'English label, shown when the screen has no translation for the ucode',
    display_order INT          NOT NULL DEFAULT 0 COMMENT 'Position of the value in dropdowns, lowest first',
    active        TINYINT(1)   NOT NULL DEFAULT 1 COMMENT 'Value can be chosen for new records; retired values stay for old ones (1: YES, 0: NO)',
    created       DATETIME(6)  NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was created (UTC)',
    created_by    BIGINT       NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who created the row; 0 = system',
    updated       DATETIME(6)  NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was last changed (UTC)',
    updated_by    BIGINT       NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who last changed the row; 0 = system',
    CONSTRAINT pk_code_list_values PRIMARY KEY (id),
    CONSTRAINT uk_code_list_values_ucode UNIQUE (ucode),
    CONSTRAINT fk_code_list_values_list FOREIGN KEY (cl_code) REFERENCES code_list (code),
    CONSTRAINT ck_code_list_values_active CHECK (active IN (0, 1)),
    -- τα dropdowns: ενεργές τιμές μιας λίστας με τη σειρά τους
    INDEX idx_code_list_values_list (cl_code, active, display_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='The values of every list; other tables point here with an id column named after the list';

-- ---------------------------------------------------------------- οι λίστες
-- Το JOB_CATEGORY γεμίζει στο V5, από τον πίνακα categories που αντικαθιστά.
INSERT INTO code_list (code, description) VALUES
    ('APP_ROLES',          'Application roles'),
    ('ACTIVE_STATUS',      'Account status'),
    ('EMPLOYMENT_STATUS',  'Current employment status of a candidate'),
    ('JOB_CATEGORY',       'Job categories: the developer specialisations'),
    ('LOGIN_EVENTS',       'Events of the login history'),
    ('WORK_MODE',          'Where the work of a job posting happens'),
    ('EMPLOYMENT_TYPE',    'Contract type of a job posting'),
    ('JOB_STATUS',         'Lifecycle status of a job posting'),
    ('APPLICATION_STATUS', 'Hiring pipeline status of an application');

INSERT INTO code_list_values (cl_code, ucode, description, display_order) VALUES
    ('APP_ROLES', 'ROLE_CANDIDATE', 'Candidate', 10),
    ('APP_ROLES', 'ROLE_RECRUITER', 'Recruiter', 20),
    ('APP_ROLES', 'ROLE_ADMIN',     'Admin',     30),

    ('ACTIVE_STATUS', 'ACC_ACTIVE',   'Active',               10),
    ('ACTIVE_STATUS', 'ACC_INACTIVE', 'Inactive',             20),
    ('ACTIVE_STATUS', 'ACC_PENDING',  'Pending confirmation', 30),
    ('ACTIVE_STATUS', 'ACC_LOCKED',   'Locked',               40),

    -- πρόταση (docs/02 §6): η κατάσταση ενός developer σήμερα
    ('EMPLOYMENT_STATUS', 'EMP_FULL_TIME',  'Full-time',        10),
    ('EMPLOYMENT_STATUS', 'EMP_PART_TIME',  'Part-time',        20),
    ('EMPLOYMENT_STATUS', 'EMP_CONTRACTOR', 'Contractor',       30),
    ('EMPLOYMENT_STATUS', 'EMP_FREELANCER', 'Freelancer',       40),
    ('EMPLOYMENT_STATUS', 'EMP_UNEMPLOYED', 'Looking for work', 50),
    ('EMPLOYMENT_STATUS', 'EMP_STUDENT',    'Student',          60),

    ('LOGIN_EVENTS', 'LOGIN_OK',   'Successful login', 10),
    ('LOGIN_EVENTS', 'LOGIN_FAIL', 'Failed login',     20),
    ('LOGIN_EVENTS', 'LOGOUT',     'Logout',           30),
    ('LOGIN_EVENTS', 'SIGNUP',     'Sign-up',          40),

    ('WORK_MODE', 'WM_ON_SITE', 'On-site', 10),
    ('WORK_MODE', 'WM_HYBRID',  'Hybrid',  20),
    ('WORK_MODE', 'WM_REMOTE',  'Remote',  30),

    ('EMPLOYMENT_TYPE', 'ET_FULL_TIME',  'Full-time',  10),
    ('EMPLOYMENT_TYPE', 'ET_PART_TIME',  'Part-time',  20),
    ('EMPLOYMENT_TYPE', 'ET_INTERNSHIP', 'Internship', 30),

    ('JOB_STATUS', 'JOB_DRAFT',  'Draft',  10),
    ('JOB_STATUS', 'JOB_OPEN',   'Open',   20),
    ('JOB_STATUS', 'JOB_FILLED', 'Filled', 30),
    ('JOB_STATUS', 'JOB_CLOSED', 'Closed', 40),

    ('APPLICATION_STATUS', 'APPL_SUBMITTED', 'Submitted', 10),
    ('APPLICATION_STATUS', 'APPL_SCREENING', 'Screening', 20),
    ('APPLICATION_STATUS', 'APPL_INTERVIEW', 'Interview', 30),
    ('APPLICATION_STATUS', 'APPL_OFFERED',   'Offered',   40),
    ('APPLICATION_STATUS', 'APPL_HIRED',     'Hired',     50),
    ('APPLICATION_STATUS', 'APPL_DECLINED',  'Declined',  60),
    ('APPLICATION_STATUS', 'APPL_REJECTED',  'Rejected',  70),
    ('APPLICATION_STATUS', 'APPL_WITHDRAWN', 'Withdrawn', 80);
