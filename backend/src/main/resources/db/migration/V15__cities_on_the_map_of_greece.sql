-- V15__cities_on_the_map_of_greece.sql
-- Ο χάρτης της αρχικής έχει πλέον την Ελλάδα στο φόντο (αίτημα χρήστη 10/12): οι πόλεις πάνε
-- στις πραγματικές τους θέσεις πάνω της. Οι θέσεις βγαίνουν από τις γεωγραφικές συντεταγμένες με
-- την προβολή του frontend (shared/greece-map.ts, toMap):
--   x = 43 + (μήκος - 19.6) × 36,   y = 12 + (41.75 - πλάτος) × 46
--
-- Μόνο δεδομένα, όχι σχήμα. Αλλάζει μόνο όσες πόλεις έχουν ακόμη τη θέση του V14: μια θέση που
-- άλλαξε ήδη ο admin μένει όπως είναι.

UPDATE code_list_values SET map_x = 192, map_y = 185 WHERE ucode = 'CITY_ATHENS'       AND map_x = 272 AND map_y = 272;
UPDATE code_list_values SET map_x = 163, map_y = 63  WHERE ucode = 'CITY_THESSALONIKI' AND map_x = 233 AND map_y = 76;
UPDATE code_list_values SET map_x = 120, map_y = 173 WHERE ucode = 'CITY_PATRAS'       AND map_x = 150 AND map_y = 252;
UPDATE code_list_values SET map_x = 242, map_y = 307 WHERE ucode = 'CITY_HERAKLION'    AND map_x = 330 AND map_y = 312;
UPDATE code_list_values SET map_x = 145, map_y = 109 WHERE ucode = 'CITY_LARISSA'      AND map_x = 196 AND map_y = 150;
UPDATE code_list_values SET map_x = 88,  map_y = 108 WHERE ucode = 'CITY_IOANNINA'     AND map_x = 104 AND map_y = 146;
