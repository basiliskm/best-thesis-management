-- V4__identity_tables.sql
-- Ο χρήστης σπάει σε πέντε πίνακες (docs/02-identity-and-audit.md §5), όπως στο BeST:
--   users             μόνο η ταυτότητα (uuid, όνομα)
--   user_details      email, εργασιακή κατάσταση, κατηγορία, κατάσταση λογαριασμού
--   user_credentials  username, hash του κωδικού, κλείδωμα, logout
--   user_roles        οι ρόλοι (λίστα APP_ROLES)
--   user_log          το ιστορικό σύνδεσης
--
-- Οι υπάρχοντες χρήστες ΜΕΤΑΦΕΡΟΝΤΑΙ: κανένα id δεν αλλάζει, άρα τα FK των αγγελιών και των
-- αιτήσεων μένουν όπως είναι. Μετά τη μεταφορά, οι στήλες email / password / role / active
-- φεύγουν από το users.

-- ---------------------------------------------------------------- username για τους υπάρχοντες
-- Το κομμάτι του email πριν από το @, με μικρά και μόνο a-z 0-9 . _ -
-- Πολύ μικρό → user_<id>· διπλό → <αρχή>_<id>.
CREATE TABLE tmp_username (
    user_id  BIGINT      NOT NULL PRIMARY KEY,
    username VARCHAR(30) NOT NULL
);
INSERT INTO tmp_username (user_id, username)
SELECT id, LEFT(REGEXP_REPLACE(LOWER(SUBSTRING_INDEX(email, '@', 1)), '[^a-z0-9._-]', ''), 30)
FROM users;

UPDATE tmp_username SET username = CONCAT('user_', user_id) WHERE CHAR_LENGTH(username) < 3;

-- Σε δεύτερο πίνακα: η MySQL δεν αφήνει UPDATE με υποερώτημα στον ίδιο πίνακα.
CREATE TABLE tmp_username_dup AS
SELECT username FROM tmp_username GROUP BY username HAVING COUNT(*) > 1;
UPDATE tmp_username SET username = CONCAT(LEFT(username, 20), '_', user_id)
WHERE username IN (SELECT username FROM tmp_username_dup);

-- ---------------------------------------------------------------- οι νέοι πίνακες
CREATE TABLE user_details (
    id                   BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    user_id              BIGINT       NOT NULL COMMENT 'FK -> USERS. The user these details belong to (one row per user)',
    -- η collation utf8mb4_0900_ai_ci αγνοεί πεζά / κεφαλαία, άρα το UNIQUE πιάνει και το Maria@ / maria@
    email                VARCHAR(150) NOT NULL COMMENT 'Contact and login email, stored in lower case; unique regardless of case',
    employment_status_id BIGINT       NULL COMMENT 'FK -> CODE_LIST_VALUES. List: EMPLOYMENT_STATUS (Current employment status of a candidate). Values: EMP_FULL_TIME, EMP_PART_TIME, EMP_CONTRACTOR, EMP_FREELANCER, EMP_UNEMPLOYED, EMP_STUDENT. Empty for recruiters and admins',
    job_category_id      BIGINT       NULL COMMENT 'FK -> CODE_LIST_VALUES. List: JOB_CATEGORY (Job categories: the developer specialisations). Values: CAT_BACKEND, CAT_FRONTEND, CAT_FULL_STACK, ... (the admin adds more). Empty for recruiters and admins',
    active_id            BIGINT       NOT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: ACTIVE_STATUS (Account status). Values: ACC_ACTIVE, ACC_INACTIVE, ACC_PENDING, ACC_LOCKED. Only ACC_ACTIVE can log in',
    created              DATETIME(6)  NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was created (UTC)',
    created_by           BIGINT       NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who created the row; 0 = system',
    updated              DATETIME(6)  NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was last changed (UTC)',
    updated_by           BIGINT       NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who last changed the row; 0 = system',
    CONSTRAINT pk_user_details PRIMARY KEY (id),
    CONSTRAINT uk_user_details_user UNIQUE (user_id),
    CONSTRAINT uk_user_details_email UNIQUE (email),
    CONSTRAINT fk_user_details_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_user_details_employment_status FOREIGN KEY (employment_status_id) REFERENCES code_list_values (id),
    CONSTRAINT fk_user_details_job_category FOREIGN KEY (job_category_id) REFERENCES code_list_values (id),
    CONSTRAINT fk_user_details_active FOREIGN KEY (active_id) REFERENCES code_list_values (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='Contact details, candidate profile and account status of a user (1:1 with USERS)';

CREATE TABLE user_credentials (
    id                 BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    user_id            BIGINT       NOT NULL COMMENT 'FK -> USERS. Owner of this login (one row per user; the system user has none and cannot log in)',
    username           VARCHAR(30)  NOT NULL COMMENT 'Login name: 3-30 characters a-z 0-9 . _ -, stored in lower case; unique regardless of case',
    password_hash      VARCHAR(100) NOT NULL COMMENT 'BCrypt hash with its salt inside; the plain password is never stored',
    last_login         DATETIME(6)  NULL COMMENT 'Last successful login (UTC); empty if the user never logged in',
    failed_attempts    INT          NOT NULL DEFAULT 0 COMMENT 'Consecutive failed logins since the last success; reaching the limit sets locked_until',
    locked_until       DATETIME(6)  NULL COMMENT 'Login is refused until this moment (UTC) after too many failed attempts; empty = not locked',
    password_changed   DATETIME(6)  NOT NULL COMMENT 'When the password was last set (UTC)',
    tokens_valid_after DATETIME(6)  NULL COMMENT 'Tokens issued before this moment (UTC) are rejected; set on logout. Empty = every unexpired token is valid',
    created            DATETIME(6)  NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was created (UTC)',
    created_by         BIGINT       NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who created the row; 0 = system',
    updated            DATETIME(6)  NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was last changed (UTC)',
    updated_by         BIGINT       NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who last changed the row; 0 = system',
    CONSTRAINT pk_user_credentials PRIMARY KEY (id),
    CONSTRAINT uk_user_credentials_user UNIQUE (user_id),
    CONSTRAINT uk_user_credentials_username UNIQUE (username),
    CONSTRAINT fk_user_credentials_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT ck_user_credentials_failed_attempts CHECK (failed_attempts >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='Login name, password hash and lock-out state of a user (1:1 with USERS)';

CREATE TABLE user_roles (
    id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    user_id    BIGINT      NOT NULL COMMENT 'FK -> USERS. The user who has the role',
    role_id    BIGINT      NOT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: APP_ROLES (Application roles). Values: ROLE_CANDIDATE, ROLE_RECRUITER, ROLE_ADMIN',
    created    DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was created (UTC)',
    created_by BIGINT      NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who created the row; 0 = system',
    updated    DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was last changed (UTC)',
    updated_by BIGINT      NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who last changed the row; 0 = system',
    CONSTRAINT pk_user_roles PRIMARY KEY (id),
    CONSTRAINT uk_user_roles_user_role UNIQUE (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES code_list_values (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='Roles of each user; the schema allows several, the application gives one';

CREATE TABLE user_log (
    id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    -- κενό σε αποτυχία με άγνωστο username· το username που δοκιμάστηκε ΔΕΝ κρατιέται
    -- (συχνά κάποιος γράφει κατά λάθος τον κωδικό του στο πεδίο του username)
    user_id    BIGINT       NULL COMMENT 'FK -> USERS. The user the event is about; empty for a failed login with an unknown username',
    log_date   DATETIME(6)  NOT NULL COMMENT 'When the event happened (UTC)',
    event_id   BIGINT       NOT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: LOGIN_EVENTS (Events of the login history). Values: LOGIN_OK, LOGIN_FAIL, LOGOUT, SIGNUP',
    ip         VARCHAR(45)  NULL COMMENT 'IP address of the request (45 characters fit IPv6)',
    user_agent VARCHAR(500) NULL COMMENT 'Browser or client of the request, cut to 500 characters',
    created    DATETIME(6)  NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was created (UTC)',
    created_by BIGINT       NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who created the row; 0 = system',
    updated    DATETIME(6)  NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was last changed (UTC)',
    updated_by BIGINT       NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who last changed the row; 0 = system',
    CONSTRAINT pk_user_log PRIMARY KEY (id),
    CONSTRAINT fk_user_log_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_user_log_event FOREIGN KEY (event_id) REFERENCES code_list_values (id),
    -- «οι συνδέσεις ενός χρήστη, πιο πρόσφατες πρώτα»
    INDEX idx_user_log_user_date (user_id, log_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='Login history: sign-ups, successful and failed logins, logouts';

-- ---------------------------------------------------------------- μεταφορά των υπαρχόντων χρηστών
-- Τα audit πεδία παίρνουν τον system (0): η μεταφορά την κάνει το σύστημα.
INSERT INTO user_details (user_id, email, active_id, created, created_by, updated, updated_by)
SELECT u.id, LOWER(u.email), v.id, u.created_at, 0, u.updated_at, 0
FROM users u
JOIN code_list_values v ON v.ucode = IF(u.active, 'ACC_ACTIVE', 'ACC_INACTIVE');

INSERT INTO user_credentials (user_id, username, password_hash, failed_attempts, password_changed,
                              created, created_by, updated, updated_by)
SELECT u.id, t.username, u.password, 0, u.created_at, u.created_at, 0, u.updated_at, 0
FROM users u
JOIN tmp_username t ON t.user_id = u.id;

INSERT INTO user_roles (user_id, role_id, created, created_by, updated, updated_by)
SELECT u.id, v.id, u.created_at, 0, u.updated_at, 0
FROM users u
JOIN code_list_values v ON v.ucode = CONCAT('ROLE_', u.role);

DROP TABLE tmp_username_dup;
DROP TABLE tmp_username;

-- ---------------------------------------------------------------- το users κρατά μόνο την ταυτότητα
ALTER TABLE users
    DROP CHECK ck_users_role,
    DROP INDEX uk_users_email,
    DROP COLUMN email,
    DROP COLUMN password,
    DROP COLUMN role,
    DROP COLUMN active,
    CHANGE COLUMN created_at created DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was created (UTC)',
    ADD COLUMN created_by BIGINT NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who created the row; 0 = system' AFTER created,
    CHANGE COLUMN updated_at updated DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was last changed (UTC)' AFTER created_by,
    ADD COLUMN updated_by BIGINT NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who last changed the row; 0 = system' AFTER updated;

-- ---------------------------------------------------------------- ο χρήστης system
-- id 0: το 1 είναι ήδη ο admin σε κάθε εγκατάσταση. Κάνει ό,τι γίνεται χωρίς συνδεδεμένο χρήστη
-- (signup, μεταφορές, εγγραφές από έξω). Δεν έχει credentials, άρα δεν κάνει ποτέ login.
-- Το NO_AUTO_VALUE_ON_ZERO χρειάζεται για να μπει το 0 ως id· το mysqldump το βάζει μόνο του.
SET @gx_old_sql_mode = @@SESSION.sql_mode;
SET SESSION sql_mode = CONCAT(@@SESSION.sql_mode, ',NO_AUTO_VALUE_ON_ZERO');
INSERT INTO users (id, uuid, firstname, lastname, created, created_by, updated, updated_by)
VALUES (0, UUID_TO_BIN('00000000-0000-0000-0000-000000000000'), 'System', 'GalAxis',
        UTC_TIMESTAMP(6), 0, UTC_TIMESTAMP(6), 0);
SET SESSION sql_mode = @gx_old_sql_mode;
