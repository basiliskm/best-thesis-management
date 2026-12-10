-- V12__editable_code_lists_and_city.sql
-- Ο admin επεξεργάζεται τις λίστες από την οθόνη (αίτημα χρήστη 10/12):
--
--   * code_list.editable: ποιες λίστες αλλάζει ο admin. Οι υπόλοιπες είναι δεμένες με enum της
--     Java (ρόλοι, καταστάσεις, τρόπος εργασίας…): μια νέα τιμή εκεί δεν θα σήμαινε τίποτα για
--     τον κώδικα, και μια απενεργοποίηση θα έσπαγε τη ροή. Αυτές φαίνονται, αλλά δεν αλλάζουν.
--   * code_list_values.description_el: το ελληνικό όνομα, ώστε ο admin να γράφει και τις δύο
--     γλώσσες. Ως τώρα τα ελληνικά ήταν μόνο στις μεταφράσεις του frontend.
--   * Η λίστα CITY, και η πόλη της εταιρείας γίνεται τιμή της (city_id) αντί για ελεύθερο κείμενο.
--
-- Διαγραφή τιμής: μόνο όταν καμία εγγραφή δεν τη χρησιμοποιεί (το ελέγχει η εφαρμογή, και τα FK
-- της βάσης την αρνούνται ούτως ή άλλως). Τιμή σε χρήση μόνο απενεργοποιείται (active = 0).

-- ---------------------------------------------------------------- code_list
ALTER TABLE code_list
    ADD COLUMN editable TINYINT(1) NOT NULL DEFAULT 0 COMMENT 'The admin may add, rename, reorder, deactivate and delete its values; 0 = the code depends on every value (1: YES, 0: NO)' AFTER description;

-- ---------------------------------------------------------------- code_list_values
ALTER TABLE code_list_values
    MODIFY COLUMN description VARCHAR(200) NOT NULL COMMENT 'English label; also shown in Greek when description_el is empty',
    ADD COLUMN description_el VARCHAR(200) NULL COMMENT 'Greek label; empty = the English description is shown' AFTER description;

-- Τα ελληνικά που ως τώρα ήταν στο frontend (messages.el.ts, codeList.EMP_*).
UPDATE code_list_values SET description_el = 'Πλήρης απασχόληση'      WHERE ucode = 'EMP_FULL_TIME';
UPDATE code_list_values SET description_el = 'Μερική απασχόληση'      WHERE ucode = 'EMP_PART_TIME';
UPDATE code_list_values SET description_el = 'Εξωτερικός συνεργάτης'  WHERE ucode = 'EMP_CONTRACTOR';
UPDATE code_list_values SET description_el = 'Ελεύθερος επαγγελματίας' WHERE ucode = 'EMP_FREELANCER';
UPDATE code_list_values SET description_el = 'Αναζητώ εργασία'        WHERE ucode = 'EMP_UNEMPLOYED';
UPDATE code_list_values SET description_el = 'Φοιτητής / φοιτήτρια'   WHERE ucode = 'EMP_STUDENT';

-- ---------------------------------------------------------------- η λίστα CITY
INSERT INTO code_list (code, description, editable) VALUES
    ('CITY', 'Cities of the head offices of the companies', 1);

INSERT INTO code_list_values (cl_code, ucode, description, description_el, display_order) VALUES
    ('CITY', 'CITY_ATHENS',       'Athens',       'Αθήνα',       10),
    ('CITY', 'CITY_THESSALONIKI', 'Thessaloniki', 'Θεσσαλονίκη', 20),
    ('CITY', 'CITY_PATRAS',       'Patras',       'Πάτρα',       30),
    ('CITY', 'CITY_HERAKLION',    'Heraklion',    'Ηράκλειο',    40),
    ('CITY', 'CITY_LARISSA',      'Larissa',      'Λάρισα',      50),
    ('CITY', 'CITY_IOANNINA',     'Ioannina',     'Ιωάννινα',    60);

-- Οι λίστες που αλλάζει ο admin: όσες δεν είναι δεμένες με enum.
UPDATE code_list SET editable = 1 WHERE code IN ('JOB_CATEGORY', 'EMPLOYMENT_STATUS', 'CITY');

-- ---------------------------------------------------------------- companies.city → city_id
ALTER TABLE companies
    ADD COLUMN city_id BIGINT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: CITY (Cities of the head offices of the companies). Values: CITY_ATHENS, CITY_THESSALONIKI, CITY_PATRAS, ... (the admin adds more)' AFTER address,
    ADD CONSTRAINT fk_companies_city FOREIGN KEY (city_id) REFERENCES code_list_values (id);

-- Το V11 μόλις έφτιαξε τη στήλη και καμία οθόνη δεν τη γράφει ακόμη· ό,τι υπάρχει πάντως
-- (ίδιο όνομα, ελληνικό ή αγγλικό) περνά στη λίστα πριν σβηστεί η στήλη.
UPDATE companies c
JOIN code_list_values v ON v.cl_code = 'CITY' AND (v.description = TRIM(c.city) OR v.description_el = TRIM(c.city))
SET c.city_id = v.id
WHERE c.city IS NOT NULL;

ALTER TABLE companies DROP COLUMN city;

-- ---------------------------------------------------------------- triggers του companies (όπως στο V11, + η λίστα CITY)
DROP TRIGGER bi_companies;
DROP TRIGGER bu_companies;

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
END//

DELIMITER ;
