# BeST 2 — Domain Model και εύρος (πρόταση, 07/12/2026)

Τελική εργασία Coding Factory 10. Το BeST, η πτυχιακή μου σε Oracle APEX
(`github.com/basiliskm/apex-thesis-management`), ξαναχτίζεται ως
**Spring Boot 4 (REST) + Angular**, με τις απαιτήσεις του μαθήματος:

| απαίτηση (PDF) | πού καλύπτεται |
| --- | --- |
| Domain model (DDD), ΒΔ από το μοντέλο | §2–§4: aggregates με κανόνες· σχήμα με JPA entities + Flyway |
| Repository / Service / Controller, REST | backend στο πρότυπο του `eduapp10-pro` |
| Angular στο frontend | `frontend/`, στο πρότυπο του `cf10-frontend` |
| Authentication / Authorization σε backend ΚΑΙ frontend | JWT + ρόλοι στο Spring Security· guards, interceptor και ορατότητα ανά ρόλο στο Angular |
| Swagger | springdoc-openapi |
| Tests | JUnit 5 + Mockito (services), `@DataJpaTest`, MockMvc (controllers), συλλογή Postman |
| README: αρχιτεκτονική, build, deploy | `README.md` + docker-compose |
| Παράδοση | txt με link GitHub, **έως 10/2/2027** |

---

## 1. Τι λύνει

Ο φοιτητής βρίσκει θέμα πτυχιακής, κάνει αίτηση σε καθηγητή, η αίτηση
εγκρίνεται, ο φοιτητής δουλεύει και υποβάλλει παραδοτέα, ο καθηγητής
αξιολογεί και βαθμολογεί. Κάθε βήμα αφήνει ιστορικό.

## 2. Bounded contexts

| context | περιεχόμενο | στο MVP |
| --- | --- | --- |
| **Identity & Access** | χρήστες, ρόλοι, login/register, JWT | ναι |
| **Topics** (κατάλογος θεμάτων) | θέματα καθηγητών, προτάσεις φοιτητών | ναι |
| **Supervision** (η πτυχιακή) | αίτηση → έγκριση → υλοποίηση → αξιολόγηση → βαθμός | ναι — **η καρδιά** |
| **Meetings** | ραντεβού φοιτητή–επιβλέποντα | αν μείνει χρόνος |
| Messaging, chatbot, email verification | — | **όχι** (υπάρχουν στο APEX· εδώ θα φούσκωναν το εύρος) |

## 3. Aggregates και κανόνες

### 3.1 `User` (Identity & Access)

- `email` (μοναδικό, value object `Email`), `passwordHash` (BCrypt), `role`,
  `active`, `firstName`, `lastName`.
- Ρόλοι: **STUDENT**, **PROFESSOR**, **ADMIN**.
- Προφίλ ανά ρόλο: `StudentProfile` (αριθμός μητρώου, τμήμα),
  `ProfessorProfile` (βαθμίδα, τμήμα).
- `Department` / `University`: δεδομένα αναφοράς (lookup), όπως τα
  `regions` του eduapp10-pro.

Κανόνες:
- ο ADMIN ενεργοποιεί/απενεργοποιεί χρήστες και δημιουργεί καθηγητές·
- ο φοιτητής κάνει μόνος του εγγραφή (register).

### 3.2 `ThesisTopic` (Topics)

- `title`, `description`, `supervisor` (PROFESSOR), `department`,
  `academicYear`, `maxStudents` (συνήθως 1), `status`.
- `origin`: `CATALOGUE` (το έγραψε καθηγητής) ή `STUDENT_PROPOSAL`
  (το πρότεινε φοιτητής — το «χειρόγραφο θέμα» του APEX).
- Status: `DRAFT → OPEN → ASSIGNED → ARCHIVED`.

Κανόνες:
- μόνο ο επιβλέπων αλλάζει το θέμα του·
- θέμα με ενεργή πτυχιακή **δεν** αρχειοθετείται ούτε σβήνεται·
- ένα θέμα γίνεται `ASSIGNED` όταν εγκριθούν τόσες αιτήσεις όσες το `maxStudents`.

### 3.3 `Thesis` (Supervision) — το κεντρικό aggregate

Στο APEX ήταν `REQUESTS` + `REQUEST_STATUS` + `REQUEST_PAPERS`. Εδώ είναι
**ένα aggregate root με δύο εσωτερικές οντότητες**:

```
Thesis (root)
├── student, supervisor, topic, grade, status
├── StatusChange[]    ιστορικό: από → σε, ποιος, πότε, σχόλιο
└── Submission[]      παραδοτέα: αρχείο, έκδοση, ημερομηνία, σχόλιο αξιολόγησης
```

Η ροή καταστάσεων (state machine, μέσα στο ίδιο το entity, όχι σε `if`
σκορπισμένα στα services):

```
            approve                 submit              complete(grade)
REQUESTED ─────────► IN_PROGRESS ─────────► UNDER_REVIEW ─────────────► COMPLETED
    │                     ▲                      │
    │ reject / withdraw   └──── requestChanges ──┘
    ▼
REJECTED / WITHDRAWN
```

| μετάβαση | ποιος | κανόνας |
| --- | --- | --- |
| `request` | STUDENT | κανένας φοιτητής με δεύτερη ενεργή πτυχιακή· το θέμα πρέπει να είναι `OPEN` |
| `approve` / `reject` | ο **επιβλέπων** της | μόνο από `REQUESTED`· με την έγκριση, οι άλλες αιτήσεις του ίδιου φοιτητή απορρίπτονται |
| `withdraw` | ο φοιτητής της | μόνο πριν την έγκριση |
| `submit` | ο φοιτητής της | μόνο από `IN_PROGRESS`· μαζί με αρχείο |
| `requestChanges` | ο επιβλέπων | μόνο από `UNDER_REVIEW`· σχόλιο υποχρεωτικό |
| `complete` | ο επιβλέπων | μόνο από `UNDER_REVIEW`· βαθμός 0–10, ≥ 5 |

Κάθε μετάβαση γράφει `StatusChange` **μέσα στην ίδια συναλλαγή**. Λάθος
μετάβαση → domain exception → HTTP 409 μέσω του `ErrorHandler`.

### 3.4 `Meeting` (προαιρετικό)

`thesis`, `proposedBy`, `startsAt`, `durationMinutes`, `status`
(`PROPOSED → ACCEPTED / DECLINED / CANCELLED`). Το αποδέχεται μόνο η άλλη πλευρά.

## 4. Βάση (σχέδιο)

MySQL 8 (όπως το eduapp10-pro), σχήμα με **Flyway** από τα entities.

```
users ─┬─ student_profiles ── departments ── universities
       └─ professor_profiles ─┘
thesis_topics ── users (supervisor), departments
theses ── users (student, supervisor), thesis_topics
  ├── thesis_status_changes
  └── thesis_submissions        (αρχείο στο δίσκο ή BLOB — §7)
meetings ── theses
```

Audit πεδία (`created_at`, `updated_at`, `created_by`) σε όλα, με
`@CreatedDate` / `AbstractEntity`, όπως στο μάθημα.

## 5. REST API (πρώτη εκδοχή)

| | endpoint | ρόλος |
| --- | --- | --- |
| auth | `POST /api/auth/register`, `POST /api/auth/login` | όλοι |
| θέματα | `GET /api/topics` (φίλτρα, σελιδοποίηση), `GET /api/topics/{id}` | όλοι οι συνδεδεμένοι |
| | `POST/PUT /api/topics`, `POST /api/topics/{id}/archive` | PROFESSOR (δικά του) |
| | `POST /api/topics/proposals` | STUDENT |
| πτυχιακές | `POST /api/theses` (αίτηση) | STUDENT |
| | `GET /api/theses/mine` | STUDENT / PROFESSOR |
| | `POST /api/theses/{id}/approve` · `/reject` · `/withdraw` · `/request-changes` · `/complete` | κατά §3.3 |
| | `POST /api/theses/{id}/submissions` (multipart) · `GET …/submissions/{sid}/file` | κατά §3.3 |
| | `GET /api/theses/{id}/history` | οι δύο πλευρές + ADMIN |
| admin | `GET/PUT /api/users`, `POST /api/users/professors` | ADMIN |

Ενέργειες ως **ρήματα του domain** (`/approve`), όχι γενικό `PUT status` —
έτσι ο κανόνας ζει σε μία μέθοδο του `Thesis` και φαίνεται στο Swagger.

## 6. Angular (οθόνες)

- Login / Register
- **Φοιτητής:** κατάλογος θεμάτων (αναζήτηση, φίλτρα) → αίτηση· «Η πτυχιακή μου»
  με timeline 5 βημάτων (όπως στο APEX), υποβολή παραδοτέου, ιστορικό
- **Καθηγητής:** τα θέματά μου (CRUD)· εισερχόμενες αιτήσεις· οι πτυχιακές
  που επιβλέπω → αξιολόγηση / βαθμός
- **Admin:** χρήστες, καθηγητές, τμήματα
- Τεχνικά: `AuthService` + JWT στο `localStorage`, `HttpInterceptor`,
  route guards ανά ρόλο, Angular Material

## 7. Ανοιχτά (θέλουν απόφαση)

1. **Repo:** ένα repo με `backend/` + `frontend/` (μονό link στην παράδοση) — πρόταση: ναι.
   Όνομα; πρόταση `best-thesis-management`.
2. **Αρχεία παραδοτέων:** στο δίσκο (volume στο Docker) ή BLOB στη βάση. Πρόταση: δίσκος.
3. **Meetings** μέσα ή έξω από το MVP.
4. Γλώσσα UI: ελληνικά, αγγλικά ή και τα δύο (i18n).

## 8. Χρονοδιάγραμμα (≈ 9 εβδομάδες)

| εβδομάδα | τι |
| --- | --- |
| 1 (7–13/12) | αποφάσεις §7, σκελετός backend + Flyway + Docker MySQL, entities |
| 2 | Identity: register/login/JWT, ρόλοι, Swagger |
| 3 | Topics: repository/service/controller + tests |
| 4–5 | Thesis aggregate + state machine + παραδοτέα + tests |
| 6 | σκελετός Angular, login, guards, interceptor |
| 7 | οθόνες φοιτητή |
| 8 | οθόνες καθηγητή + admin |
| 9 (έως 10/2) | Postman, README (αρχιτεκτονική, build, deploy), docker-compose, καθάρισμα |

Οι γιορτές πέφτουν στις εβδομάδες 3–4: το πρόγραμμα έχει περιθώριο μίας εβδομάδας.
