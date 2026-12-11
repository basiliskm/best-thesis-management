-- V24__salary_rates.sql
-- Υπολογισμός μισθού (αίτημα χρήστη 11/12): μικτά ↔ καθαρά για μισθωτό ιδιωτικού τομέα (e-ΕΦΚΑ).
-- Δεν υπάρχει επίσημο API με την κλίμακα και τις εισφορές, οπότε τους συντελεστές κάθε έτους τους
-- περνά ο admin από την καρτέλα «Μισθοί». Ο υπολογιστής δείχνει μόνο το ενεργό έτος.
--
--   * salary_rate_years      ένα έτος: εισφορές, πλαφόν, πηγή, πότε ελέγχθηκε, αν είναι ενεργό
--   * salary_tax_brackets    η κλίμακα φόρου, ανά ηλικία και αριθμό παιδιών
--   * salary_tax_reductions  η μείωση φόρου ανά αριθμό παιδιών, και πώς λιγοστεύει
--
-- Ηλικία και παιδιά είναι αριθμοί, όχι λίστες: συγκρίνονται κατευθείαν, και ένα νέο όριο ηλικίας
-- (π.χ. «έως 29») το περνά ο admin χωρίς αλλαγή κώδικα.
--
-- Το 2026 μπαίνει ΑΝΕΝΕΡΓΟ (απόφαση χρήστη 11/12): επίσημα επιβεβαιωμένο είναι μόνο το πλαφόν
-- (Δ.15/Δ'/1865/23-01-2026, ΦΕΚ Β' 318/29-01-2026). Η κλίμακα είναι από τις ανακοινώσεις του
-- ν. 5246/2025· εισφορές και μείωση φόρου είναι προς έλεγχο. Ο admin τα ελέγχει και το ενεργοποιεί.

-- ---------------------------------------------------------------- salary_rate_years
CREATE TABLE salary_rate_years (
    id                   BIGINT        NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    tax_year             INT           NOT NULL COMMENT 'The year the rates apply to',
    employee_pct         DECIMAL(5,2)  NOT NULL COMMENT 'Social security contribution of the employee, % of gross pay',
    employer_pct         DECIMAL(5,2)  NOT NULL COMMENT 'Social security contribution of the employer, % of gross pay',
    contribution_ceiling DECIMAL(10,2) NOT NULL COMMENT 'Highest monthly pay that contributions are charged on, in euro',
    source_url           VARCHAR(500)  NULL COMMENT 'Where the admin checked the rates; shown on the calculator',
    checked_on           DATE          NULL COMMENT 'When the admin last checked the rates; shown on the calculator',
    is_active            TINYINT(1)    NOT NULL DEFAULT 0 COMMENT 'The year the calculator uses; at most one (1: YES, 0: NO)',
    created              DATETIME(6)   NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was created (UTC)',
    created_by           BIGINT        NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who created the row; 0 = system',
    updated              DATETIME(6)   NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was last changed (UTC)',
    updated_by           BIGINT        NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who last changed the row; 0 = system',
    CONSTRAINT pk_salary_rate_years PRIMARY KEY (id),
    CONSTRAINT uk_salary_rate_years_tax_year UNIQUE (tax_year),
    CONSTRAINT ck_salary_rate_years_tax_year CHECK (tax_year BETWEEN 2000 AND 2100),
    CONSTRAINT ck_salary_rate_years_employee_pct CHECK (employee_pct BETWEEN 0 AND 100),
    CONSTRAINT ck_salary_rate_years_employer_pct CHECK (employer_pct BETWEEN 0 AND 100),
    CONSTRAINT ck_salary_rate_years_ceiling CHECK (contribution_ceiling > 0),
    CONSTRAINT fk_salary_rate_years_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    CONSTRAINT fk_salary_rate_years_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='The rates of the salary calculator, one row per year; the admin keeps them up to date';

-- ---------------------------------------------------------------- salary_tax_brackets
CREATE TABLE salary_tax_brackets (
    id            BIGINT        NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    rate_year_id  BIGINT        NOT NULL COMMENT 'FK -> SALARY_RATE_YEARS. The year of the scale',
    max_age       INT           NULL COMMENT 'The scale is for employees up to this age; empty = any age. The lowest group that fits wins',
    children      INT           NOT NULL DEFAULT 0 COMMENT 'The scale is for this number of children or more, up to the next number the year has',
    up_to         DECIMAL(12,2) NULL COMMENT 'Upper limit of the bracket, yearly taxable income in euro; empty = no limit',
    rate_pct      DECIMAL(5,2)  NOT NULL COMMENT 'Tax rate of the bracket, %',
    created       DATETIME(6)   NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was created (UTC)',
    created_by    BIGINT        NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who created the row; 0 = system',
    updated       DATETIME(6)   NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was last changed (UTC)',
    updated_by    BIGINT        NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who last changed the row; 0 = system',
    CONSTRAINT pk_salary_tax_brackets PRIMARY KEY (id),
    CONSTRAINT ck_salary_tax_brackets_max_age CHECK (max_age IS NULL OR max_age BETWEEN 18 AND 100),
    CONSTRAINT ck_salary_tax_brackets_children CHECK (children BETWEEN 0 AND 20),
    CONSTRAINT ck_salary_tax_brackets_up_to CHECK (up_to IS NULL OR up_to > 0),
    CONSTRAINT ck_salary_tax_brackets_rate_pct CHECK (rate_pct BETWEEN 0 AND 100),
    CONSTRAINT fk_salary_tax_brackets_rate_year FOREIGN KEY (rate_year_id) REFERENCES salary_rate_years (id),
    CONSTRAINT fk_salary_tax_brackets_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    CONSTRAINT fk_salary_tax_brackets_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='The income tax scale of each year, per age group and number of children';

-- ---------------------------------------------------------------- salary_tax_reductions
CREATE TABLE salary_tax_reductions (
    id                 BIGINT        NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    rate_year_id       BIGINT        NOT NULL COMMENT 'FK -> SALARY_RATE_YEARS. The year of the reduction',
    children           INT           NOT NULL COMMENT 'The reduction is for this number of children or more, up to the next number the year has',
    amount             DECIMAL(10,2) NOT NULL COMMENT 'Yearly tax reduction of an employee, in euro',
    phase_out_from     DECIMAL(12,2) NULL COMMENT 'Above this yearly taxable income the reduction gets smaller; empty = it never does',
    phase_out_per_1000 DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT 'Euro the reduction loses per 1,000 euro of income above phase_out_from',
    created            DATETIME(6)   NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was created (UTC)',
    created_by         BIGINT        NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who created the row; 0 = system',
    updated            DATETIME(6)   NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was last changed (UTC)',
    updated_by         BIGINT        NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who last changed the row; 0 = system',
    CONSTRAINT pk_salary_tax_reductions PRIMARY KEY (id),
    CONSTRAINT uk_salary_tax_reductions_year_children UNIQUE (rate_year_id, children),
    CONSTRAINT ck_salary_tax_reductions_children CHECK (children BETWEEN 0 AND 20),
    CONSTRAINT ck_salary_tax_reductions_amount CHECK (amount >= 0),
    CONSTRAINT ck_salary_tax_reductions_phase_out CHECK (phase_out_from IS NULL OR phase_out_from >= 0),
    CONSTRAINT ck_salary_tax_reductions_per_1000 CHECK (phase_out_per_1000 >= 0),
    CONSTRAINT fk_salary_tax_reductions_rate_year FOREIGN KEY (rate_year_id) REFERENCES salary_rate_years (id),
    CONSTRAINT fk_salary_tax_reductions_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    CONSTRAINT fk_salary_tax_reductions_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='The income tax reduction of an employee each year, per number of children';

-- ---------------------------------------------------------------- triggers
DELIMITER //

CREATE TRIGGER bi_salary_rate_years BEFORE INSERT ON salary_rate_years FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
END//

CREATE TRIGGER bu_salary_rate_years BEFORE UPDATE ON salary_rate_years FOR EACH ROW
BEGIN
    SET NEW.created = OLD.created;
    SET NEW.created_by = OLD.created_by;
    IF NEW.updated <=> OLD.updated THEN
        SET NEW.updated = UTC_TIMESTAMP(6);
        IF NEW.updated_by <=> OLD.updated_by THEN SET NEW.updated_by = 0; END IF;
    END IF;
    SET NEW.updated_by = COALESCE(NEW.updated_by, 0);
END//

CREATE TRIGGER bi_salary_tax_brackets BEFORE INSERT ON salary_tax_brackets FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
END//

CREATE TRIGGER bu_salary_tax_brackets BEFORE UPDATE ON salary_tax_brackets FOR EACH ROW
BEGIN
    SET NEW.created = OLD.created;
    SET NEW.created_by = OLD.created_by;
    IF NEW.updated <=> OLD.updated THEN
        SET NEW.updated = UTC_TIMESTAMP(6);
        IF NEW.updated_by <=> OLD.updated_by THEN SET NEW.updated_by = 0; END IF;
    END IF;
    SET NEW.updated_by = COALESCE(NEW.updated_by, 0);
END//

CREATE TRIGGER bi_salary_tax_reductions BEFORE INSERT ON salary_tax_reductions FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
END//

CREATE TRIGGER bu_salary_tax_reductions BEFORE UPDATE ON salary_tax_reductions FOR EACH ROW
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

-- ---------------------------------------------------------------- 2026, πρόχειρο (ανενεργό)
-- Εισφορές 13,37 / 21,79 (πακέτο 101) και μείωση φόρου: ΠΡΟΣ ΕΛΕΓΧΟ, δεν βρέθηκαν σε επίσημη σελίδα.
INSERT INTO salary_rate_years (tax_year, employee_pct, employer_pct, contribution_ceiling, source_url, checked_on, is_active)
VALUES (2026, 13.37, 21.79, 7761.94, NULL, NULL, 0);

-- Κλίμακα 2026 (ν. 5246/2025, όπως ανακοινώθηκε): 2 μονάδες κάτω στο 2ο και 3ο κλιμάκιο ανά παιδί,
-- 0% έως 20.000 με 4 παιδιά· έως 25 ετών 0% έως 20.000, 26–30 ετών 9% έως 20.000.
INSERT INTO salary_tax_brackets (rate_year_id, max_age, children, up_to, rate_pct)
SELECT y.id, s.max_age, s.children, s.up_to, s.rate_pct
FROM salary_rate_years y
JOIN (
              SELECT NULL AS max_age, 0 AS children, 10000 AS up_to, 9 AS rate_pct
    UNION ALL SELECT NULL, 0, 20000, 20  UNION ALL SELECT NULL, 0, 30000, 26
    UNION ALL SELECT NULL, 0, 40000, 34  UNION ALL SELECT NULL, 0, 60000, 39  UNION ALL SELECT NULL, 0, NULL, 44
    UNION ALL SELECT NULL, 1, 10000, 9   UNION ALL SELECT NULL, 1, 20000, 18  UNION ALL SELECT NULL, 1, 30000, 24
    UNION ALL SELECT NULL, 1, 40000, 34  UNION ALL SELECT NULL, 1, 60000, 39  UNION ALL SELECT NULL, 1, NULL, 44
    UNION ALL SELECT NULL, 2, 10000, 9   UNION ALL SELECT NULL, 2, 20000, 16  UNION ALL SELECT NULL, 2, 30000, 22
    UNION ALL SELECT NULL, 2, 40000, 34  UNION ALL SELECT NULL, 2, 60000, 39  UNION ALL SELECT NULL, 2, NULL, 44
    UNION ALL SELECT NULL, 3, 10000, 9   UNION ALL SELECT NULL, 3, 20000, 14  UNION ALL SELECT NULL, 3, 30000, 20
    UNION ALL SELECT NULL, 3, 40000, 34  UNION ALL SELECT NULL, 3, 60000, 39  UNION ALL SELECT NULL, 3, NULL, 44
    UNION ALL SELECT NULL, 4, 10000, 0   UNION ALL SELECT NULL, 4, 20000, 0   UNION ALL SELECT NULL, 4, 30000, 18
    UNION ALL SELECT NULL, 4, 40000, 34  UNION ALL SELECT NULL, 4, 60000, 39  UNION ALL SELECT NULL, 4, NULL, 44
    UNION ALL SELECT 25, 0, 10000, 0     UNION ALL SELECT 25, 0, 20000, 0     UNION ALL SELECT 25, 0, 30000, 26
    UNION ALL SELECT 25, 0, 40000, 34    UNION ALL SELECT 25, 0, 60000, 39    UNION ALL SELECT 25, 0, NULL, 44
    UNION ALL SELECT 30, 0, 10000, 9     UNION ALL SELECT 30, 0, 20000, 9     UNION ALL SELECT 30, 0, 30000, 26
    UNION ALL SELECT 30, 0, 40000, 34    UNION ALL SELECT 30, 0, 60000, 39    UNION ALL SELECT 30, 0, NULL, 44
) s
WHERE y.tax_year = 2026;

INSERT INTO salary_tax_reductions (rate_year_id, children, amount, phase_out_from, phase_out_per_1000)
SELECT y.id, r.children, r.amount, 12000, 20
FROM salary_rate_years y
JOIN (
              SELECT 0 AS children, 777 AS amount
    UNION ALL SELECT 1, 900   UNION ALL SELECT 2, 1120  UNION ALL SELECT 3, 1340
    UNION ALL SELECT 4, 1580  UNION ALL SELECT 5, 1800
) r
WHERE y.tax_year = 2026;
