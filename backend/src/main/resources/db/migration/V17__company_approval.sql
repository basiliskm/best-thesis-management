-- V17__company_approval.sql
-- Φάση 2: ο εργοδότης γράφεται μόνος του μαζί με την εταιρεία του (απόφαση χρήστη 10/12):
--
--   * Νέα εταιρεία: «σε αναμονή» μέχρι να την εγκρίνει ο admin. Ο εργοδότης μπαίνει και τη
--     συμπληρώνει, αλλά δεν δημοσιεύει αγγελίες.
--   * Εταιρεία που υπάρχει ήδη (ίδιο ΑΦΜ): ο νέος εργοδότης κάνει αίτημα ένταξης, που το εγκρίνει
--     επίσης ο admin. Μέχρι τότε δεν βλέπει τίποτα της εταιρείας.
--   * Μία λίστα για τα δύο: APPROVAL_STATUS. Είναι δεμένη με enum, άρα ο admin δεν την αλλάζει.
--   * Ό,τι υπάρχει ήδη (εταιρείες και εργοδότες) είναι εγκεκριμένο, όπως κι ό,τι γράφεται χωρίς
--     approval_id (π.χ. από το IntelliJ): ο trigger βάζει APPR_APPROVED.

-- ---------------------------------------------------------------- η λίστα
INSERT INTO code_list (code, description, editable) VALUES
    ('APPROVAL_STATUS', 'Approval of a new company, or of an employer who joins an existing one', 0);

INSERT INTO code_list_values (cl_code, ucode, description, description_el, display_order) VALUES
    ('APPROVAL_STATUS', 'APPR_PENDING',  'Pending',  'Σε αναμονή',  10),
    ('APPROVAL_STATUS', 'APPR_APPROVED', 'Approved', 'Εγκρίθηκε',   20),
    ('APPROVAL_STATUS', 'APPR_REJECTED', 'Rejected', 'Απορρίφθηκε', 30);

-- ---------------------------------------------------------------- companies
ALTER TABLE companies
    ADD COLUMN approval_id BIGINT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: APPROVAL_STATUS (Approval of a new company, or of an employer who joins an existing one). Values: APPR_PENDING, APPR_APPROVED, APPR_REJECTED' AFTER logo_path;

UPDATE companies SET approval_id = (SELECT id FROM code_list_values WHERE ucode = 'APPR_APPROVED');

ALTER TABLE companies
    MODIFY COLUMN approval_id BIGINT NOT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: APPROVAL_STATUS (Approval of a new company, or of an employer who joins an existing one). Values: APPR_PENDING, APPR_APPROVED, APPR_REJECTED',
    ADD CONSTRAINT fk_companies_approval FOREIGN KEY (approval_id) REFERENCES code_list_values (id);

-- ---------------------------------------------------------------- recruiter_profiles
ALTER TABLE recruiter_profiles
    ADD COLUMN approval_id BIGINT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: APPROVAL_STATUS (Approval of a new company, or of an employer who joins an existing one). Values: APPR_PENDING, APPR_APPROVED, APPR_REJECTED' AFTER company_id;

UPDATE recruiter_profiles SET approval_id = (SELECT id FROM code_list_values WHERE ucode = 'APPR_APPROVED');

ALTER TABLE recruiter_profiles
    MODIFY COLUMN approval_id BIGINT NOT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: APPROVAL_STATUS (Approval of a new company, or of an employer who joins an existing one). Values: APPR_PENDING, APPR_APPROVED, APPR_REJECTED',
    ADD CONSTRAINT fk_recruiter_profiles_approval FOREIGN KEY (approval_id) REFERENCES code_list_values (id);

ALTER TABLE recruiter_profiles
    COMMENT = 'The company of each employer; approval_id says whether the employer may act for it yet';

-- ---------------------------------------------------------------- triggers (όπως στο V12 και στο V7, + η λίστα)
DROP TRIGGER bi_companies;
DROP TRIGGER bu_companies;
DROP TRIGGER bi_recruiter_profiles;
DROP TRIGGER bu_recruiter_profiles;

DELIMITER //

CREATE TRIGGER bi_companies BEFORE INSERT ON companies FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
    SET NEW.name       = REGEXP_REPLACE(TRIM(NEW.name), '[[:space:]]+', ' ');
    SET NEW.email      = LOWER(TRIM(NEW.email));
    IF NEW.city_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.city_id AND cl_code = 'CITY') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'companies.city_id: not a value of list CITY';
    END IF;
    SET NEW.approval_id = COALESCE(NEW.approval_id, (SELECT id FROM code_list_values WHERE ucode = 'APPR_APPROVED'));
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.approval_id AND cl_code = 'APPROVAL_STATUS') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'companies.approval_id: not a value of list APPROVAL_STATUS';
    END IF;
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
    SET NEW.name       = REGEXP_REPLACE(TRIM(NEW.name), '[[:space:]]+', ' ');
    SET NEW.email      = LOWER(TRIM(NEW.email));
    IF NEW.city_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.city_id AND cl_code = 'CITY') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'companies.city_id: not a value of list CITY';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.approval_id AND cl_code = 'APPROVAL_STATUS') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'companies.approval_id: not a value of list APPROVAL_STATUS';
    END IF;
END//

CREATE TRIGGER bi_recruiter_profiles BEFORE INSERT ON recruiter_profiles FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
    SET NEW.approval_id = COALESCE(NEW.approval_id, (SELECT id FROM code_list_values WHERE ucode = 'APPR_APPROVED'));
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.approval_id AND cl_code = 'APPROVAL_STATUS') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'recruiter_profiles.approval_id: not a value of list APPROVAL_STATUS';
    END IF;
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
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.approval_id AND cl_code = 'APPROVAL_STATUS') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'recruiter_profiles.approval_id: not a value of list APPROVAL_STATUS';
    END IF;
END//

DELIMITER ;
