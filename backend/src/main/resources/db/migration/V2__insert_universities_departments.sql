-- V2__insert_universities_departments.sql
-- Δεδομένα αναφοράς. Τα ids δεν γράφονται καρφωτά: τα τμήματα βρίσκουν το πανεπιστήμιο από το όνομα.

INSERT INTO universities (name) VALUES
    ('Athens University of Economics and Business'),
    ('University of Peloponnese');

INSERT INTO departments (name, university_id)
SELECT d.name, u.id
FROM (
    SELECT 'Informatics' AS name, 'Athens University of Economics and Business' AS university
    UNION ALL SELECT 'Management Science and Technology', 'Athens University of Economics and Business'
    UNION ALL SELECT 'Statistics', 'Athens University of Economics and Business'
    UNION ALL SELECT 'Informatics and Telecommunications', 'University of Peloponnese'
    UNION ALL SELECT 'Digital Systems', 'University of Peloponnese'
) d
JOIN universities u ON u.name = d.university;
