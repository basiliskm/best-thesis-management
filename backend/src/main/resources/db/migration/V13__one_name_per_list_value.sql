-- V13__one_name_per_list_value.sql
-- Ένα όνομα ανά τιμή λίστας (απόφαση χρήστη 10/12): το ελληνικό όνομα του V12 φεύγει. Το όνομα
-- (description) φαίνεται ίδιο σε όλες τις γλώσσες, όπως το γράφει ο admin· οι αρχικές τιμές
-- μένουν στα αγγλικά (Full-time, Athens…).
--
-- Νέο migration και όχι αλλαγή του V12, γιατί το V12 έχει ήδη τρέξει (checksum του Flyway).

ALTER TABLE code_list_values
    DROP COLUMN description_el,
    MODIFY COLUMN description VARCHAR(200) NOT NULL COMMENT 'Name of the value, shown as it is in every language';
