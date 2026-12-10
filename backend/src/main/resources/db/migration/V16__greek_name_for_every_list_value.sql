-- V16__greek_name_for_every_list_value.sql
-- Κάθε τιμή λίστας έχει δύο ονόματα, όχι μόνο οι πόλεις (απόφαση χρήστη 10/12): «Όνομα (ENG)» =
-- description και «Όνομα (GR)» = description_el. Η οθόνη δείχνει αυτό της γλώσσας της· ένα κενό
-- ελληνικό όνομα δείχνει το αγγλικό.
--
-- Μόνο σχόλιο και δεδομένα, όχι νέα στήλη: το description_el υπάρχει από το V14. Συμπληρώνει μόνο
-- όσα είναι ακόμη κενά, οπότε ό,τι έγραψε ήδη ο admin μένει. Οι λέξεις είναι ίδιες με τις
-- μεταφράσεις της οθόνης (messages.el.ts), όπου υπάρχουν.

ALTER TABLE code_list_values
    MODIFY COLUMN description VARCHAR(200) NOT NULL COMMENT 'English name of the value, shown when the screen is in English',
    MODIFY COLUMN description_el VARCHAR(200) NULL COMMENT 'Greek name of the value, shown when the screen is in Greek; empty = description';

UPDATE code_list_values v
JOIN (
              SELECT 'ACC_ACTIVE' AS ucode, 'Ενεργός' AS name_el
    UNION ALL SELECT 'ACC_INACTIVE', 'Ανενεργός'
    UNION ALL SELECT 'ACC_PENDING', 'Σε αναμονή επιβεβαίωσης'
    UNION ALL SELECT 'ACC_LOCKED', 'Κλειδωμένος'
    UNION ALL SELECT 'ROLE_CANDIDATE', 'Υποψήφιος'
    UNION ALL SELECT 'ROLE_RECRUITER', 'Εργοδότης'
    UNION ALL SELECT 'ROLE_ADMIN', 'Διαχειριστής'
    UNION ALL SELECT 'APPL_SUBMITTED', 'Υποβλήθηκε'
    UNION ALL SELECT 'APPL_SCREENING', 'Αξιολόγηση'
    UNION ALL SELECT 'APPL_INTERVIEW', 'Συνέντευξη'
    UNION ALL SELECT 'APPL_OFFERED', 'Πρόταση'
    UNION ALL SELECT 'APPL_HIRED', 'Προσλήφθηκε'
    UNION ALL SELECT 'APPL_DECLINED', 'Η πρόταση απορρίφθηκε'
    UNION ALL SELECT 'APPL_REJECTED', 'Απορρίφθηκε'
    UNION ALL SELECT 'APPL_WITHDRAWN', 'Αποσύρθηκε'
    UNION ALL SELECT 'EMP_FULL_TIME', 'Πλήρης απασχόληση'
    UNION ALL SELECT 'EMP_PART_TIME', 'Μερική απασχόληση'
    UNION ALL SELECT 'EMP_CONTRACTOR', 'Εξωτερικός συνεργάτης'
    UNION ALL SELECT 'EMP_FREELANCER', 'Ελεύθερος επαγγελματίας'
    UNION ALL SELECT 'EMP_UNEMPLOYED', 'Αναζητώ εργασία'
    UNION ALL SELECT 'EMP_STUDENT', 'Φοιτητής / φοιτήτρια'
    UNION ALL SELECT 'ET_FULL_TIME', 'Πλήρης απασχόληση'
    UNION ALL SELECT 'ET_PART_TIME', 'Μερική απασχόληση'
    UNION ALL SELECT 'ET_INTERNSHIP', 'Πρακτική άσκηση'
    UNION ALL SELECT 'CAT_BACKEND', 'Backend'
    UNION ALL SELECT 'CAT_FRONTEND', 'Frontend'
    UNION ALL SELECT 'CAT_FULL_STACK', 'Full Stack'
    UNION ALL SELECT 'CAT_MOBILE', 'Εφαρμογές κινητών'
    UNION ALL SELECT 'CAT_DATA_AI', 'Δεδομένα & AI'
    UNION ALL SELECT 'CAT_DEVOPS_CLOUD', 'DevOps & Cloud'
    UNION ALL SELECT 'CAT_QA_TESTING', 'Έλεγχος ποιότητας (QA)'
    UNION ALL SELECT 'CAT_UI_UX_DESIGN', 'Σχεδιασμός UI/UX'
    UNION ALL SELECT 'CAT_CYBERSECURITY', 'Κυβερνοασφάλεια'
    UNION ALL SELECT 'CAT_PROJECT_MANAGEMENT', 'Διαχείριση έργων'
    UNION ALL SELECT 'CAT_IT_SUPPORT', 'Τεχνική υποστήριξη'
    UNION ALL SELECT 'JOB_DRAFT', 'Πρόχειρη'
    UNION ALL SELECT 'JOB_OPEN', 'Ανοιχτή'
    UNION ALL SELECT 'JOB_FILLED', 'Καλύφθηκε'
    UNION ALL SELECT 'JOB_CLOSED', 'Έκλεισε'
    UNION ALL SELECT 'LOGIN_OK', 'Επιτυχής σύνδεση'
    UNION ALL SELECT 'LOGIN_FAIL', 'Αποτυχημένη σύνδεση'
    UNION ALL SELECT 'LOGOUT', 'Αποσύνδεση'
    UNION ALL SELECT 'SIGNUP', 'Εγγραφή'
    UNION ALL SELECT 'PASSWORD_RESET', 'Νέος κωδικός πρόσβασης'
    UNION ALL SELECT 'VER_SIGNUP', 'Εγγραφή'
    UNION ALL SELECT 'VER_PASSWORD_RESET', 'Νέος κωδικός πρόσβασης'
    UNION ALL SELECT 'WM_ON_SITE', 'Στο γραφείο'
    UNION ALL SELECT 'WM_HYBRID', 'Υβριδικά'
    UNION ALL SELECT 'WM_REMOTE', 'Εξ αποστάσεως'
) AS greek ON greek.ucode = v.ucode
SET v.description_el = greek.name_el
WHERE v.description_el IS NULL;
