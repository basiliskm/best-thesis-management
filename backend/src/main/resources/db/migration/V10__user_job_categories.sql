-- V10__user_job_categories.sql
-- Ο υποψήφιος δηλώνει 1 έως 3 ειδικότητες (απόφαση χρήστη 10/12), όχι μία. Αντί για τη στήλη
-- user_details.job_category_id, ένας πίνακας με μία γραμμή ανά ειδικότητα, όπως οι ρόλοι στο user_roles.
--
-- Η σημερινή ειδικότητα κάθε χρήστη ΜΕΤΑΦΕΡΕΤΑΙ στον νέο πίνακα, και μετά η στήλη φεύγει:
-- μία πηγή αλήθειας. Το «τουλάχιστον μία» το ελέγχει η εφαρμογή (ισχύει μόνο για υποψηφίους)·
-- το «το πολύ τρεις» και η σωστή λίστα τα ελέγχει και ο trigger.

-- ---------------------------------------------------------------- ο πίνακας
CREATE TABLE user_job_categories (
    id              BIGINT      NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    user_id         BIGINT      NOT NULL COMMENT 'FK -> USERS. The candidate who has the specialisation',
    job_category_id BIGINT      NOT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: JOB_CATEGORY (Job categories: the developer specialisations). Values: CAT_BACKEND, CAT_FRONTEND, CAT_FULL_STACK, ... (the admin adds more)',
    created         DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was created (UTC)',
    created_by      BIGINT      NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who created the row; 0 = system',
    updated         DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was last changed (UTC)',
    updated_by      BIGINT      NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who last changed the row; 0 = system',
    CONSTRAINT pk_user_job_categories PRIMARY KEY (id),
    CONSTRAINT uk_user_job_categories_user_category UNIQUE (user_id, job_category_id),
    CONSTRAINT fk_user_job_categories_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_user_job_categories_category FOREIGN KEY (job_category_id) REFERENCES code_list_values (id),
    CONSTRAINT fk_user_job_categories_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    CONSTRAINT fk_user_job_categories_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='Specialisations of each candidate, 1 to 3; the same list as the categories of the job postings';

-- ---------------------------------------------------------------- μεταφορά
-- Με τα audit στοιχεία της γραμμής του user_details: η ειδικότητα δηλώθηκε τότε, όχι τώρα.
INSERT INTO user_job_categories (user_id, job_category_id, created, created_by, updated, updated_by)
SELECT user_id, job_category_id, created, created_by, updated, updated_by
FROM user_details
WHERE job_category_id IS NOT NULL;

-- ---------------------------------------------------------------- η παλιά στήλη
-- Οι triggers του user_details (V7) ελέγχουν τη στήλη: πρώτα ξαναφτιάχνονται χωρίς αυτήν.
DROP TRIGGER bi_user_details;
DROP TRIGGER bu_user_details;

ALTER TABLE user_details
    DROP FOREIGN KEY fk_user_details_job_category,
    DROP COLUMN job_category_id;

-- ---------------------------------------------------------------- triggers (όπως στο V7)
DELIMITER //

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
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.active_id AND cl_code = 'ACTIVE_STATUS') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_details.active_id: not a value of list ACTIVE_STATUS';
    END IF;
END//

CREATE TRIGGER bi_user_job_categories BEFORE INSERT ON user_job_categories FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.job_category_id AND cl_code = 'JOB_CATEGORY') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_job_categories.job_category_id: not a value of list JOB_CATEGORY';
    END IF;
    IF (SELECT COUNT(*) FROM user_job_categories WHERE user_id = NEW.user_id) >= 3 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_job_categories: a candidate has at most 3 specialisations';
    END IF;
END//

CREATE TRIGGER bu_user_job_categories BEFORE UPDATE ON user_job_categories FOR EACH ROW
BEGIN
    SET NEW.created = OLD.created;
    SET NEW.created_by = OLD.created_by;
    IF NEW.updated <=> OLD.updated THEN
        SET NEW.updated = UTC_TIMESTAMP(6);
        IF NEW.updated_by <=> OLD.updated_by THEN SET NEW.updated_by = 0; END IF;
    END IF;
    SET NEW.updated_by = COALESCE(NEW.updated_by, 0);
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.job_category_id AND cl_code = 'JOB_CATEGORY') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_job_categories.job_category_id: not a value of list JOB_CATEGORY';
    END IF;
END//

DELIMITER ;
