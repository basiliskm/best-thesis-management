# Workshop Hub — Domain Model και εύρος (πρόταση, 08/12/2026)

Τελική εργασία Coding Factory 10. Πλατφόρμα για **σεμινάρια και εργαστήρια**:
ο οργανωτής δημοσιεύει εκδηλώσεις με περιορισμένες θέσεις, οι συμμετέχοντες
εγγράφονται, όταν γεμίσει μπαίνουν σε **λίστα αναμονής**, την ημέρα της
εκδήλωσης γίνεται **check-in**, και όσοι παρακολούθησαν παίρνουν **βεβαίωση**.

**Spring Boot 4 (REST) + Angular**, με τις απαιτήσεις του μαθήματος:

| απαίτηση (PDF) | πού καλύπτεται |
| --- | --- |
| Domain model (DDD), ΒΔ από το μοντέλο | §2–§4: aggregates με κανόνες· σχήμα με JPA entities + Flyway |
| Repository / Service / Controller, REST | backend στο πρότυπο του `eduapp10-pro` |
| Angular στο frontend | `frontend/`, στο πρότυπο του `cf10-frontend` |
| Authentication / Authorization σε backend ΚΑΙ frontend | JWT + ρόλοι στο Spring Security· guards, interceptor και ορατότητα ανά ρόλο στο Angular |
| Swagger | springdoc-openapi |
| Tests | JUnit 5 + Mockito, `@DataJpaTest` με Testcontainers, MockMvc, συλλογή Postman |
| README: αρχιτεκτονική, build, deploy | `README.md` + docker-compose |
| Παράδοση | txt με link GitHub, **έως 10/2/2027** |

---

## 1. Τι λύνει

Ένας οργανισμός (σχολή, κοινότητα, εταιρεία) κάνει εργαστήρια με λίγες θέσεις.
Σήμερα οι εγγραφές μαζεύονται σε φόρμες και e-mail. Όταν κάποιος ακυρώνει, η θέση
μένει άδεια επειδή κανείς δεν θυμάται ποιος περίμενε. Την ημέρα της εκδήλωσης
δεν είναι σαφές ποιος ήρθε, και οι βεβαιώσεις γράφονται με το χέρι.

Η εφαρμογή κάνει αυτά τα τρία αυτόματα και με κανόνες: **η θέση που αδειάζει
πάει στον επόμενο της αναμονής, η παρουσία καταγράφεται, και βεβαίωση παίρνει
μόνο όποιος ήρθε.**

## 2. Bounded contexts

| context | περιεχόμενο | στο MVP |
| --- | --- | --- |
| **Identity & Access** | χρήστες, ρόλοι, login/register, JWT | ναι — **έτοιμο** |
| **Catalogue** | εκδηλώσεις, κατηγορίες, χώροι | ναι |
| **Registration** | εγγραφή → αναμονή → προαγωγή → check-in → βεβαίωση | ναι — **η καρδιά** |
| Αξιολόγηση εκδήλωσης, ποινή no-show, ειδοποιήσεις μέσα στην εφαρμογή | — | αν μείνει χρόνος (§8) |
| E-mail, πληρωμές, ημερολόγιο Google | — | **όχι** (θα φούσκωναν το εύρος) |

## 3. Aggregates και κανόνες

### 3.1 `User` (Identity & Access) — ήδη υλοποιημένο

Μένει όπως είναι: `email` (μοναδικό, κανονικοποιημένο), `passwordHash`
(BCrypt), `role`, `active`, `firstname`, `lastname`.

Ρόλοι:
- **ATTENDEE**: κάνει μόνος του εγγραφή (register)·
- **ORGANIZER**: τον δημιουργεί ο admin·
- **ADMIN**: ο πρώτος βγαίνει από το `.env`.

Τα `StudentProfile` / `ProfessorProfile` φεύγουν. Ο οργανωτής κρατά μόνο ένα
προαιρετικό `organization` (π.χ. «AUEB Coding Factory»).

### 3.2 Δεδομένα αναφοράς

- **`Category`**: Programming, Data, Design, Soft skills… Τη διαχειρίζεται ο ADMIN.
- **`Venue`**: όνομα, διεύθυνση, `capacity`. Τη διαχειρίζεται ο ADMIN.

### 3.3 `Event` (Catalogue + Registration) — το κεντρικό aggregate

```
Event (root)
├── title, description, category, organizer
├── format: IN_PERSON (με venue) | ONLINE (με onlineUrl)
├── startsAt, endsAt, registrationDeadline
├── capacity, waitlistEnabled
├── status, version            ← optimistic locking (§3.5)
└── Registration[]             εγγραφές: attendee, status, ticketCode, χρονοσφραγίδες
```

**Γιατί οι εγγραφές είναι ΜΕΣΑ στο Event και όχι δικό τους aggregate.** Ο
κανόνας «όχι πάνω από `capacity` επιβεβαιωμένοι» και η προαγωγή από την αναμονή
αφορούν **όλες** τις εγγραφές μιας εκδήλωσης μαζί. Το όριο συνέπειας είναι η
εκδήλωση, άρα η εκδήλωση είναι η ρίζα. Οι εκδηλώσεις έχουν δεκάδες εγγραφές,
όχι χιλιάδες, οπότε το φόρτωμά τους μαζί κοστίζει λίγο.

#### Καταστάσεις εκδήλωσης

```
          publish                 complete (μετά το endsAt)
DRAFT ─────────────► PUBLISHED ─────────────────────────► COMPLETED
                         │
                         │ cancel
                         ▼
                     CANCELLED
```

| ενέργεια | ποιος | κανόνας |
| --- | --- | --- |
| `create` / `update` | ο οργανωτής της | στο `DRAFT` όλα· στο `PUBLISHED` όχι αλλαγή ημερομηνίας ή μορφής, γιατί έχουν ήδη εγγραφεί άνθρωποι σε αυτήν |
| `publish` | ο οργανωτής της | `startsAt` στο μέλλον· `endsAt` > `startsAt`· `registrationDeadline` ≤ `startsAt`· venue υποχρεωτικό για `IN_PERSON`· `capacity` ≤ χωρητικότητα του venue |
| αλλαγή `capacity` | ο οργανωτής της | **ποτέ κάτω από τους επιβεβαιωμένους**· αν αυξηθεί, οι πρώτοι της αναμονής **προάγονται αμέσως** |
| `cancel` | ο οργανωτής της ή ο ADMIN | μόνο πριν το `startsAt`· όλες οι ενεργές εγγραφές γίνονται `CANCELLED` με αιτία `EVENT_CANCELLED` |
| `complete` | ο οργανωτής της | μόνο μετά το `endsAt`· οι επιβεβαιωμένοι χωρίς check-in γίνονται `NO_SHOW` |

Ο ίδιος χώρος **δεν** φιλοξενεί δύο δημοσιευμένες εκδηλώσεις που
επικαλύπτονται χρονικά. Ο κανόνας ελέγχεται στο `publish` με ένα ερώτημα στο
repository, γιατί αφορά πολλές εκδηλώσεις και άρα δεν χωρά μέσα σε μία.

#### Καταστάσεις εγγραφής

```
                  ┌────────── (γέμισε) ──────────┐
register ─────────┤                              ▼
                  ▼          προαγωγή       WAITLISTED
              CONFIRMED ◄────────────────────────┘
                  │  │
         checkIn  │  │ complete (χωρίς check-in)
                  ▼  ▼
           ATTENDED  NO_SHOW

CONFIRMED / WAITLISTED ── cancel ──► CANCELLED
```

| ενέργεια | ποιος | κανόνας |
| --- | --- | --- |
| `register` | ATTENDEE | μόνο σε `PUBLISHED`, πριν το `registrationDeadline`· όχι δεύτερη ενεργή εγγραφή στην ίδια εκδήλωση· ο οργανωτής δεν εγγράφεται στη δική του. Αν υπάρχει θέση → `CONFIRMED`· αν όχι και υπάρχει αναμονή → `WAITLISTED`· αλλιώς **409 `EVENT_FULL`** |
| `cancel` | ο συμμετέχων της | μόνο πριν το `startsAt`. Αν ακυρώσει **επιβεβαιωμένος**, ο **πρώτος της αναμονής** (κατά `registeredAt`) γίνεται `CONFIRMED` **στην ίδια συναλλαγή** |
| `checkIn` | ο οργανωτής | με τον `ticketCode` του συμμετέχοντα· μόνο `CONFIRMED`· μόνο από 1 ώρα πριν το `startsAt` ως το `endsAt` |
| βεβαίωση | ο συμμετέχων | μόνο `ATTENDED` **και** εκδήλωση `COMPLETED` |

Η **θέση στην αναμονή δεν αποθηκεύεται**. Βγαίνει από τη σειρά του
`registeredAt` ανάμεσα στους `WAITLISTED`, ώστε μια ακύρωση να μη χρειάζεται
επαναρίθμηση γραμμών. Η οθόνη απλώς δείχνει «Σε αναμονή · #3».

Ο σύνδεσμος της online εκδήλωσης (`onlineUrl`) φαίνεται **μόνο** στους
`CONFIRMED` / `ATTENDED` και στον οργανωτή, όχι σε όποιον βλέπει τον κατάλογο.

Κάθε παραβίαση πετά domain exception, που γίνεται HTTP 409 μέσω του `ErrorHandler`.

### 3.4 Ορατότητα (στον server, όπως το `visibleTo` των Topics)

| ποιος | τι βλέπει |
| --- | --- |
| ATTENDEE | `PUBLISHED` και `COMPLETED`, και όσες `CANCELLED` είχε εγγραφή |
| ORGANIZER | ό,τι βλέπει ο ATTENDEE, και **όλες** τις δικές του (και `DRAFT`) |
| ADMIN | όλες |

Εκδήλωση που ο χρήστης δεν δικαιούται να δει επιστρέφει **404**, όχι 403. Έτσι
δεν προδίδει ότι υπάρχει.

### 3.5 Η τελευταία θέση: ταυτόχρονες εγγραφές

Δύο χρήστες πατούν «Εγγραφή» στην ίδια στιγμή για τη **μία** θέση που απομένει.
Και οι δύο διαβάζουν «1 ελεύθερη», και χωρίς προστασία θα έμπαιναν και οι δύο.

- **Λύση:** `@Version` στο `Event`. Κάθε εγγραφή αλλάζει την εκδήλωση, άρα
  ανεβάζει το version. Η δεύτερη συναλλαγή αποτυγχάνει με
  `OptimisticLockException`.
- **Τι βλέπει ο δεύτερος:** η αποτυχία ξαναδοκιμάζεται μία φορά. Τη δεύτερη
  φορά η θέση δεν υπάρχει πια, οπότε ο χρήστης μπαίνει σωστά στην αναμονή.
- **Δεύτερη άμυνα:** στη βάση υπάρχει `UNIQUE (event_id, attendee_id)`.
- **Test:** με δύο threads πάνω σε Testcontainers. Είναι καλό σημείο για την
  παρουσίαση.

## 4. Βάση (σχέδιο)

MySQL 8, σχήμα με **Flyway** (`ddl-auto=validate`).

```
users
categories
venues
events ── users (organizer), categories, venues
  └── registrations ── users (attendee)
        UNIQUE (event_id, attendee_id)
        INDEX  (event_id, status, registered_at)   ← θέσεις και σειρά αναμονής
```

- Audit πεδία (`created_at`, `updated_at`) σε όλα, με το `AbstractEntity`.
- Οι χρονοσφραγίδες της εγγραφής (`registered_at`, `confirmed_at`,
  `cancelled_at`, `checked_in_at`) είναι το ιστορικό της. Δεν χρειάζεται
  ξεχωριστός πίνακας.

**Τα V1/V2 ξαναγράφονται** αντί να προστεθεί V3 που σβήνει τους πίνακες των
πτυχιακών: η βάση δεν έχει τρέξει ακόμη πουθενά εκτός από τα tests, άρα
κανένα περιβάλλον δεν κρατά το παλιό ιστορικό του Flyway.

## 5. REST API (πρώτη εκδοχή)

| | endpoint | ρόλος |
| --- | --- | --- |
| auth | `POST /api/auth/register`, `POST /api/auth/login`, `GET /api/auth/me` | — έτοιμο |
| κατάλογος | `GET /api/events` (φίλτρα: `q`, κατηγορία, μορφή, από–έως, οργανωτής, `hasSeats`, `mine`· σελιδοποίηση) | όλοι οι συνδεδεμένοι |
| | `GET /api/events/{uuid}` (+ θέσεις, αναμονή, η δική μου εγγραφή) | όλοι οι συνδεδεμένοι |
| | `POST /api/events`, `PUT /api/events/{uuid}` | ORGANIZER (δικές του) |
| | `POST /api/events/{uuid}/publish` · `/cancel` · `/complete` | κατά §3.3 |
| εγγραφές | `POST /api/events/{uuid}/registrations` | ATTENDEE |
| | `DELETE /api/events/{uuid}/registrations/me` | ο συμμετέχων |
| | `GET /api/registrations/mine` (επερχόμενες / παλιές) | ATTENDEE |
| | `GET /api/events/{uuid}/registrations` (φίλτρο κατάστασης) | ο οργανωτής της |
| | `POST /api/events/{uuid}/check-in` `{ticketCode}` | ο οργανωτής της |
| | `GET /api/registrations/{uuid}/certificate` (PDF) | ο συμμετέχων, κατά §3.3 |
| | `GET /api/events/{uuid}/stats` (θέσεις, αναμονή, % παρουσίας) | ο οργανωτής της |
| admin | `/api/users`, `POST /api/users/organizers` | ADMIN |
| | `/api/categories`, `/api/venues` (CRUD) | ADMIN· `GET` όλοι |

Οι ενέργειες είναι **ρήματα του domain** (`/publish`, `/check-in`), όχι ένα
γενικό `PUT status`. Έτσι κάθε κανόνας ζει σε μία μέθοδο του `Event` και
φαίνεται στο Swagger.

## 6. Angular (οθόνες)

**Συμμετέχων**
- Κατάλογος σε κάρτες, με μπάρα θέσεων («3 / 20 ελεύθερες», «Πλήρες · αναμονή
  ανοιχτή») και φίλτρα.
- Σελίδα εκδήλωσης, όπου το κουμπί αλλάζει με την κατάσταση: Εγγραφή · Σε
  αναμονή #3 · Ακύρωση · Βεβαίωση.
- «Οι εγγραφές μου», με το εισιτήριο ως κωδικό και QR.

**Οργανωτής**
- «Οι εκδηλώσεις μου» (CRUD, δημοσίευση, ακύρωση).
- Λίστα συμμετεχόντων ανά κατάσταση.
- Οθόνη **check-in** με αναζήτηση κωδικού.
- Στατιστικά της εκδήλωσης.

**Admin**
- Χρήστες και οργανωτές, κατηγορίες, χώροι.

**Τεχνικά**
- `AuthService` + JWT, `HttpInterceptor`, route guards ανά ρόλο, Angular Material.

## 7. Τι γίνεται με τον κώδικα που υπάρχει

| υπάρχει | γίνεται |
| --- | --- |
| auth, JWT, `SecurityConfiguration`, `AdminBootstrap`, `ErrorHandler`, `PageDTO`, `UserService` | **μένουν**· αλλάζουν μόνο τα ονόματα ρόλων |
| `Role` STUDENT / PROFESSOR / ADMIN | ATTENDEE / ORGANIZER / ADMIN |
| `University`, `Department`, `LookupService` | `Category`, `Venue` |
| `ThesisTopic` (publish/archive, `maxStudents`, ορατότητα, φίλτρα) | **`Event`** — το ίδιο μοτίβο με θέσεις αντί για `maxStudents` |
| `TopicSpecification.visibleTo` + φίλτρα | `EventSpecification` |
| `Thesis` + `ThesisStatusChange` (μηχανή καταστάσεων) | **`Registration`** (μηχανή καταστάσεων, με ιστορικό στις χρονοσφραγίδες) |
| `ThesisSubmission`, `StoredFile`, `StudentProfile`, `ProfessorProfile`, `AcademicRank` | **φεύγουν** |
| tests | προσαρμόζονται· μένουν τα `JwtServiceTest`, `SecurityRulesTest`, `UserServiceTest` |
| repo `best-thesis-management` | μετονομασία (§9)· το GitHub κρατά ανακατεύθυνση από το παλιό όνομα |

## 8. Αν μείνει χρόνος (με σειρά προτίμησης)

1. **Αξιολόγηση** 1–5 με σχόλιο, μόνο από `ATTENDED`, και μέσος όρος στον κατάλογο.
2. **Ποινή no-show**: δύο `NO_SHOW` μέσα σε 90 μέρες κλειδώνουν τις εγγραφές
   για 30 μέρες. Είναι κανόνας που διασχίζει aggregates (domain service).
3. **Ειδοποιήσεις μέσα στην εφαρμογή**, π.χ. «Μπήκες από την αναμονή!».

## 9. Ανοιχτά (θέλουν απόφαση)

1. **Όνομα** της εφαρμογής και του repo. Πρόταση: *Workshop Hub* / `workshop-hub`.
2. **Βεβαίωση**: PDF από το backend (OpenPDF) ή σελίδα εκτύπωσης στο Angular.
   Πρόταση: PDF από το backend, γιατί ο κανόνας «μόνο όποιος ήρθε» ελέγχεται
   εκεί και δοκιμάζεται με test.
3. **Επικάλυψη χώρου** (§3.3) στο MVP ή στο §8. Πρόταση: στο MVP· είναι ένα ερώτημα.
4. Γλώσσα UI: ελληνικά, αγγλικά ή και τα δύο (i18n).

## 10. Χρονοδιάγραμμα (≈ 9 εβδομάδες)

| εβδομάδα | τι |
| --- | --- |
| ✔ 1–2 | σκελετός, Flyway, Docker MySQL, Identity (register/login/JWT, ρόλοι, admin) |
| 3 (8–14/12) | αλλαγή θέματος: νέα V1/V2, `Category` / `Venue`, `Event` (CRUD, publish, cancel, κατάλογος, ορατότητα) + tests |
| 4 (15–21/12) | **εγγραφές**: register / cancel / αναμονή / προαγωγή / αύξηση θέσεων, `@Version` + test ταυτόχρονων εγγραφών |
| 5 (22/12–4/1, γιορτές) | check-in, complete / no-show, βεβαίωση, στατιστικά |
| 6 (5–11/1) | σκελετός Angular, login, guards, interceptor |
| 7 (12–18/1) | οθόνες συμμετέχοντα |
| 8 (19–25/1) | οθόνες οργανωτή + admin |
| 9 (26/1–8/2) | Postman, README (αρχιτεκτονική, build, deploy), docker-compose, καθάρισμα, περιθώριο |
