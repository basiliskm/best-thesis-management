-- V18__company_profile.sql
-- Το προφίλ της εταιρείας (απόφαση χρήστη 10/12), για τη σελίδα της και τους πλανήτες της αρχικής:
--   * companies.mission: η αποστολή, δίπλα στην περιγραφή.
--   * companies.size_id: το μέγεθος, από τη λίστα COMPANY_SIZE, που την αλλάζει ο admin.
--   * company_sectors: οι τομείς της, από τη λίστα SECTOR (πολλαπλή επιλογή, ο admin την αλλάζει).
--   * company_offices: τα γραφεία της, από τη λίστα CITY. Η έδρα μένει στο companies.city_id·
--     ο χάρτης της αρχικής βρίσκει την εταιρεία και στην έδρα και στα γραφεία.
-- Τίποτα από αυτά δεν είναι υποχρεωτικό: οι υπάρχουσες εταιρείες μένουν όπως είναι.

-- ---------------------------------------------------------------- οι λίστες
INSERT INTO code_list (code, description, editable) VALUES
    ('COMPANY_SIZE', 'Company sizes, by number of employees', 1),
    ('SECTOR', 'Business sectors of the companies', 1);

INSERT INTO code_list_values (cl_code, ucode, description, description_el, display_order) VALUES
    ('COMPANY_SIZE', 'SIZE_1_10',      '1-10 employees',       '1-10 εργαζόμενοι',       10),
    ('COMPANY_SIZE', 'SIZE_11_50',     '11-50 employees',      '11-50 εργαζόμενοι',      20),
    ('COMPANY_SIZE', 'SIZE_51_200',    '51-200 employees',     '51-200 εργαζόμενοι',     30),
    ('COMPANY_SIZE', 'SIZE_201_1000',  '201-1,000 employees',  '201-1.000 εργαζόμενοι',  40),
    ('COMPANY_SIZE', 'SIZE_1000_PLUS', 'Over 1,000 employees', 'Πάνω από 1.000 εργαζόμενοι', 50),
    ('SECTOR', 'SEC_SOFTWARE',    'Software & SaaS',          'Λογισμικό & SaaS',              10),
    ('SECTOR', 'SEC_ECOMMERCE',   'E-commerce',               'Ηλεκτρονικό εμπόριο',           20),
    ('SECTOR', 'SEC_FINTECH',     'Fintech & banking',        'Fintech & τράπεζες',            30),
    ('SECTOR', 'SEC_HEALTH',      'Health & pharma',          'Υγεία & φάρμακα',               40),
    ('SECTOR', 'SEC_CONSULTING',  'Consulting & IT services', 'Συμβουλευτικές υπηρεσίες & IT', 50),
    ('SECTOR', 'SEC_TELECOM',     'Telecommunications',       'Τηλεπικοινωνίες',               60),
    ('SECTOR', 'SEC_ENGINEERING', 'Engineering & simulation', 'Μηχανική & προσομοίωση',        70),
    ('SECTOR', 'SEC_GAMING',      'Gaming',                   'Παιχνίδια',                     80),
    ('SECTOR', 'SEC_MEDIA',       'Media & entertainment',    'Μέσα & ψυχαγωγία',              90),
    ('SECTOR', 'SEC_TRAVEL',      'Travel & mobility',        'Ταξίδια & μετακίνηση',         100),
    ('SECTOR', 'SEC_ENERGY',      'Energy',                   'Ενέργεια',                     110),
    ('SECTOR', 'SEC_PUBLIC',      'Public sector',            'Δημόσιος τομέας',              120);

-- ---------------------------------------------------------------- companies
ALTER TABLE companies
    ADD COLUMN mission TEXT NULL COMMENT 'What the company works for, in its own words' AFTER description,
    ADD COLUMN size_id BIGINT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: COMPANY_SIZE (Company sizes, by number of employees). Values: SIZE_1_10, SIZE_11_50, SIZE_51_200, ... (the admin adds more)' AFTER mission,
    ADD CONSTRAINT fk_companies_size FOREIGN KEY (size_id) REFERENCES code_list_values (id),
    MODIFY COLUMN city_id BIGINT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: CITY (Cities of the head offices of the companies). Values: CITY_ATHENS, CITY_THESSALONIKI, CITY_PATRAS, ... (the admin adds more). The head office; the other offices are in company_offices';

-- ---------------------------------------------------------------- company_sectors
CREATE TABLE company_sectors (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    company_id  BIGINT      NOT NULL COMMENT 'FK -> COMPANIES. The company that works in the sector',
    sector_id   BIGINT      NOT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: SECTOR (Business sectors of the companies). Values: SEC_SOFTWARE, SEC_ECOMMERCE, SEC_FINTECH, ... (the admin adds more)',
    created     DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was created (UTC)',
    created_by  BIGINT      NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who created the row; 0 = system',
    updated     DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was last changed (UTC)',
    updated_by  BIGINT      NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who last changed the row; 0 = system',
    CONSTRAINT pk_company_sectors PRIMARY KEY (id),
    CONSTRAINT uk_company_sectors_company_sector UNIQUE (company_id, sector_id),
    CONSTRAINT fk_company_sectors_company FOREIGN KEY (company_id) REFERENCES companies (id),
    CONSTRAINT fk_company_sectors_sector FOREIGN KEY (sector_id) REFERENCES code_list_values (id),
    CONSTRAINT fk_company_sectors_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    CONSTRAINT fk_company_sectors_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='Business sectors of each company, up to 5';

-- ---------------------------------------------------------------- company_offices
CREATE TABLE company_offices (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    company_id  BIGINT      NOT NULL COMMENT 'FK -> COMPANIES. The company that has the office',
    city_id     BIGINT      NOT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: CITY (Cities of the head offices of the companies). Values: CITY_ATHENS, CITY_THESSALONIKI, CITY_PATRAS, ... (the admin adds more)',
    created     DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was created (UTC)',
    created_by  BIGINT      NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who created the row; 0 = system',
    updated     DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was last changed (UTC)',
    updated_by  BIGINT      NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who last changed the row; 0 = system',
    CONSTRAINT pk_company_offices PRIMARY KEY (id),
    CONSTRAINT uk_company_offices_company_city UNIQUE (company_id, city_id),
    CONSTRAINT fk_company_offices_company FOREIGN KEY (company_id) REFERENCES companies (id),
    CONSTRAINT fk_company_offices_city FOREIGN KEY (city_id) REFERENCES code_list_values (id),
    CONSTRAINT fk_company_offices_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    CONSTRAINT fk_company_offices_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='Offices of each company besides the head office, one row per city';

-- ---------------------------------------------------------------- triggers (του companies όπως στο V17, + η λίστα COMPANY_SIZE)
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
    IF NEW.size_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.size_id AND cl_code = 'COMPANY_SIZE') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'companies.size_id: not a value of list COMPANY_SIZE';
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
    IF NEW.size_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.size_id AND cl_code = 'COMPANY_SIZE') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'companies.size_id: not a value of list COMPANY_SIZE';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.approval_id AND cl_code = 'APPROVAL_STATUS') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'companies.approval_id: not a value of list APPROVAL_STATUS';
    END IF;
END//

CREATE TRIGGER bi_company_sectors BEFORE INSERT ON company_sectors FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.sector_id AND cl_code = 'SECTOR') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'company_sectors.sector_id: not a value of list SECTOR';
    END IF;
    IF (SELECT COUNT(*) FROM company_sectors WHERE company_id = NEW.company_id) >= 5 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'company_sectors: a company has at most 5 sectors';
    END IF;
END//

CREATE TRIGGER bu_company_sectors BEFORE UPDATE ON company_sectors FOR EACH ROW
BEGIN
    SET NEW.created = OLD.created;
    SET NEW.created_by = OLD.created_by;
    IF NEW.updated <=> OLD.updated THEN
        SET NEW.updated = UTC_TIMESTAMP(6);
        IF NEW.updated_by <=> OLD.updated_by THEN SET NEW.updated_by = 0; END IF;
    END IF;
    SET NEW.updated_by = COALESCE(NEW.updated_by, 0);
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.sector_id AND cl_code = 'SECTOR') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'company_sectors.sector_id: not a value of list SECTOR';
    END IF;
END//

CREATE TRIGGER bi_company_offices BEFORE INSERT ON company_offices FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.city_id AND cl_code = 'CITY') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'company_offices.city_id: not a value of list CITY';
    END IF;
END//

CREATE TRIGGER bu_company_offices BEFORE UPDATE ON company_offices FOR EACH ROW
BEGIN
    SET NEW.created = OLD.created;
    SET NEW.created_by = OLD.created_by;
    IF NEW.updated <=> OLD.updated THEN
        SET NEW.updated = UTC_TIMESTAMP(6);
        IF NEW.updated_by <=> OLD.updated_by THEN SET NEW.updated_by = 0; END IF;
    END IF;
    SET NEW.updated_by = COALESCE(NEW.updated_by, 0);
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.city_id AND cl_code = 'CITY') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'company_offices.city_id: not a value of list CITY';
    END IF;
END//

DELIMITER ;
