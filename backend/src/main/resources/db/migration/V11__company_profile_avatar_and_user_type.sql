-- V11__company_profile_avatar_and_user_type.sql
-- Φάση 1 της επέκτασης «λογαριασμοί, εταιρείες, admin» (σχέδιο εγκεκριμένο από τον χρήστη 10/12):
--
--   * Τύπος χρήστη = ο ρόλος που υπάρχει ήδη στο user_roles: ROLE_CANDIDATE (υποψήφιος) ή
--     ROLE_RECRUITER (εργοδότης). Νέα στήλη δεν χρειάζεται, ούτε μεταφορά δεδομένων: κάθε
--     υπάρχων χρήστης κρατά τον ρόλο του.
--   * Ο admin είναι δικαίωμα, όχι τύπος: μία ΕΠΙΠΛΕΟΝ γραμμή ROLE_ADMIN. Ο trigger εδώ
--     εγγυάται ότι κανείς δεν είναι και υποψήφιος και εργοδότης.
--   * Η εταιρεία του εργοδότη μένει στο recruiter_profiles (company_id NOT NULL)· ο υποψήφιος
--     απλώς δεν έχει γραμμή εκεί.
--   * Νέα στοιχεία στην εταιρεία (ΑΦΜ, επικοινωνία, έδρα, λογότυπο) και εικόνα προφίλ στον χρήστη.

-- ---------------------------------------------------------------- companies
-- Όλα κενά: οι εταιρείες που υπάρχουν δεν τα έχουν. Το ΑΦΜ το ζητά η εφαρμογή σε κάθε ΝΕΑ
-- εταιρεία· η MySQL δέχεται πολλά NULL σε UNIQUE, οπότε οι παλιές δεν συγκρούονται.
ALTER TABLE companies
    ADD COLUMN vat_number CHAR(9)      NULL COMMENT 'Greek tax number (AFM), 9 digits, unique; required for new companies, empty for those added before it existed' AFTER name,
    ADD COLUMN email      VARCHAR(150) NULL COMMENT 'Contact email of the company, stored in lower case' AFTER website,
    ADD COLUMN phone      VARCHAR(30)  NULL COMMENT 'Contact phone, as typed' AFTER email,
    ADD COLUMN address    VARCHAR(255) NULL COMMENT 'Street address of the head office' AFTER phone,
    ADD COLUMN city       VARCHAR(100) NULL COMMENT 'City of the head office' AFTER address,
    ADD COLUMN logo_path  VARCHAR(255) NULL COMMENT 'Logo image, relative to the upload folder; empty = the initial letter is shown' AFTER city,
    ADD CONSTRAINT uk_companies_vat UNIQUE (vat_number),
    ADD CONSTRAINT ck_companies_vat CHECK (vat_number REGEXP '^[0-9]{9}$');

-- Το όνομα ήταν ήδη μοναδικό χωρίς διάκριση πεζών-κεφαλαίων και τόνων (collation ..._ai_ci):
-- «Skroutz» = «SKROUTZ». Το σχόλιο το λέει πλέον ρητά· ο trigger κόβει και τα περιττά κενά.
ALTER TABLE companies
    MODIFY COLUMN name VARCHAR(150) NOT NULL COMMENT 'Company name, unique ignoring case, accents and extra spaces; shown on postings and on the home page planets';

-- ---------------------------------------------------------------- user_details
ALTER TABLE user_details
    ADD COLUMN avatar_path VARCHAR(255) NULL COMMENT 'Profile picture, relative to the upload folder; empty = the initials are shown' AFTER employment_status_id;

-- ---------------------------------------------------------------- user_roles
ALTER TABLE user_roles
    COMMENT = 'Roles of each user: exactly one type (ROLE_CANDIDATE or ROLE_RECRUITER = employer) and, for administrators, ROLE_ADMIN as well; an administrator without a type has ROLE_ADMIN alone';

-- ---------------------------------------------------------------- triggers
DROP TRIGGER bi_companies;
DROP TRIGGER bu_companies;
DROP TRIGGER bi_user_roles;
DROP TRIGGER bu_user_roles;

DELIMITER //

-- «  Skroutz   S.A. » = «Skroutz S.A.»: τα κενά δεν φτιάχνουν δεύτερη εταιρεία.
CREATE TRIGGER bi_companies BEFORE INSERT ON companies FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
    SET NEW.name       = REGEXP_REPLACE(TRIM(NEW.name), '[[:space:]]+', ' ');
    SET NEW.email      = LOWER(TRIM(NEW.email));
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
END//

-- Ένας τύπος ανά χρήστη: δεύτερος ROLE_CANDIDATE / ROLE_RECRUITER δεν μπαίνει. Το ROLE_ADMIN
-- μπαίνει δίπλα σε οποιονδήποτε τύπο (το UNIQUE (user_id, role_id) κόβει τον διπλό admin).
CREATE TRIGGER bi_user_roles BEFORE INSERT ON user_roles FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.role_id AND cl_code = 'APP_ROLES') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_roles.role_id: not a value of list APP_ROLES';
    END IF;
    IF EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.role_id AND ucode IN ('ROLE_CANDIDATE', 'ROLE_RECRUITER'))
       AND EXISTS (SELECT 1 FROM user_roles r JOIN code_list_values v ON v.id = r.role_id
                   WHERE r.user_id = NEW.user_id AND v.ucode IN ('ROLE_CANDIDATE', 'ROLE_RECRUITER')) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_roles: a user is either a candidate or an employer, not both';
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
    IF EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.role_id AND ucode IN ('ROLE_CANDIDATE', 'ROLE_RECRUITER'))
       AND EXISTS (SELECT 1 FROM user_roles r JOIN code_list_values v ON v.id = r.role_id
                   WHERE r.user_id = NEW.user_id AND r.id <> NEW.id AND v.ucode IN ('ROLE_CANDIDATE', 'ROLE_RECRUITER')) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_roles: a user is either a candidate or an employer, not both';
    END IF;
END//

DELIMITER ;
