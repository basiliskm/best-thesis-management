-- V6__audit_columns.sql
-- Κάθε πίνακας έχει created / created_by / updated / updated_by, με FK προς users
-- (docs/02-identity-and-audit.md §2). Τα γεμίζει το AbstractEntity του backend, και οι triggers
-- του V7 όταν η εγγραφή γίνεται από έξω.
--
-- Τα created_at / updated_at γίνονται created / updated, με ακρίβεια μικροδευτερολέπτου: ο trigger
-- του UPDATE ξεχωρίζει μια εγγραφή του backend από μια εγγραφή «από έξω» ακριβώς επειδή το
-- backend αλλάζει πάντα το updated.
--
-- Για τις υπάρχουσες γραμμές, το created_by παίρνει τον χρήστη που ήδη γράφει ο πίνακας, όπου
-- υπάρχει (ο recruiter της αγγελίας, ο υποψήφιος της αίτησης...)· αλλιώς τον system (0).
-- Το updated_by παίρνει τον system: δεν ξέρουμε ποιος έκανε την τελευταία αλλαγή.

-- ---------------------------------------------------------------- πίνακες με created_at / updated_at
ALTER TABLE companies
    CHANGE COLUMN created_at created DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was created (UTC)',
    ADD COLUMN created_by BIGINT NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who created the row; 0 = system' AFTER created,
    CHANGE COLUMN updated_at updated DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was last changed (UTC)' AFTER created_by,
    ADD COLUMN updated_by BIGINT NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who last changed the row; 0 = system' AFTER updated;

ALTER TABLE recruiter_profiles
    CHANGE COLUMN created_at created DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was created (UTC)',
    ADD COLUMN created_by BIGINT NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who created the row; 0 = system' AFTER created,
    CHANGE COLUMN updated_at updated DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was last changed (UTC)' AFTER created_by,
    ADD COLUMN updated_by BIGINT NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who last changed the row; 0 = system' AFTER updated;

-- Το created_by_id (ο συντάκτης, στοιχείο του domain) γίνεται author_id, για να μη μπερδεύεται
-- με το created_by του audit που μπαίνει δίπλα του.
ALTER TABLE job_postings
    DROP FOREIGN KEY fk_job_postings_created_by;
ALTER TABLE job_postings
    RENAME COLUMN created_by_id TO author_id,
    RENAME INDEX fk_job_postings_created_by TO fk_job_postings_author,
    ADD CONSTRAINT fk_job_postings_author FOREIGN KEY (author_id) REFERENCES users (id),
    CHANGE COLUMN created_at created DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was created (UTC)',
    ADD COLUMN created_by BIGINT NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who created the row; 0 = system' AFTER created,
    CHANGE COLUMN updated_at updated DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was last changed (UTC)' AFTER created_by,
    ADD COLUMN updated_by BIGINT NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who last changed the row; 0 = system' AFTER updated;
UPDATE job_postings SET created_by = author_id;

ALTER TABLE applications
    CHANGE COLUMN created_at created DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was created (UTC)',
    ADD COLUMN created_by BIGINT NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who created the row; 0 = system' AFTER created,
    CHANGE COLUMN updated_at updated DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was last changed (UTC)' AFTER created_by,
    ADD COLUMN updated_by BIGINT NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who last changed the row; 0 = system' AFTER updated;
UPDATE applications SET created_by = candidate_id;

-- ---------------------------------------------------------------- πίνακες χωρίς audit μέχρι τώρα
ALTER TABLE application_status_changes
    ADD COLUMN created    DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was created (UTC)',
    ADD COLUMN created_by BIGINT      NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who created the row; 0 = system',
    ADD COLUMN updated    DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was last changed (UTC)',
    ADD COLUMN updated_by BIGINT      NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who last changed the row; 0 = system';
-- η γραμμή ιστορικού δεν αλλάζει ποτέ μετά τη δημιουργία της, άρα created = updated = changed_at
UPDATE application_status_changes
SET created = changed_at, updated = changed_at, created_by = COALESCE(changed_by_id, 0);

ALTER TABLE interviews
    ADD COLUMN created    DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was created (UTC)',
    ADD COLUMN created_by BIGINT      NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who created the row; 0 = system',
    ADD COLUMN updated    DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was last changed (UTC)',
    ADD COLUMN updated_by BIGINT      NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who last changed the row; 0 = system';
-- η στιγμή που κλείστηκε ο γύρος δεν κρατιόταν· μένει η ώρα του migration
UPDATE interviews SET created_by = scheduled_by_id;

-- ---------------------------------------------------------------- τα FK του audit, σε όλους τους πίνακες
-- Κάθε FK φτιάχνει και το index του (με το όνομα του constraint).
ALTER TABLE code_list
    ADD CONSTRAINT fk_code_list_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    ADD CONSTRAINT fk_code_list_updated_by FOREIGN KEY (updated_by) REFERENCES users (id);
ALTER TABLE code_list_values
    ADD CONSTRAINT fk_code_list_values_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    ADD CONSTRAINT fk_code_list_values_updated_by FOREIGN KEY (updated_by) REFERENCES users (id);
ALTER TABLE users
    ADD CONSTRAINT fk_users_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    ADD CONSTRAINT fk_users_updated_by FOREIGN KEY (updated_by) REFERENCES users (id);
ALTER TABLE user_details
    ADD CONSTRAINT fk_user_details_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    ADD CONSTRAINT fk_user_details_updated_by FOREIGN KEY (updated_by) REFERENCES users (id);
ALTER TABLE user_credentials
    ADD CONSTRAINT fk_user_credentials_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    ADD CONSTRAINT fk_user_credentials_updated_by FOREIGN KEY (updated_by) REFERENCES users (id);
ALTER TABLE user_roles
    ADD CONSTRAINT fk_user_roles_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    ADD CONSTRAINT fk_user_roles_updated_by FOREIGN KEY (updated_by) REFERENCES users (id);
ALTER TABLE user_log
    ADD CONSTRAINT fk_user_log_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    ADD CONSTRAINT fk_user_log_updated_by FOREIGN KEY (updated_by) REFERENCES users (id);
ALTER TABLE companies
    ADD CONSTRAINT fk_companies_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    ADD CONSTRAINT fk_companies_updated_by FOREIGN KEY (updated_by) REFERENCES users (id);
ALTER TABLE recruiter_profiles
    ADD CONSTRAINT fk_recruiter_profiles_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    ADD CONSTRAINT fk_recruiter_profiles_updated_by FOREIGN KEY (updated_by) REFERENCES users (id);
ALTER TABLE job_postings
    ADD CONSTRAINT fk_job_postings_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    ADD CONSTRAINT fk_job_postings_updated_by FOREIGN KEY (updated_by) REFERENCES users (id);
ALTER TABLE applications
    ADD CONSTRAINT fk_applications_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    ADD CONSTRAINT fk_applications_updated_by FOREIGN KEY (updated_by) REFERENCES users (id);
ALTER TABLE application_status_changes
    ADD CONSTRAINT fk_application_status_changes_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    ADD CONSTRAINT fk_application_status_changes_updated_by FOREIGN KEY (updated_by) REFERENCES users (id);
ALTER TABLE interviews
    ADD CONSTRAINT fk_interviews_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    ADD CONSTRAINT fk_interviews_updated_by FOREIGN KEY (updated_by) REFERENCES users (id);
