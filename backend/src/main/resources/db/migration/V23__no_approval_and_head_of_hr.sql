-- V23__no_approval_and_head_of_hr.sql
-- Η έγκριση από τον admin καταργείται (απόφαση χρήστη 11/12): ό,τι γράφεται είναι ενεργό αμέσως.
--
--   * Ο εργοδότης γράφει την εταιρεία του μία φορά. Ίδιο ΑΦΜ ξανά: η εγγραφή σταματά, και ο νέος
--     recruiter ζητά λογαριασμό από τον Head of HR της εταιρείας.
--   * Head of HR = recruiter με is_hr = 1. Φτιάχνει recruiters της εταιρείας του και δίνει ή παίρνει
--     το is_hr· κάθε εταιρεία κρατά τουλάχιστον έναν ενεργό.
--   * Ό,τι περίμενε έγκριση γίνεται ενεργό· ό,τι είχε απορριφθεί κλείνει (ο λογαριασμός ανενεργός).
--   * Ο πρώτος recruiter κάθε εταιρείας (μικρότερο id) γίνεται Head of HR.

-- ---------------------------------------------------------------- εκκρεμή → ενεργά, απορριφθέντα → ανενεργά
UPDATE user_details d
JOIN recruiter_profiles rp ON rp.user_id = d.user_id
JOIN companies c ON c.id = rp.company_id
SET d.active_id = (SELECT id FROM code_list_values WHERE ucode = 'ACC_INACTIVE')
WHERE rp.approval_id = (SELECT id FROM code_list_values WHERE ucode = 'APPR_REJECTED')
   OR c.approval_id  = (SELECT id FROM code_list_values WHERE ucode = 'APPR_REJECTED');

-- ---------------------------------------------------------------- triggers χωρίς τη λίστα (πρώτα, για να μη σκάσει το DROP της)
DROP TRIGGER bi_companies;
DROP TRIGGER bu_companies;
DROP TRIGGER bi_recruiter_profiles;
DROP TRIGGER bu_recruiter_profiles;

-- ---------------------------------------------------------------- οι στήλες και η λίστα
ALTER TABLE companies
    DROP FOREIGN KEY fk_companies_approval,
    DROP COLUMN approval_id;

ALTER TABLE recruiter_profiles
    DROP FOREIGN KEY fk_recruiter_profiles_approval,
    DROP COLUMN approval_id,
    ADD COLUMN is_hr TINYINT(1) NOT NULL DEFAULT 0 COMMENT 'Head of HR: creates the recruiters of the company and gives or takes this right (1: YES, 0: NO)' AFTER company_id,
    COMMENT = 'The company of each employer; is_hr marks the Head of HR';

DELETE FROM code_list_values WHERE cl_code = 'APPROVAL_STATUS';
DELETE FROM code_list WHERE code = 'APPROVAL_STATUS';

UPDATE recruiter_profiles rp
JOIN (SELECT MIN(id) AS id FROM recruiter_profiles GROUP BY company_id) first_one ON first_one.id = rp.id
SET rp.is_hr = 1;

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
    IF NEW.size_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.size_id AND cl_code = 'COMPANY_SIZE') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'companies.size_id: not a value of list COMPANY_SIZE';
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
    IF NEW.size_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.size_id AND cl_code = 'COMPANY_SIZE') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'companies.size_id: not a value of list COMPANY_SIZE';
    END IF;
END//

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

DELIMITER ;
