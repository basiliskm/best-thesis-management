-- V5__lists_in_existing_tables.sql
-- Κανένα πεδίο λίστας δεν μένει κείμενο με CHECK: γίνεται id προς code_list_values
-- (docs/02-identity-and-audit.md). Ο κώδικας κρατά τα enums του (οι κανόνες των σταδίων ζουν
-- εκεί)· η μετατροπή enum <-> id γίνεται με το ucode, που είναι <πρόθεμα> + όνομα του enum.
--
--   job_postings.work_mode        -> work_mode_id        (WORK_MODE,          WM_...)
--   job_postings.employment_type  -> employment_type_id  (EMPLOYMENT_TYPE,    ET_...)
--   job_postings.status           -> status_id           (JOB_STATUS,         JOB_...)
--   job_postings.category_id      -> δείχνει πλέον στη λίστα JOB_CATEGORY (CAT_...)
--   applications.status           -> status_id           (APPLICATION_STATUS, APPL_...)
--   application_status_changes.from_status / to_status -> from_status_id / to_status_id
--
-- Ο πίνακας categories γίνεται η λίστα JOB_CATEGORY και σβήνεται.

-- ================================================================ categories -> JOB_CATEGORY
-- ucode από το όνομα: «Data & AI» -> CAT_DATA_AI. Κενό (π.χ. ελληνικό όνομα) ή διπλό -> CAT_<id>.
CREATE TABLE tmp_category_map (
    old_id        BIGINT       NOT NULL PRIMARY KEY,
    ucode         VARCHAR(50)  NOT NULL,
    name          VARCHAR(100) NOT NULL,
    display_order INT          NOT NULL,
    new_id        BIGINT       NULL
);
INSERT INTO tmp_category_map (old_id, ucode, name, display_order)
SELECT id,
       LEFT(CONCAT('CAT_', TRIM(BOTH '_' FROM REGEXP_REPLACE(UPPER(name), '[^A-Z0-9]+', '_'))), 50),
       name,
       ROW_NUMBER() OVER (ORDER BY id) * 10
FROM categories;

UPDATE tmp_category_map SET ucode = CONCAT('CAT_', old_id) WHERE ucode = 'CAT_';

CREATE TABLE tmp_category_dup AS
SELECT ucode FROM tmp_category_map GROUP BY ucode HAVING COUNT(*) > 1;
UPDATE tmp_category_map SET ucode = CONCAT('CAT_', old_id)
WHERE ucode IN (SELECT ucode FROM tmp_category_dup);

INSERT INTO code_list_values (cl_code, ucode, description, display_order)
SELECT 'JOB_CATEGORY', ucode, name, display_order FROM tmp_category_map;

UPDATE tmp_category_map m
JOIN code_list_values v ON v.ucode = m.ucode
SET m.new_id = v.id;

-- ================================================================ job_postings
ALTER TABLE job_postings
    ADD COLUMN work_mode_id       BIGINT NULL AFTER work_mode,
    ADD COLUMN employment_type_id BIGINT NULL AFTER employment_type,
    ADD COLUMN status_id          BIGINT NULL AFTER status,
    DROP FOREIGN KEY fk_job_postings_category;

UPDATE job_postings j JOIN code_list_values v ON v.ucode = CONCAT('WM_', j.work_mode)        SET j.work_mode_id = v.id;
UPDATE job_postings j JOIN code_list_values v ON v.ucode = CONCAT('ET_', j.employment_type)  SET j.employment_type_id = v.id;
UPDATE job_postings j JOIN code_list_values v ON v.ucode = CONCAT('JOB_', j.status)          SET j.status_id = v.id;
UPDATE job_postings j JOIN tmp_category_map m ON m.old_id = j.category_id                    SET j.category_id = m.new_id;

-- Αν μια τιμή δεν βρήκε id, το NOT NULL σταματά εδώ το migration αντί να χαθεί σιωπηλά.
-- Τα νέα indexes μπαίνουν στην ίδια εντολή που σβήνει τα παλιά: η MySQL κρατά πάντα ένα index
-- για τα FK των company_id / category_id.
ALTER TABLE job_postings
    MODIFY COLUMN work_mode_id       BIGINT NOT NULL,
    MODIFY COLUMN employment_type_id BIGINT NOT NULL,
    MODIFY COLUMN status_id          BIGINT NOT NULL,
    ADD CONSTRAINT fk_job_postings_category        FOREIGN KEY (category_id)        REFERENCES code_list_values (id),
    ADD CONSTRAINT fk_job_postings_work_mode       FOREIGN KEY (work_mode_id)       REFERENCES code_list_values (id),
    ADD CONSTRAINT fk_job_postings_employment_type FOREIGN KEY (employment_type_id) REFERENCES code_list_values (id),
    ADD CONSTRAINT fk_job_postings_status          FOREIGN KEY (status_id)          REFERENCES code_list_values (id),
    -- ο κατάλογος ψάχνεται πάντα ανά κατάσταση και κατηγορία· ο recruiter ανά εταιρεία
    ADD INDEX idx_job_postings_status_category_v2 (status_id, category_id),
    ADD INDEX idx_job_postings_company_status_v2 (company_id, status_id),
    DROP INDEX idx_job_postings_status_category,
    DROP INDEX idx_job_postings_company_status,
    DROP CHECK ck_job_postings_work_mode,
    DROP CHECK ck_job_postings_employment_type,
    DROP CHECK ck_job_postings_status,
    DROP COLUMN work_mode,
    DROP COLUMN employment_type,
    DROP COLUMN status;

ALTER TABLE job_postings
    RENAME INDEX idx_job_postings_status_category_v2 TO idx_job_postings_status_category,
    RENAME INDEX idx_job_postings_company_status_v2 TO idx_job_postings_company_status;

DROP TABLE categories;
DROP TABLE tmp_category_dup;
DROP TABLE tmp_category_map;

-- ================================================================ applications
ALTER TABLE applications ADD COLUMN status_id BIGINT NULL AFTER status;

UPDATE applications a JOIN code_list_values v ON v.ucode = CONCAT('APPL_', a.status) SET a.status_id = v.id;

ALTER TABLE applications
    MODIFY COLUMN status_id BIGINT NOT NULL,
    ADD CONSTRAINT fk_applications_status FOREIGN KEY (status_id) REFERENCES code_list_values (id),
    -- προσλήψεις και ανοιχτές προτάσεις ανά αγγελία / pipeline / «οι αιτήσεις μου»
    ADD INDEX idx_applications_posting_status_v2 (posting_id, status_id),
    ADD INDEX idx_applications_candidate_status_v2 (candidate_id, status_id),
    DROP INDEX idx_applications_posting_status,
    DROP INDEX idx_applications_candidate_status,
    DROP CHECK ck_applications_status,
    DROP COLUMN status;

ALTER TABLE applications
    RENAME INDEX idx_applications_posting_status_v2 TO idx_applications_posting_status,
    RENAME INDEX idx_applications_candidate_status_v2 TO idx_applications_candidate_status;

-- ================================================================ application_status_changes
ALTER TABLE application_status_changes
    ADD COLUMN from_status_id BIGINT NULL AFTER from_status,
    ADD COLUMN to_status_id   BIGINT NULL AFTER to_status;

UPDATE application_status_changes c JOIN code_list_values v ON v.ucode = CONCAT('APPL_', c.from_status) SET c.from_status_id = v.id;
UPDATE application_status_changes c JOIN code_list_values v ON v.ucode = CONCAT('APPL_', c.to_status)   SET c.to_status_id = v.id;

-- Το from_status_id μένει κενό μόνο στην πρώτη γραμμή (η υποβολή), όπως και πριν.
ALTER TABLE application_status_changes
    MODIFY COLUMN to_status_id BIGINT NOT NULL,
    ADD CONSTRAINT fk_application_status_changes_from_status FOREIGN KEY (from_status_id) REFERENCES code_list_values (id),
    ADD CONSTRAINT fk_application_status_changes_to_status   FOREIGN KEY (to_status_id)   REFERENCES code_list_values (id),
    DROP COLUMN from_status,
    DROP COLUMN to_status;
