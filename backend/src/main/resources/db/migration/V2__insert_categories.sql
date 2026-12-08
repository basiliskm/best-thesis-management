-- V2__insert_categories.sql
-- Οι αρχικές κατηγορίες θέσεων. Ο ADMIN προσθέτει όσες λείπουν από την εφαρμογή.
-- Τα ονόματα είναι οι όροι της αγοράς, που γράφονται ίδια σε ελληνικά και αγγλικά.
INSERT INTO categories (name) VALUES
    ('Backend'),
    ('Frontend'),
    ('Full Stack'),
    ('Mobile'),
    ('Data & AI'),
    ('DevOps & Cloud'),
    ('QA & Testing'),
    ('UI/UX Design'),
    ('Cybersecurity'),
    ('Project Management'),
    ('IT Support');
