-- V9__verification_codes.sql
-- Ο 5ψήφιος κωδικός που φτάνει με email, για την εγγραφή και για το «Ξέχασες τον κωδικό;»
-- (docs/02-identity-and-audit.md §12). Μία γραμμή = ένας κωδικός που στάλθηκε.
--
-- Η ροή, ίδια και στις δύο περιπτώσεις:
--   1. το backend φτιάχνει τη γραμμή, με hash του κωδικού, και στέλνει το email·
--   2. ο χρήστης γράφει τον κωδικό στο popup: σωστός → verified_at και token_hash·
--   3. το βήμα του κωδικού πρόσβασης φέρνει το token: used_at, και η γραμμή δεν ξαναχρησιμοποιείται.
-- Στην εγγραφή ο χρήστης γράφεται στη βάση ΜΟΝΟ στο 3 (απόφαση χρήστη): ως τότε user_id = κενό.
--
-- Ο κωδικός δεν αποθηκεύεται ποτέ καθαρός, όπως και οι κωδικοί πρόσβασης: όποιος διαβάζει
-- τη βάση δεν μπορεί να ολοκληρώσει εγγραφή ή αλλαγή κωδικού για ξένο email.

-- ---------------------------------------------------------------- λίστες
INSERT INTO code_list (code, description) VALUES
    ('VERIFICATION_PURPOSE', 'Why an email verification code was sent');

INSERT INTO code_list_values (cl_code, ucode, description, display_order) VALUES
    ('VERIFICATION_PURPOSE', 'VER_SIGNUP',         'Sign-up',        10),
    ('VERIFICATION_PURPOSE', 'VER_PASSWORD_RESET', 'Password reset', 20),
    ('LOGIN_EVENTS',         'PASSWORD_RESET',     'Password reset', 50);

-- Το σχόλιο της στήλης γράφει τις τιμές της λίστας· μπήκε μία ακόμη. Ο ορισμός είναι του V4, ίδιος.
ALTER TABLE user_log
    MODIFY COLUMN event_id BIGINT NOT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: LOGIN_EVENTS (Events of the login history). Values: LOGIN_OK, LOGIN_FAIL, LOGOUT, SIGNUP, PASSWORD_RESET';

-- ---------------------------------------------------------------- ο πίνακας
CREATE TABLE verification_codes (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    uuid        BINARY(16)   NOT NULL COMMENT 'Public identifier of the request, sent to the browser; read it with BIN_TO_UUID(uuid)',
    purpose_id  BIGINT       NOT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: VERIFICATION_PURPOSE (Why an email verification code was sent). Values: VER_SIGNUP, VER_PASSWORD_RESET',
    email       VARCHAR(150) NOT NULL COMMENT 'Address the code was sent to, in lower case',
    -- Και ένα «Ξέχασες τον κωδικό;» για email που δεν υπάρχει γράφει γραμμή, χωρίς χρήστη και
    -- χωρίς email: έτσι η απάντηση και τα όρια είναι ίδια, και δεν προδίδεται ποια email υπάρχουν.
    user_id     BIGINT       NULL COMMENT 'FK -> USERS. The account of a password reset; empty for a sign-up (no account yet) and for a reset of an unknown or inactive email, which gets no email',
    code_hash   VARCHAR(100) NOT NULL COMMENT 'BCrypt hash of the 5-digit code; the code itself is never stored',
    expires_at  DATETIME(6)  NOT NULL COMMENT 'The code is accepted until this moment (UTC), 10 minutes after it was sent; a newer code for the same email and purpose ends it at once',
    attempts    INT          NOT NULL DEFAULT 0 COMMENT 'Wrong codes typed for this request; at 5 the request is blocked and a new code is needed',
    verified_at DATETIME(6)  NULL COMMENT 'When the right code was typed (UTC); empty = not yet',
    token_hash  CHAR(64)     NULL COMMENT 'SHA-256 (hex) of the one-time token given after the right code; the password step must present the token within 15 minutes',
    used_at     DATETIME(6)  NULL COMMENT 'When the password step completed with the token (UTC); after that the request cannot be used again',
    ip          VARCHAR(45)  NULL COMMENT 'IP address of the request that asked for the code (45 characters fit IPv6)',
    user_agent  VARCHAR(500) NULL COMMENT 'Browser or client of that request, cut to 500 characters',
    created     DATETIME(6)  NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was created (UTC)',
    created_by  BIGINT       NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who created the row; 0 = system',
    updated     DATETIME(6)  NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was last changed (UTC)',
    updated_by  BIGINT       NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who last changed the row; 0 = system',
    CONSTRAINT pk_verification_codes PRIMARY KEY (id),
    CONSTRAINT uk_verification_codes_uuid UNIQUE (uuid),
    CONSTRAINT uk_verification_codes_token UNIQUE (token_hash),
    CONSTRAINT fk_verification_codes_purpose FOREIGN KEY (purpose_id) REFERENCES code_list_values (id),
    CONSTRAINT fk_verification_codes_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_verification_codes_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    CONSTRAINT fk_verification_codes_updated_by FOREIGN KEY (updated_by) REFERENCES users (id),
    CONSTRAINT ck_verification_codes_attempts CHECK (attempts >= 0),
    -- «οι κωδικοί ενός email για έναν σκοπό, πιο πρόσφατοι πρώτα»: τα όρια 60″ / 5 την ώρα
    INDEX idx_verification_codes_email (email, purpose_id, created)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='Codes sent by email to prove that an address belongs to the user, for sign-up and password reset';

-- ---------------------------------------------------------------- triggers (όπως στο V7)
DELIMITER //

CREATE TRIGGER bi_verification_codes BEFORE INSERT ON verification_codes FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.purpose_id AND cl_code = 'VERIFICATION_PURPOSE') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'verification_codes.purpose_id: not a value of list VERIFICATION_PURPOSE';
    END IF;
END//

CREATE TRIGGER bu_verification_codes BEFORE UPDATE ON verification_codes FOR EACH ROW
BEGIN
    SET NEW.created = OLD.created;
    SET NEW.created_by = OLD.created_by;
    IF NEW.updated <=> OLD.updated THEN
        SET NEW.updated = UTC_TIMESTAMP(6);
        IF NEW.updated_by <=> OLD.updated_by THEN SET NEW.updated_by = 0; END IF;
    END IF;
    SET NEW.updated_by = COALESCE(NEW.updated_by, 0);
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.purpose_id AND cl_code = 'VERIFICATION_PURPOSE') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'verification_codes.purpose_id: not a value of list VERIFICATION_PURPOSE';
    END IF;
END//

DELIMITER ;
