-- V20__candidate_profile_and_technologies.sql
-- Προφίλ υποψηφίου και τεχνολογίες (απόφαση χρήστη 11/12), για πιο αποδοτική αναζήτηση:
--   * user_details.birth_date και user_details.city_id: υποχρεωτικά στη νέα εγγραφή υποψηφίου
--     (ηλικία από 18, έλεγχος στην εφαρμογή)· οι παλιοί λογαριασμοί και οι εργοδότες μένουν κενοί.
--   * Λίστα TECH_GROUP (Γλώσσες, Frameworks, Βάσεις, Εργαλεία & cloud) και λίστα TECHNOLOGY· κάθε
--     τεχνολογία ανήκει σε μία ομάδα (code_list_values.parent_id). Και τις δύο τις αλλάζει ο admin.
--   * Λίστα SKILL_LEVEL (Junior, Mid, Senior), κλειδωμένη: η σειρά της χρειάζεται για συγκρίσεις.
--   * user_technologies: τι ξέρει ο υποψήφιος, με επίπεδο (1 έως 20).
--   * company_technologies: το stack της εταιρείας (έως 30).
--   * job_posting_technologies: τι ζητά η αγγελία, με προαιρετικό ελάχιστο επίπεδο (έως 10).

-- ---------------------------------------------------------------- οι λίστες
INSERT INTO code_list (code, description, editable) VALUES
    ('TECH_GROUP', 'Groups of the technologies', 1),
    ('TECHNOLOGY', 'Technologies: programming languages, frameworks, databases and tools', 1),
    ('SKILL_LEVEL', 'Level of experience in a technology', 0);

UPDATE code_list SET description = 'Cities: head offices and offices of the companies, homes of the candidates'
WHERE code = 'CITY';

INSERT INTO code_list_values (cl_code, ucode, description, description_el, icon, display_order) VALUES
    ('TECH_GROUP',  'TG_LANGUAGE',  'Languages',              'Γλώσσες προγραμματισμού',  'code',     10),
    ('TECH_GROUP',  'TG_FRAMEWORK', 'Frameworks & libraries', 'Frameworks & βιβλιοθήκες', 'layers',   20),
    ('TECH_GROUP',  'TG_DATABASE',  'Databases',              'Βάσεις δεδομένων',         'database', 30),
    ('TECH_GROUP',  'TG_TOOL',      'Tools & cloud',          'Εργαλεία & cloud',         'cloud',    40),
    ('SKILL_LEVEL', 'LVL_JUNIOR',   'Junior',                 'Junior',                   NULL,       10),
    ('SKILL_LEVEL', 'LVL_MID',      'Mid',                    'Mid',                      NULL,       20),
    ('SKILL_LEVEL', 'LVL_SENIOR',   'Senior',                 'Senior',                   NULL,       30);

-- ---------------------------------------------------------------- code_list_values.parent_id
ALTER TABLE code_list_values
    ADD COLUMN parent_id BIGINT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: TECH_GROUP (Groups of the technologies). Values: TG_LANGUAGE, TG_FRAMEWORK, TG_DATABASE, TG_TOOL (the admin adds more). The group of a TECHNOLOGY value; empty in every other list' AFTER map_y,
    ADD CONSTRAINT fk_code_list_values_parent FOREIGN KEY (parent_id) REFERENCES code_list_values (id);

DROP TRIGGER bi_code_list_values;
DROP TRIGGER bu_code_list_values;

DELIMITER //

CREATE TRIGGER bi_code_list_values BEFORE INSERT ON code_list_values FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
    SET NEW.ucode      = UPPER(TRIM(NEW.ucode));
    IF NEW.cl_code = 'TECHNOLOGY' AND NEW.parent_id IS NULL THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'code_list_values.parent_id: a TECHNOLOGY value needs a group';
    END IF;
    IF NEW.parent_id IS NOT NULL AND (NEW.cl_code <> 'TECHNOLOGY'
            OR NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.parent_id AND cl_code = 'TECH_GROUP')) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'code_list_values.parent_id: only a TECHNOLOGY value has a group, a value of list TECH_GROUP';
    END IF;
END//

CREATE TRIGGER bu_code_list_values BEFORE UPDATE ON code_list_values FOR EACH ROW
BEGIN
    SET NEW.created = OLD.created;
    SET NEW.created_by = OLD.created_by;
    IF NEW.updated <=> OLD.updated THEN
        SET NEW.updated = UTC_TIMESTAMP(6);
        IF NEW.updated_by <=> OLD.updated_by THEN SET NEW.updated_by = 0; END IF;
    END IF;
    SET NEW.updated_by = COALESCE(NEW.updated_by, 0);
    IF NOT (NEW.ucode <=> OLD.ucode) OR NOT (NEW.cl_code <=> OLD.cl_code) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'code_list_values: ucode and cl_code never change; retire the value with active = 0 and add a new one';
    END IF;
    IF NEW.cl_code = 'TECHNOLOGY' AND NEW.parent_id IS NULL THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'code_list_values.parent_id: a TECHNOLOGY value needs a group';
    END IF;
    IF NEW.parent_id IS NOT NULL AND (NEW.cl_code <> 'TECHNOLOGY'
            OR NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.parent_id AND cl_code = 'TECH_GROUP')) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'code_list_values.parent_id: only a TECHNOLOGY value has a group, a value of list TECH_GROUP';
    END IF;
END//

DELIMITER ;

-- ---------------------------------------------------------------- οι αρχικές τεχνολογίες
-- Η ομάδα βρίσκεται με το ucode της, όχι με id: τα id διαφέρουν από βάση σε βάση.
INSERT INTO code_list_values (cl_code, ucode, description, description_el, parent_id, display_order)
SELECT 'TECHNOLOGY', t.ucode, t.name, t.name, g.id, t.display_order
FROM (
              SELECT 'TG_LANGUAGE' AS grp, 'TECH_JAVA' AS ucode, 'Java' AS name, 10 AS display_order
    UNION ALL SELECT 'TG_LANGUAGE',  'TECH_KOTLIN',        'Kotlin',           20
    UNION ALL SELECT 'TG_LANGUAGE',  'TECH_JAVASCRIPT',    'JavaScript',       30
    UNION ALL SELECT 'TG_LANGUAGE',  'TECH_TYPESCRIPT',    'TypeScript',       40
    UNION ALL SELECT 'TG_LANGUAGE',  'TECH_PYTHON',        'Python',           50
    UNION ALL SELECT 'TG_LANGUAGE',  'TECH_CSHARP',        'C#',               60
    UNION ALL SELECT 'TG_LANGUAGE',  'TECH_CPP',           'C++',              70
    UNION ALL SELECT 'TG_LANGUAGE',  'TECH_C',             'C',                80
    UNION ALL SELECT 'TG_LANGUAGE',  'TECH_GO',            'Go',               90
    UNION ALL SELECT 'TG_LANGUAGE',  'TECH_PHP',           'PHP',             100
    UNION ALL SELECT 'TG_LANGUAGE',  'TECH_RUBY',          'Ruby',            110
    UNION ALL SELECT 'TG_LANGUAGE',  'TECH_SWIFT',         'Swift',           120
    UNION ALL SELECT 'TG_LANGUAGE',  'TECH_RUST',          'Rust',            130
    UNION ALL SELECT 'TG_LANGUAGE',  'TECH_DART',          'Dart',            140
    UNION ALL SELECT 'TG_LANGUAGE',  'TECH_SQL',           'SQL',             150
    UNION ALL SELECT 'TG_LANGUAGE',  'TECH_PLSQL',         'PL/SQL',          160
    UNION ALL SELECT 'TG_LANGUAGE',  'TECH_HTML_CSS',      'HTML & CSS',      170
    UNION ALL SELECT 'TG_FRAMEWORK', 'TECH_SPRING_BOOT',   'Spring Boot',     210
    UNION ALL SELECT 'TG_FRAMEWORK', 'TECH_HIBERNATE_JPA', 'Hibernate / JPA', 220
    UNION ALL SELECT 'TG_FRAMEWORK', 'TECH_QUARKUS',       'Quarkus',         230
    UNION ALL SELECT 'TG_FRAMEWORK', 'TECH_DOTNET',        '.NET',            240
    UNION ALL SELECT 'TG_FRAMEWORK', 'TECH_NODE_JS',       'Node.js',         250
    UNION ALL SELECT 'TG_FRAMEWORK', 'TECH_EXPRESS',       'Express',         260
    UNION ALL SELECT 'TG_FRAMEWORK', 'TECH_DJANGO',        'Django',          270
    UNION ALL SELECT 'TG_FRAMEWORK', 'TECH_FLASK',         'Flask',           280
    UNION ALL SELECT 'TG_FRAMEWORK', 'TECH_LARAVEL',       'Laravel',         290
    UNION ALL SELECT 'TG_FRAMEWORK', 'TECH_ANGULAR',       'Angular',         300
    UNION ALL SELECT 'TG_FRAMEWORK', 'TECH_REACT',         'React',           310
    UNION ALL SELECT 'TG_FRAMEWORK', 'TECH_VUE_JS',        'Vue.js',          320
    UNION ALL SELECT 'TG_FRAMEWORK', 'TECH_NEXT_JS',       'Next.js',         330
    UNION ALL SELECT 'TG_FRAMEWORK', 'TECH_BOOTSTRAP',     'Bootstrap',       340
    UNION ALL SELECT 'TG_FRAMEWORK', 'TECH_FLUTTER',       'Flutter',         350
    UNION ALL SELECT 'TG_FRAMEWORK', 'TECH_REACT_NATIVE',  'React Native',    360
    UNION ALL SELECT 'TG_FRAMEWORK', 'TECH_ANDROID',       'Android SDK',     370
    UNION ALL SELECT 'TG_DATABASE',  'TECH_ORACLE',        'Oracle',          410
    UNION ALL SELECT 'TG_DATABASE',  'TECH_MYSQL',         'MySQL',           420
    UNION ALL SELECT 'TG_DATABASE',  'TECH_POSTGRESQL',    'PostgreSQL',      430
    UNION ALL SELECT 'TG_DATABASE',  'TECH_SQL_SERVER',    'SQL Server',      440
    UNION ALL SELECT 'TG_DATABASE',  'TECH_MONGODB',       'MongoDB',         450
    UNION ALL SELECT 'TG_DATABASE',  'TECH_REDIS',         'Redis',           460
    UNION ALL SELECT 'TG_TOOL',      'TECH_GIT',           'Git',             510
    UNION ALL SELECT 'TG_TOOL',      'TECH_DOCKER',        'Docker',          520
    UNION ALL SELECT 'TG_TOOL',      'TECH_KUBERNETES',    'Kubernetes',      530
    UNION ALL SELECT 'TG_TOOL',      'TECH_LINUX',         'Linux',           540
    UNION ALL SELECT 'TG_TOOL',      'TECH_JENKINS',       'Jenkins',         550
    UNION ALL SELECT 'TG_TOOL',      'TECH_KAFKA',         'Kafka',           560
    UNION ALL SELECT 'TG_TOOL',      'TECH_AWS',           'AWS',             570
    UNION ALL SELECT 'TG_TOOL',      'TECH_AZURE',         'Azure',           580
    UNION ALL SELECT 'TG_TOOL',      'TECH_GOOGLE_CLOUD',  'Google Cloud',    590
) t
JOIN code_list_values g ON g.ucode = t.grp;

-- ---------------------------------------------------------------- user_details
ALTER TABLE user_details
    ADD COLUMN birth_date DATE NULL COMMENT 'Date of birth of a candidate; required for new candidates (18 or older), empty for older accounts and employers' AFTER employment_status_id,
    ADD COLUMN city_id BIGINT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: CITY (Cities: head offices and offices of the companies, homes of the candidates). Values: CITY_ATHENS, CITY_THESSALONIKI, CITY_PATRAS, ... (the admin adds more). Where the candidate lives' AFTER birth_date,
    ADD CONSTRAINT fk_user_details_city FOREIGN KEY (city_id) REFERENCES code_list_values (id);

DROP TRIGGER bi_user_details;
DROP TRIGGER bu_user_details;

-- ---------------------------------------------------------------- user_technologies
CREATE TABLE user_technologies (
    id            BIGINT      NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    user_id       BIGINT      NOT NULL COMMENT 'FK -> USERS. The candidate who knows the technology',
    technology_id BIGINT      NOT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: TECHNOLOGY (Technologies: programming languages, frameworks, databases and tools). Values: TECH_JAVA, TECH_KOTLIN, TECH_PLSQL, ... (the admin adds more)',
    level_id      BIGINT      NOT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: SKILL_LEVEL (Level of experience in a technology). Values: LVL_JUNIOR, LVL_MID, LVL_SENIOR',
    created       DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was created (UTC)',
    created_by    BIGINT      NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who created the row; 0 = system',
    updated       DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was last changed (UTC)',
    updated_by    BIGINT      NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who last changed the row; 0 = system',
    CONSTRAINT pk_user_technologies PRIMARY KEY (id),
    CONSTRAINT uk_user_technologies_user_technology UNIQUE (user_id, technology_id),
    CONSTRAINT fk_user_technologies_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_user_technologies_technology FOREIGN KEY (technology_id) REFERENCES code_list_values (id),
    CONSTRAINT fk_user_technologies_level FOREIGN KEY (level_id) REFERENCES code_list_values (id),
    CONSTRAINT fk_user_technologies_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    CONSTRAINT fk_user_technologies_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='Technologies each candidate knows, with the level, 1 to 20';

-- ---------------------------------------------------------------- company_technologies
CREATE TABLE company_technologies (
    id            BIGINT      NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    company_id    BIGINT      NOT NULL COMMENT 'FK -> COMPANIES. The company that works with the technology',
    technology_id BIGINT      NOT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: TECHNOLOGY (Technologies: programming languages, frameworks, databases and tools). Values: TECH_JAVA, TECH_KOTLIN, TECH_PLSQL, ... (the admin adds more)',
    created       DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was created (UTC)',
    created_by    BIGINT      NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who created the row; 0 = system',
    updated       DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was last changed (UTC)',
    updated_by    BIGINT      NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who last changed the row; 0 = system',
    CONSTRAINT pk_company_technologies PRIMARY KEY (id),
    CONSTRAINT uk_company_technologies_company_technology UNIQUE (company_id, technology_id),
    CONSTRAINT fk_company_technologies_company FOREIGN KEY (company_id) REFERENCES companies (id),
    CONSTRAINT fk_company_technologies_technology FOREIGN KEY (technology_id) REFERENCES code_list_values (id),
    CONSTRAINT fk_company_technologies_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    CONSTRAINT fk_company_technologies_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='The technology stack of each company, up to 30, shown on its page';

-- ---------------------------------------------------------------- job_posting_technologies
CREATE TABLE job_posting_technologies (
    id            BIGINT      NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    posting_id    BIGINT      NOT NULL COMMENT 'FK -> JOB_POSTINGS. The job posting that asks for the technology',
    technology_id BIGINT      NOT NULL COMMENT 'FK -> CODE_LIST_VALUES. List: TECHNOLOGY (Technologies: programming languages, frameworks, databases and tools). Values: TECH_JAVA, TECH_KOTLIN, TECH_PLSQL, ... (the admin adds more)',
    min_level_id  BIGINT      NULL COMMENT 'FK -> CODE_LIST_VALUES. List: SKILL_LEVEL (Level of experience in a technology). Values: LVL_JUNIOR, LVL_MID, LVL_SENIOR. The lowest level the posting asks for; empty = any level',
    created       DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was created (UTC)',
    created_by    BIGINT      NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who created the row; 0 = system',
    updated       DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)) COMMENT 'When the row was last changed (UTC)',
    updated_by    BIGINT      NOT NULL DEFAULT 0 COMMENT 'FK -> USERS. User who last changed the row; 0 = system',
    CONSTRAINT pk_job_posting_technologies PRIMARY KEY (id),
    CONSTRAINT uk_job_posting_technologies_posting_technology UNIQUE (posting_id, technology_id),
    CONSTRAINT fk_job_posting_technologies_posting FOREIGN KEY (posting_id) REFERENCES job_postings (id),
    CONSTRAINT fk_job_posting_technologies_technology FOREIGN KEY (technology_id) REFERENCES code_list_values (id),
    CONSTRAINT fk_job_posting_technologies_min_level FOREIGN KEY (min_level_id) REFERENCES code_list_values (id),
    CONSTRAINT fk_job_posting_technologies_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    CONSTRAINT fk_job_posting_technologies_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='Technologies each job posting asks for, up to 10, with an optional lowest level; the catalogue filters by them';

-- ---------------------------------------------------------------- triggers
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
    IF NEW.city_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.city_id AND cl_code = 'CITY') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_details.city_id: not a value of list CITY';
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
    IF NEW.city_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.city_id AND cl_code = 'CITY') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_details.city_id: not a value of list CITY';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.active_id AND cl_code = 'ACTIVE_STATUS') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_details.active_id: not a value of list ACTIVE_STATUS';
    END IF;
END//

CREATE TRIGGER bi_user_technologies BEFORE INSERT ON user_technologies FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.technology_id AND cl_code = 'TECHNOLOGY') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_technologies.technology_id: not a value of list TECHNOLOGY';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.level_id AND cl_code = 'SKILL_LEVEL') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_technologies.level_id: not a value of list SKILL_LEVEL';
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
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.level_id AND cl_code = 'SKILL_LEVEL') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'user_technologies.level_id: not a value of list SKILL_LEVEL';
    END IF;
END//

CREATE TRIGGER bi_company_technologies BEFORE INSERT ON company_technologies FOR EACH ROW
BEGIN
    SET NEW.created    = COALESCE(NEW.created, UTC_TIMESTAMP(6));
    SET NEW.created_by = COALESCE(NEW.created_by, 0);
    SET NEW.updated    = COALESCE(NEW.updated, NEW.created);
    SET NEW.updated_by = COALESCE(NEW.updated_by, NEW.created_by);
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.technology_id AND cl_code = 'TECHNOLOGY') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'company_technologies.technology_id: not a value of list TECHNOLOGY';
    END IF;
    IF (SELECT COUNT(*) FROM company_technologies WHERE company_id = NEW.company_id) >= 30 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'company_technologies: a company has at most 30 technologies';
    END IF;
END//

CREATE TRIGGER bu_company_technologies BEFORE UPDATE ON company_technologies FOR EACH ROW
BEGIN
    SET NEW.created = OLD.created;
    SET NEW.created_by = OLD.created_by;
    IF NEW.updated <=> OLD.updated THEN
        SET NEW.updated = UTC_TIMESTAMP(6);
        IF NEW.updated_by <=> OLD.updated_by THEN SET NEW.updated_by = 0; END IF;
    END IF;
    SET NEW.updated_by = COALESCE(NEW.updated_by, 0);
    IF NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.technology_id AND cl_code = 'TECHNOLOGY') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'company_technologies.technology_id: not a value of list TECHNOLOGY';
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
    IF NEW.min_level_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.min_level_id AND cl_code = 'SKILL_LEVEL') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'job_posting_technologies.min_level_id: not a value of list SKILL_LEVEL';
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
    IF NEW.min_level_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM code_list_values WHERE id = NEW.min_level_id AND cl_code = 'SKILL_LEVEL') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'job_posting_technologies.min_level_id: not a value of list SKILL_LEVEL';
    END IF;
END//

DELIMITER ;
