-- V22__ai_technologies.sql
-- Ομάδα «AI» στις τεχνολογίες (αίτημα χρήστη 11/12): ο υποψήφιος δηλώνει AI agents και εργαλεία
-- με τον ίδιο βαθμό 1–10. Μόνο δεδομένα: η ομάδα είναι τιμή του TECH_GROUP και τα εργαλεία τιμές
-- του TECHNOLOGY, άρα τα αλλάζει ο admin όπως τις υπόλοιπες.

INSERT INTO code_list_values (cl_code, ucode, description, description_el, icon, display_order) VALUES
    ('TECH_GROUP', 'TG_AI', 'AI', 'AI', 'robot', 50);

-- Η ομάδα βρίσκεται με το ucode της, όχι με id: τα id διαφέρουν από βάση σε βάση.
INSERT INTO code_list_values (cl_code, ucode, description, description_el, parent_id, display_order)
SELECT 'TECHNOLOGY', t.ucode, t.name, t.name, g.id, t.display_order
FROM (
              SELECT 'TECH_CLAUDE' AS ucode, 'Claude' AS name, 710 AS display_order
    UNION ALL SELECT 'TECH_CHATGPT',        'ChatGPT',        720
    UNION ALL SELECT 'TECH_GITHUB_COPILOT', 'GitHub Copilot', 730
    UNION ALL SELECT 'TECH_CURSOR',         'Cursor',         740
    UNION ALL SELECT 'TECH_GEMINI',         'Gemini',         750
) t
JOIN code_list_values g ON g.ucode = 'TG_AI';
