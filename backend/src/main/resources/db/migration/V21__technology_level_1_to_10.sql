-- V21__technology_level_1_to_10.sql
-- Από τον έλεγχο του V20 στην οθόνη (απόφαση χρήστη 11/12):
--   * Το επίπεδο σε μια τεχνολογία γίνεται βαθμός 1 έως 10, αντί για Junior / Mid / Senior.
--     Αριθμός και όχι λίστα: η σύγκριση «τουλάχιστον» γίνεται κατευθείαν, και το εύρος το φυλά ένα CHECK.
--     Τα υπάρχοντα περνούν ως Junior -> 3, Mid -> 6, Senior -> 9. Η λίστα SKILL_LEVEL φεύγει.
--   * Νέα τεχνολογία Oracle APEX, στα Εργαλεία & cloud.

-- Οι triggers ελέγχουν τις παλιές στήλες. Φεύγουν πρώτα, ώστε η μεταφορά να μην αγγίξει και τα updated / updated_by.
DROP TRIGGER bi_user_technologies;
DROP TRIGGER bu_user_technologies;
DROP TRIGGER bi_job_posting_technologies;
DROP TRIGGER bu_job_posting_technologies;

-- ---------------------------------------------------------------- user_technologies
ALTER TABLE user_technologies
    ADD COLUMN level INT NULL COMMENT 'How well the candidate knows the technology, from 1 to 10' AFTER technology_id;

UPDATE user_technologies t
JOIN code_list_values l ON l.id = t.level_id
SET t.level = CASE l.ucode WHEN 'LVL_JUNIOR' THEN 3 WHEN 'LVL_MID' THEN 6 ELSE 9 END;

ALTER TABLE user_technologies
    MODIFY COLUMN level INT NOT NULL COMMENT 'How well the candidate knows the technology, from 1 to 10',
    DROP FOREIGN KEY fk_user_technologies_level,
    DROP COLUMN level_id,
    ADD CONSTRAINT ck_user_technologies_level CHECK (level BETWEEN 1 AND 10),
    COMMENT = 'Technologies each candidate knows, up to 20, each with a level from 1 to 10';

-- ---------------------------------------------------------------- job_posting_technologies
ALTER TABLE job_posting_technologies
    ADD COLUMN min_level INT NULL COMMENT 'The lowest level, from 1 to 10, the posting asks for; empty = any level' AFTER technology_id;

UPDATE job_posting_technologies t
JOIN code_list_values l ON l.id = t.min_level_id
SET t.min_level = CASE l.ucode WHEN 'LVL_JUNIOR' THEN 3 WHEN 'LVL_MID' THEN 6 ELSE 9 END;

ALTER TABLE job_posting_technologies
    DROP FOREIGN KEY fk_job_posting_technologies_min_level,
    DROP COLUMN min_level_id,
    ADD CONSTRAINT ck_job_posting_technologies_min_level CHECK (min_level BETWEEN 1 AND 10),
    COMMENT = 'Technologies each job posting asks for, up to 10, each with an optional lowest level from 1 to 10; the catalogue filters by them';

-- ---------------------------------------------------------------- η λίστα SKILL_LEVEL
DELETE FROM code_list_values WHERE cl_code = 'SKILL_LEVEL';
DELETE FROM code_list WHERE code = 'SKILL_LEVEL';

-- ---------------------------------------------------------------- Oracle APEX
INSERT INTO code_list_values (cl_code, ucode, description, description_el, parent_id, display_order)
SELECT 'TECHNOLOGY', 'TECH_ORACLE_APEX', 'Oracle APEX', 'Oracle APEX', g.id, 600
FROM code_list_values g
WHERE g.ucode = 'TG_TOOL';

-- ---------------------------------------------------------------- οι triggers, χωρίς τη λίστα
DELIMITER //

CREATE TRIGGER bi_user_technologies BEFORE INSERT ON user_technologies FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.technology_id AND cl_code = 'TECHNOLOGY') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_technologies.technology_id: not a value of list TECHNOLOGY';
    END IF;
    IF (SELECT COUNT(*) FROM user_technologies WHERE user_id = NEW.user_id) >= 20 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_technologies: a candidate has at most 20 technologies';
    END IF;
END//

CREATE TRIGGER bu_user_technologies BEFORE UPDATE ON user_technologies FOR EACH ROW
BEGIN
    SET NEW.created = OLD.created;
    SET NEW.created_by = OLD.created_by;
    IF NEW.updated <=> OLD.updated THEN
        SET NEW.updated = UTC_TIMESTAMP(6);
        IF NEW.updated_by <=> OLD.updated_by THEN SET NEW.updated_by = 0; END IF;
    END IF;
    SET NEW.updated_by = COALESCE(NEW.updated_by, 0);
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.technology_id AND cl_code = 'TECHNOLOGY') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_technologies.technology_id: not a value of list TECHNOLOGY';
    END IF;
END//

CREATE TRIGGER bi_job_posting_technologies BEFORE INSERT ON job_posting_technologies FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.technology_id AND cl_code = 'TECHNOLOGY') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'job_posting_technologies.technology_id: not a value of list TECHNOLOGY';
    END IF;
    IF (SELECT COUNT(*) FROM job_posting_technologies WHERE posting_id = NEW.posting_id) >= 10 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'job_posting_technologies: a job posting asks for at most 10 technologies';
    END IF;
END//

CREATE TRIGGER bu_job_posting_technologies BEFORE UPDATE ON job_posting_technologies FOR EACH ROW
BEGIN
    SET NEW.created = OLD.created;
    SET NEW.created_by = OLD.created_by;
    IF NEW.updated <=> OLD.updated THEN
        SET NEW.updated = UTC_TIMESTAMP(6);
        IF NEW.updated_by <=> OLD.updated_by THEN SET NEW.updated_by = 0; END IF;
    END IF;
    SET NEW.updated_by = COALESCE(NEW.updated_by, 0);
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.technology_id AND cl_code = 'TECHNOLOGY') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'job_posting_technologies.technology_id: not a value of list TECHNOLOGY';
    END IF;
END//

DELIMITER ;
