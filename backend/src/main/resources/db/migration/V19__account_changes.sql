-- V19__account_changes.sql
-- Φάση 5: η σελίδα «Ο λογαριασμός μου».
--
--   * Αλλαγή email: ο κωδικός πηγαίνει στο ΝΕΟ email, ώστε να φανεί ότι είναι του χρήστη.
--     Νέα τιμή στη λίστα VERIFICATION_PURPOSE.
--   * Το ιστορικό (user_log) γράφει πλέον και την αλλαγή κωδικού πρόσβασης και του email.
--   * Μόνο δεδομένα και σχόλια· καμία νέα στήλη ή πίνακας.

INSERT INTO code_list_values (cl_code, ucode, description, description_el, display_order) VALUES
    ('VERIFICATION_PURPOSE', 'VER_EMAIL_CHANGE', 'Email change',    'Αλλαγή email',              30),
    ('LOGIN_EVENTS',         'PASSWORD_CHANGE',  'Password change', 'Αλλαγή κωδικού πρόσβασης',  60),
    ('LOGIN_EVENTS',         'EMAIL_CHANGE',     'Email change',    'Αλλαγή email',              70);

ALTER TABLE verification_codes
    MODIFY COLUMN purpose_id BIGINT NOT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: VERIFICATION_PURPOSE (Why an email verification code was sent). Values: VER_SIGNUP, VER_PASSWORD_RESET, VER_EMAIL_CHANGE';

ALTER TABLE user_log
    MODIFY COLUMN event_id BIGINT NOT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: LOGIN_EVENTS (Events of the login history). Values: LOGIN_OK, LOGIN_FAIL, LOGOUT, SIGNUP, PASSWORD_RESET, PASSWORD_CHANGE, EMAIL_CHANGE';
