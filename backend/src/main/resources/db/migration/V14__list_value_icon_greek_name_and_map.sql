-- V14__list_value_icon_greek_name_and_map.sql
-- Τρία στοιχεία μιας τιμής λίστας που τα ορίζει ο admin (αιτήματα χρήστη 10/12). Κάθε λίστα
-- χρησιμοποιεί όσα τη χρειάζονται· οι υπόλοιπες τα αφήνουν κενά:
--
--   * icon: το εικονίδιο. Σήμερα μόνο οι ειδικότητες (JOB_CATEGORY), στις κάρτες της αρχικής και
--     της εγγραφής. Η βάση κρατά το κλειδί (π.χ. 'server')· τα σχέδια είναι στο frontend
--     (shared/category-icons.ts). Άγνωστο ή κενό κλειδί = το αστέρι.
--   * description_el: το ελληνικό όνομα. Μόνο οι πόλεις (CITY): στα ελληνικά «Αθήνα», στα αγγλικά
--     «Athens». Οι άλλες λίστες έχουν ένα όνομα, ίδιο σε όλες τις γλώσσες (V13).
--   * map_x, map_y: η θέση της πόλης στον χάρτη της αρχικής, σε μονάδες του σχεδίου του
--     (viewBox 400 × 340). Ο admin τη δείχνει με κλικ πάνω στον ίδιο χάρτη.

ALTER TABLE code_list_values
    ADD COLUMN description_el VARCHAR(200) NULL COMMENT 'Greek name, used by the cities: shown when the screen is in Greek; empty = description' AFTER description,
    ADD COLUMN icon VARCHAR(40) NULL COMMENT 'Icon of the value on the screen: a key of the icon set of the frontend, e.g. server; empty = the default star' AFTER description_el,
    ADD COLUMN map_x INT NULL COMMENT 'Position of a city on the home map, from the left, in units of its 400 x 340 drawing; empty = not on the map' AFTER icon,
    ADD COLUMN map_y INT NULL COMMENT 'Position of a city on the home map, from the top, in units of its 400 x 340 drawing; empty = not on the map' AFTER map_x,
    ADD CONSTRAINT ck_code_list_values_icon CHECK (icon REGEXP '^[a-z0-9-]{1,40}$'),
    -- Και οι δύο συντεταγμένες ή καμία. Τα IS NOT NULL χρειάζονται: με μία κενή, το BETWEEN βγαίνει
    -- NULL και ένα CHECK με NULL περνά.
    ADD CONSTRAINT ck_code_list_values_map CHECK ((map_x IS NULL AND map_y IS NULL)
        OR (map_x IS NOT NULL AND map_y IS NOT NULL AND map_x BETWEEN 0 AND 400 AND map_y BETWEEN 0 AND 340));

-- Τα εικονίδια που ως τώρα έβρισκε το frontend από το ucode.
UPDATE code_list_values SET icon = 'server'    WHERE ucode = 'CAT_BACKEND';
UPDATE code_list_values SET icon = 'browser'   WHERE ucode = 'CAT_FRONTEND';
UPDATE code_list_values SET icon = 'layers'    WHERE ucode = 'CAT_FULL_STACK';
UPDATE code_list_values SET icon = 'phone'     WHERE ucode = 'CAT_MOBILE';
UPDATE code_list_values SET icon = 'chart'     WHERE ucode = 'CAT_DATA_AI';
UPDATE code_list_values SET icon = 'cloud'     WHERE ucode = 'CAT_DEVOPS_CLOUD';
UPDATE code_list_values SET icon = 'check'     WHERE ucode = 'CAT_QA_TESTING';
UPDATE code_list_values SET icon = 'pen'       WHERE ucode = 'CAT_UI_UX_DESIGN';
UPDATE code_list_values SET icon = 'shield'    WHERE ucode = 'CAT_CYBERSECURITY';
UPDATE code_list_values SET icon = 'clipboard' WHERE ucode = 'CAT_PROJECT_MANAGEMENT';
UPDATE code_list_values SET icon = 'headset'   WHERE ucode = 'CAT_IT_SUPPORT';

-- Οι πόλεις: ελληνικό όνομα και θέση. Αθήνα, Θεσσαλονίκη και Πάτρα στις θέσεις που είχε ως τώρα
-- ο χάρτης· οι άλλες κατά προσέγγιση (η Κρήτη δεν χωρά στο σχέδιο, οπότε το Ηράκλειο μπαίνει κάτω δεξιά).
UPDATE code_list_values SET description_el = 'Αθήνα',       map_x = 272, map_y = 272 WHERE ucode = 'CITY_ATHENS';
UPDATE code_list_values SET description_el = 'Θεσσαλονίκη', map_x = 233, map_y = 76  WHERE ucode = 'CITY_THESSALONIKI';
UPDATE code_list_values SET description_el = 'Πάτρα',       map_x = 150, map_y = 252 WHERE ucode = 'CITY_PATRAS';
UPDATE code_list_values SET description_el = 'Ηράκλειο',    map_x = 330, map_y = 312 WHERE ucode = 'CITY_HERAKLION';
UPDATE code_list_values SET description_el = 'Λάρισα',      map_x = 196, map_y = 150 WHERE ucode = 'CITY_LARISSA';
UPDATE code_list_values SET description_el = 'Ιωάννινα',    map_x = 104, map_y = 146 WHERE ucode = 'CITY_IOANNINA';
