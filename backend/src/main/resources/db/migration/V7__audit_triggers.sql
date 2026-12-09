-- V7__audit_triggers.sql
-- Η δεύτερη γραμμή ασφαλείας του audit, όπως οι BIU_<πίνακας> του Captain (sql/03_tds_audit.sql).
-- Η πρώτη είναι το AbstractEntity του backend· οι triggers πιάνουν ό,τι γράφεται από έξω
-- (IntelliJ, scripts). Η MySQL δεν έχει «BEFORE INSERT OR UPDATE», άρα δύο ανά πίνακα:
--   bi_<πίνακας>  BEFORE INSERT: όποιο audit πεδίο λείπει παίρνει τώρα / system (0)
--   bu_<πίνακας>  BEFORE UPDATE: το created δεν αλλάζει ποτέ· αν η εντολή δεν άγγιξε το updated,
--                 ήρθε από έξω, άρα updated = τώρα και, αν δεν όρισε χρήστη, updated_by = 0.
--                 Το backend αλλάζει πάντα το updated (με μικροδευτερόλεπτα), οπότε οι δικές του
--                 εγγραφές μένουν όπως τις έγραψε.
--
-- Επιπλέον, όπου μια στήλη δείχνει σε code_list_values, ο trigger ελέγχει ότι η τιμή είναι της
-- ΣΩΣΤΗΣ λίστας: το FK μόνο του θα δεχόταν και έναν ρόλο σε πεδίο κατάστασης.
--
-- ΠΡΟΫΠΟΘΕΣΗ: η MySQL τρέχει με --log-bin-trust-function-creators=1 (docker-compose.yml).
-- Χωρίς αυτό, ένας χρήστης που δεν είναι root δεν φτιάχνει triggers όσο υπάρχει binary log.

DELIMITER //

-- ================================================================ code_list
CREATE TRIGGER bi_code_list BEFORE INSERT ON code_list FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
END//

CREATE TRIGGER bu_code_list BEFORE UPDATE ON code_list FOR EACH ROW
BEGIN
    SET NEW.created = OLD.created;
    SET NEW.created_by = OLD.created_by;
    IF NEW.updated <=> OLD.updated THEN
        SET NEW.updated = UTC_TIMESTAMP(6);
        IF NEW.updated_by <=> OLD.updated_by THEN SET NEW.updated_by = 0; END IF;
    END IF;
    SET NEW.updated_by = COALESCE(NEW.updated_by, 0);
END//

-- ================================================================ code_list_values
CREATE TRIGGER bi_code_list_values BEFORE INSERT ON code_list_values FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
    SET NEW.ucode      = UPPER(TRIM(NEW.ucode));
END//

CREATE TRIGGER bu_code_list_values BEFORE UPDATE ON code_list_values FOR EACH ROW
BEGIN
    SET NEW.created = OLD.created;
    SET NEW.created_by = OLD.created_by;
    IF NEW.updated <=> OLD.updated THEN
        SET NEW.updated = UTC_TIMESTAMP(6);
        IF NEW.updated_by <=> OLD.updated_by THEN SET NEW.updated_by = 0; END IF;
    END IF;
    SET NEW.updated_by = COALESCE(NEW.updated_by, 0);
    -- ο κώδικας βρίσκει την τιμή με το ucode: αν άλλαζε, θα την έχανε
    IF NOT (NEW.ucode <=> OLD.ucode) OR NOT (NEW.cl_code <=> OLD.cl_code) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'code_list_values: ucode and cl_code never change; retire the value with active = 0 and add a new one';
    END IF;
END//

-- ================================================================ users
CREATE TRIGGER bi_users BEFORE INSERT ON users FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
    IF NEW.uuid IS NULL THEN SET NEW.uuid = UUID_TO_BIN(UUID()); END IF;
END//

CREATE TRIGGER bu_users BEFORE UPDATE ON users FOR EACH ROW
BEGIN
    SET NEW.created = OLD.created;
    SET NEW.created_by = OLD.created_by;
    SET NEW.uuid = OLD.uuid;
    IF NEW.updated <=> OLD.updated THEN
        SET NEW.updated = UTC_TIMESTAMP(6);
        IF NEW.updated_by <=> OLD.updated_by THEN SET NEW.updated_by = 0; END IF;
    END IF;
    SET NEW.updated_by = COALESCE(NEW.updated_by, 0);
END//

-- ================================================================ user_details
CREATE TRIGGER bi_user_details BEFORE INSERT ON user_details FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
    SET NEW.email      = LOWER(TRIM(NEW.email));
    IF NEW.employment_status_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.employment_status_id AND cl_code = 'EMPLOYMENT_STATUS') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_details.employment_status_id: not a value of list EMPLOYMENT_STATUS';
    END IF;
    IF NEW.job_category_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.job_category_id AND cl_code = 'JOB_CATEGORY') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_details.job_category_id: not a value of list JOB_CATEGORY';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.active_id AND cl_code = 'ACTIVE_STATUS') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_details.active_id: not a value of list ACTIVE_STATUS';
    END IF;
END//

CREATE TRIGGER bu_user_details BEFORE UPDATE ON user_details FOR EACH ROW
BEGIN
    SET NEW.created = OLD.created;
    SET NEW.created_by = OLD.created_by;
    IF NEW.updated <=> OLD.updated THEN
        SET NEW.updated = UTC_TIMESTAMP(6);
        IF NEW.updated_by <=> OLD.updated_by THEN SET NEW.updated_by = 0; END IF;
    END IF;
    SET NEW.updated_by = COALESCE(NEW.updated_by, 0);
    SET NEW.email      = LOWER(TRIM(NEW.email));
    IF NEW.employment_status_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.employment_status_id AND cl_code = 'EMPLOYMENT_STATUS') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_details.employment_status_id: not a value of list EMPLOYMENT_STATUS';
    END IF;
    IF NEW.job_category_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.job_category_id AND cl_code = 'JOB_CATEGORY') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_details.job_category_id: not a value of list JOB_CATEGORY';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.active_id AND cl_code = 'ACTIVE_STATUS') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_details.active_id: not a value of list ACTIVE_STATUS';
    END IF;
END//

-- ================================================================ user_credentials
CREATE TRIGGER bi_user_credentials BEFORE INSERT ON user_credentials FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
    SET NEW.username   = LOWER(TRIM(NEW.username));
    SET NEW.password_changed = COALESCE(NEW.password_changed, NEW.created);
    IF NEW.user_id = 0 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_credentials: the system user (0) never gets a login';
    END IF;
END//

CREATE TRIGGER bu_user_credentials BEFORE UPDATE ON user_credentials FOR EACH ROW
BEGIN
    SET NEW.created = OLD.created;
    SET NEW.created_by = OLD.created_by;
    IF NEW.updated <=> OLD.updated THEN
        SET NEW.updated = UTC_TIMESTAMP(6);
        IF NEW.updated_by <=> OLD.updated_by THEN SET NEW.updated_by = 0; END IF;
    END IF;
    SET NEW.updated_by = COALESCE(NEW.updated_by, 0);
    SET NEW.username   = LOWER(TRIM(NEW.username));
END//

-- ================================================================ user_roles
CREATE TRIGGER bi_user_roles BEFORE INSERT ON user_roles FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.role_id AND cl_code = 'APP_ROLES') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_roles.role_id: not a value of list APP_ROLES';
    END IF;
END//

CREATE TRIGGER bu_user_roles BEFORE UPDATE ON user_roles FOR EACH ROW
BEGIN
    SET NEW.created = OLD.created;
    SET NEW.created_by = OLD.created_by;
    IF NEW.updated <=> OLD.updated THEN
        SET NEW.updated = UTC_TIMESTAMP(6);
        IF NEW.updated_by <=> OLD.updated_by THEN SET NEW.updated_by = 0; END IF;
    END IF;
    SET NEW.updated_by = COALESCE(NEW.updated_by, 0);
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.role_id AND cl_code = 'APP_ROLES') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_roles.role_id: not a value of list APP_ROLES';
    END IF;
END//

-- ================================================================ user_log
CREATE TRIGGER bi_user_log BEFORE INSERT ON user_log FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
    SET NEW.log_date   = COALESCE(NEW.log_date, NEW.created);
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.event_id AND cl_code = 'LOGIN_EVENTS') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_log.event_id: not a value of list LOGIN_EVENTS';
    END IF;
END//

CREATE TRIGGER bu_user_log BEFORE UPDATE ON user_log FOR EACH ROW
BEGIN
    SET NEW.created = OLD.created;
    SET NEW.created_by = OLD.created_by;
    IF NEW.updated <=> OLD.updated THEN
        SET NEW.updated = UTC_TIMESTAMP(6);
        IF NEW.updated_by <=> OLD.updated_by THEN SET NEW.updated_by = 0; END IF;
    END IF;
    SET NEW.updated_by = COALESCE(NEW.updated_by, 0);
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.event_id AND cl_code = 'LOGIN_EVENTS') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_log.event_id: not a value of list LOGIN_EVENTS';
    END IF;
END//

-- ================================================================ companies
CREATE TRIGGER bi_companies BEFORE INSERT ON companies FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
END//

CREATE TRIGGER bu_companies BEFORE UPDATE ON companies FOR EACH ROW
BEGIN
    SET NEW.created = OLD.created;
    SET NEW.created_by = OLD.created_by;
    IF NEW.updated <=> OLD.updated THEN
        SET NEW.updated = UTC_TIMESTAMP(6);
        IF NEW.updated_by <=> OLD.updated_by THEN SET NEW.updated_by = 0; END IF;
    END IF;
    SET NEW.updated_by = COALESCE(NEW.updated_by, 0);
END//

-- ================================================================ recruiter_profiles
CREATE TRIGGER bi_recruiter_profiles BEFORE INSERT ON recruiter_profiles FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
END//

CREATE TRIGGER bu_recruiter_profiles BEFORE UPDATE ON recruiter_profiles FOR EACH ROW
BEGIN
    SET NEW.created = OLD.created;
    SET NEW.created_by = OLD.created_by;
    IF NEW.updated <=> OLD.updated THEN
        SET NEW.updated = UTC_TIMESTAMP(6);
        IF NEW.updated_by <=> OLD.updated_by THEN SET NEW.updated_by = 0; END IF;
    END IF;
    SET NEW.updated_by = COALESCE(NEW.updated_by, 0);
END//

-- ================================================================ job_postings
CREATE TRIGGER bi_job_postings BEFORE INSERT ON job_postings FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
    IF NEW.uuid IS NULL THEN SET NEW.uuid = UUID_TO_BIN(UUID()); END IF;
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.category_id AND cl_code = 'JOB_CATEGORY') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'job_postings.category_id: not a value of list JOB_CATEGORY';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.work_mode_id AND cl_code = 'WORK_MODE') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'job_postings.work_mode_id: not a value of list WORK_MODE';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.employment_type_id AND cl_code = 'EMPLOYMENT_TYPE') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'job_postings.employment_type_id: not a value of list EMPLOYMENT_TYPE';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.status_id AND cl_code = 'JOB_STATUS') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'job_postings.status_id: not a value of list JOB_STATUS';
    END IF;
END//

CREATE TRIGGER bu_job_postings BEFORE UPDATE ON job_postings FOR EACH ROW
BEGIN
    SET NEW.created = OLD.created;
    SET NEW.created_by = OLD.created_by;
    SET NEW.uuid = OLD.uuid;
    IF NEW.updated <=> OLD.updated THEN
        SET NEW.updated = UTC_TIMESTAMP(6);
        IF NEW.updated_by <=> OLD.updated_by THEN SET NEW.updated_by = 0; END IF;
    END IF;
    SET NEW.updated_by = COALESCE(NEW.updated_by, 0);
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.category_id AND cl_code = 'JOB_CATEGORY') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'job_postings.category_id: not a value of list JOB_CATEGORY';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.work_mode_id AND cl_code = 'WORK_MODE') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'job_postings.work_mode_id: not a value of list WORK_MODE';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.employment_type_id AND cl_code = 'EMPLOYMENT_TYPE') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'job_postings.employment_type_id: not a value of list EMPLOYMENT_TYPE';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.status_id AND cl_code = 'JOB_STATUS') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'job_postings.status_id: not a value of list JOB_STATUS';
    END IF;
END//

-- ================================================================ applications
CREATE TRIGGER bi_applications BEFORE INSERT ON applications FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
    IF NEW.uuid IS NULL THEN SET NEW.uuid = UUID_TO_BIN(UUID()); END IF;
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.status_id AND cl_code = 'APPLICATION_STATUS') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'applications.status_id: not a value of list APPLICATION_STATUS';
    END IF;
END//

CREATE TRIGGER bu_applications BEFORE UPDATE ON applications FOR EACH ROW
BEGIN
    SET NEW.created = OLD.created;
    SET NEW.created_by = OLD.created_by;
    SET NEW.uuid = OLD.uuid;
    IF NEW.updated <=> OLD.updated THEN
        SET NEW.updated = UTC_TIMESTAMP(6);
        IF NEW.updated_by <=> OLD.updated_by THEN SET NEW.updated_by = 0; END IF;
    END IF;
    SET NEW.updated_by = COALESCE(NEW.updated_by, 0);
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.status_id AND cl_code = 'APPLICATION_STATUS') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'applications.status_id: not a value of list APPLICATION_STATUS';
    END IF;
END//

-- ================================================================ application_status_changes
CREATE TRIGGER bi_application_status_changes BEFORE INSERT ON application_status_changes FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
    IF NEW.from_status_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.from_status_id AND cl_code = 'APPLICATION_STATUS') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'application_status_changes.from_status_id: not a value of list APPLICATION_STATUS';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.to_status_id AND cl_code = 'APPLICATION_STATUS') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'application_status_changes.to_status_id: not a value of list APPLICATION_STATUS';
    END IF;
END//

CREATE TRIGGER bu_application_status_changes BEFORE UPDATE ON application_status_changes FOR EACH ROW
BEGIN
    SET NEW.created = OLD.created;
    SET NEW.created_by = OLD.created_by;
    IF NEW.updated <=> OLD.updated THEN
        SET NEW.updated = UTC_TIMESTAMP(6);
        IF NEW.updated_by <=> OLD.updated_by THEN SET NEW.updated_by = 0; END IF;
    END IF;
    SET NEW.updated_by = COALESCE(NEW.updated_by, 0);
    IF NEW.from_status_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.from_status_id AND cl_code = 'APPLICATION_STATUS') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'application_status_changes.from_status_id: not a value of list APPLICATION_STATUS';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.to_status_id AND cl_code = 'APPLICATION_STATUS') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'application_status_changes.to_status_id: not a value of list APPLICATION_STATUS';
    END IF;
END//

-- ================================================================ interviews
CREATE TRIGGER bi_interviews BEFORE INSERT ON interviews FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
END//

CREATE TRIGGER bu_interviews BEFORE UPDATE ON interviews FOR EACH ROW
BEGIN
    SET NEW.created = OLD.created;
    SET NEW.created_by = OLD.created_by;
    IF NEW.updated <=> OLD.updated THEN
        SET NEW.updated = UTC_TIMESTAMP(6);
        IF NEW.updated_by <=> OLD.updated_by THEN SET NEW.updated_by = 0; END IF;
    END IF;
    SET NEW.updated_by = COALESCE(NEW.updated_by, 0);
END//

DELIMITER ;
