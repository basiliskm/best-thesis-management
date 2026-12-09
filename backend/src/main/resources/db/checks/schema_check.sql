WITH
tbl AS (
    SELECT table_name AS table_name, table_comment AS table_comment
    FROM information_schema.tables
    WHERE table_schema = DATABASE()
      AND table_type = 'BASE TABLE'
      AND table_name <> 'flyway_schema_history'
),
col AS (
    SELECT c.table_name AS table_name, c.column_name AS column_name, c.column_type AS column_type,
           c.data_type AS data_type, c.datetime_precision AS datetime_precision,
           c.is_nullable AS is_nullable, c.column_key AS column_key, c.column_comment AS column_comment
    FROM information_schema.columns c
    JOIN tbl t ON t.table_name = c.table_name
    WHERE c.table_schema = DATABASE()
),
fk AS (
    SELECT k.table_name AS table_name, k.column_name AS column_name,
           k.referenced_table_name AS ref_table, k.referenced_column_name AS ref_column
    FROM information_schema.key_column_usage k
    JOIN tbl t ON t.table_name = k.table_name
    WHERE k.table_schema = DATABASE()
      AND k.referenced_table_name IS NOT NULL
),
trg AS (
    SELECT event_object_table AS table_name, trigger_name AS trigger_name,
           action_timing AS action_timing, event_manipulation AS event_manipulation,
           action_statement AS action_statement
    FROM information_schema.triggers
    WHERE trigger_schema = DATABASE()
),
-- οι στήλες που δείχνουν σε λίστα, με τη λίστα που γράφει το σχόλιό τους
lst AS (
    SELECT c.table_name AS table_name, c.column_name AS column_name, c.column_comment AS column_comment,
           REGEXP_SUBSTR(c.column_comment, '(?<=List: )[A-Z_]+') AS list_code
    FROM col c
    JOIN fk f ON f.table_name = c.table_name AND f.column_name = c.column_name
    WHERE f.ref_table = 'code_list_values'
),
audit_col AS (
    SELECT 'created' AS column_name UNION ALL SELECT 'created_by' UNION ALL
    SELECT 'updated' UNION ALL SELECT 'updated_by'
),
trigger_kind AS (
    SELECT 'INSERT' AS event_manipulation, 'bi_' AS prefix UNION ALL
    SELECT 'UPDATE', 'bu_'
)

-- σχόλια
SELECT 'TABLE_WITHOUT_COMMENT' AS problem, t.table_name AS table_name, CAST(NULL AS CHAR(64)) AS column_name,
       CAST(NULL AS CHAR(255)) AS detail
FROM tbl t
WHERE COALESCE(t.table_comment, '') = ''

UNION ALL
SELECT 'COLUMN_WITHOUT_COMMENT', c.table_name, c.column_name, NULL
FROM col c
WHERE COALESCE(c.column_comment, '') = ''

UNION ALL
SELECT 'PK_COMMENT', c.table_name, c.column_name, 'must start with: Primary key'
FROM col c
WHERE c.column_key = 'PRI' AND c.column_comment NOT LIKE 'Primary key%'

UNION ALL
SELECT 'FK_COMMENT', f.table_name, f.column_name, CONCAT('must start with: FK -> ', UPPER(f.ref_table), '.')
FROM fk f
JOIN col c ON c.table_name = f.table_name AND c.column_name = f.column_name
WHERE LEFT(c.column_comment, CHAR_LENGTH(f.ref_table) + 7) <> CONCAT('FK -> ', UPPER(f.ref_table), '.')

UNION ALL
SELECT 'FK_COMMENT_WITHOUT_FK', c.table_name, c.column_name, 'the comment says FK, the table has none'
FROM col c
WHERE c.column_comment LIKE 'FK -> %'
  AND NOT EXISTS (SELECT 1 FROM fk f WHERE f.table_name = c.table_name AND f.column_name = c.column_name)

UNION ALL
SELECT 'FLAG_COMMENT', c.table_name, c.column_name, 'a 0/1 flag must end with: (1: YES, 0: NO)'
FROM col c
WHERE c.column_type = 'tinyint(1)' AND c.column_comment NOT LIKE '%(1: YES, 0: NO)%'

-- audit πεδία
UNION ALL
SELECT 'MISSING_AUDIT_COLUMN', t.table_name, a.column_name, NULL
FROM tbl t
CROSS JOIN audit_col a
WHERE NOT EXISTS (SELECT 1 FROM col c WHERE c.table_name = t.table_name AND c.column_name = a.column_name)

UNION ALL
SELECT 'AUDIT_COLUMN_TYPE', c.table_name, c.column_name,
       CONCAT(c.column_type, IF(c.is_nullable = 'YES', ' NULL', ' NOT NULL'))
FROM col c
WHERE (c.column_name IN ('created', 'updated')
       AND NOT (c.data_type = 'datetime' AND c.datetime_precision = 6 AND c.is_nullable = 'NO'))
   OR (c.column_name IN ('created_by', 'updated_by')
       AND NOT (c.data_type = 'bigint' AND c.is_nullable = 'NO'))

UNION ALL
SELECT 'AUDIT_COLUMN_WITHOUT_FK', c.table_name, c.column_name, 'needs FK -> users(id)'
FROM col c
WHERE c.column_name IN ('created_by', 'updated_by')
  AND NOT EXISTS (SELECT 1 FROM fk f
                  WHERE f.table_name = c.table_name AND f.column_name = c.column_name
                    AND f.ref_table = 'users' AND f.ref_column = 'id')

-- triggers
UNION ALL
SELECT 'MISSING_TRIGGER', t.table_name, NULL, CONCAT(k.prefix, t.table_name)
FROM tbl t
CROSS JOIN trigger_kind k
WHERE NOT EXISTS (SELECT 1 FROM trg g
                  WHERE g.table_name = t.table_name
                    AND g.trigger_name = CONCAT(k.prefix, t.table_name)
                    AND g.action_timing = 'BEFORE'
                    AND g.event_manipulation = k.event_manipulation)

UNION ALL
SELECT 'TRIGGER_WITHOUT_AUDIT', g.table_name, NULL, g.trigger_name
FROM trg g
WHERE g.trigger_name IN (CONCAT('bi_', g.table_name), CONCAT('bu_', g.table_name))
  AND (INSTR(g.action_statement, 'NEW.created_by') = 0 OR INSTR(g.action_statement, 'NEW.updated_by') = 0)

-- λίστες
UNION ALL
SELECT 'ENUM_COLUMN', c.table_name, c.column_name, 'use an id -> code_list_values instead'
FROM col c
WHERE c.data_type IN ('enum', 'set')

UNION ALL
SELECT 'CHECK_WITH_TEXT_LIST', tc.table_name, NULL, CONCAT(cc.constraint_name, ': use an id -> code_list_values instead')
FROM information_schema.check_constraints cc
JOIN information_schema.table_constraints tc
  ON tc.constraint_schema = cc.constraint_schema AND tc.constraint_name = cc.constraint_name
 AND tc.constraint_type = 'CHECK'
WHERE cc.constraint_schema = DATABASE()
  AND cc.check_clause REGEXP ' in \\(.*'''

UNION ALL
SELECT 'LIST_COMMENT', l.table_name, l.column_name,
       'must look like: FK -> CODE_LIST_VALUES. List: <CODE> (<description>). Values: ...'
FROM lst l
WHERE l.list_code IS NULL
   OR l.column_comment NOT LIKE 'FK -> CODE_LIST_VALUES. List: % (%). Values: %'

UNION ALL
SELECT 'LIST_UNKNOWN', l.table_name, l.column_name, CONCAT('no list ', l.list_code, ' in code_list')
FROM lst l
WHERE l.list_code IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM code_list cl WHERE cl.code = l.list_code)

UNION ALL
SELECT 'LIST_NOT_CHECKED_BY_TRIGGER', l.table_name, l.column_name, CONCAT(k.prefix, l.table_name)
FROM lst l
CROSS JOIN trigger_kind k
WHERE l.list_code IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM trg g
                  WHERE g.table_name = l.table_name
                    AND g.trigger_name = CONCAT(k.prefix, l.table_name)
                    AND INSTR(g.action_statement, CONCAT('NEW.', l.column_name)) > 0
                    AND INSTR(g.action_statement, CONCAT('cl_code = ''', l.list_code, '''')) > 0)

UNION ALL
SELECT 'LIST_WITHOUT_VALUES', 'code_list', NULL, cl.code
FROM code_list cl
WHERE NOT EXISTS (SELECT 1 FROM code_list_values v WHERE v.cl_code = cl.code AND v.active = 1)

-- ο χρήστης system
UNION ALL
SELECT 'SYSTEM_USER_MISSING', 'users', NULL, 'the row id = 0 is missing'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM users WHERE id = 0)

UNION ALL
SELECT 'SYSTEM_USER_CAN_LOGIN', 'user_credentials', NULL, 'the system user (0) must have no login'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM user_credentials WHERE user_id = 0)

ORDER BY problem, table_name, column_name;
