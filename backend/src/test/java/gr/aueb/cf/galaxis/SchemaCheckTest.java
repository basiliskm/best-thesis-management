package gr.aueb.cf.galaxis;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Testcontainers(disabledWithoutDocker = true)
class SchemaCheckTest {
    @Container
    static final MySQLContainer<?> MYSQL = TestMySql.container();

    private static JdbcTemplate jdbc;

    @BeforeAll
    static void migrateAnExistingDatabase() throws Exception {
        DriverManagerDataSource dataSource =
                new DriverManagerDataSource(MYSQL.getJdbcUrl(), MYSQL.getUsername(), MYSQL.getPassword());

        Flyway.configure().dataSource(dataSource).target("2").load().migrate();
        try (Connection connection = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(connection,
                    new EncodedResource(new ClassPathResource("db/sample_v2_data.sql"), StandardCharsets.UTF_8));
        }
        Flyway.configure().dataSource(dataSource).load().migrate();

        jdbc = new JdbcTemplate(dataSource);
    }

    private static String ucodeOf(String table, String column, long id) {
        return jdbc.queryForObject("SELECT v.ucode FROM " + table + " t JOIN code_list_values v ON v.id = t." + column
                + " WHERE t.id = ?", String.class, id);
    }

    @Test
    void theSchemaPassesEveryRule() throws Exception {
        String check = new ClassPathResource("db/checks/schema_check.sql").getContentAsString(StandardCharsets.UTF_8)
                .strip().replaceAll(";$", "");

        List<Map<String, Object>> problems = jdbc.queryForList(check);

        assertThat(problems).as("schema_check.sql: an empty result means OK").isEmpty();
    }

    @Test
    void theCheckReallyCatchesABrokenTable() throws Exception {
        String check = new ClassPathResource("db/checks/schema_check.sql").getContentAsString(StandardCharsets.UTF_8)
                .strip().replaceAll(";$", "");
        jdbc.execute("CREATE TABLE probe_broken (id BIGINT PRIMARY KEY, kind VARCHAR(10) CHECK (kind IN ('A', 'B')))");
        try {
            List<String> problems = jdbc.queryForList(check).stream()
                    .filter(row -> "probe_broken".equals(row.get("table_name")))
                    .map(row -> (String) row.get("problem"))
                    .distinct().toList();

            assertThat(problems).contains("TABLE_WITHOUT_COMMENT", "COLUMN_WITHOUT_COMMENT", "MISSING_AUDIT_COLUMN",
                    "MISSING_TRIGGER", "CHECK_WITH_TEXT_LIST");
        } finally {
            jdbc.execute("DROP TABLE probe_broken");
        }
    }

    @Test
    void existingUsersAreSplitIntoTheFourTables() {
        List<Map<String, Object>> users = jdbc.queryForList("""
                SELECT u.id, c.username, d.email, a.ucode AS status, r.ucode AS role
                FROM users u
                JOIN user_details d ON d.user_id = u.id
                JOIN user_credentials c ON c.user_id = u.id
                JOIN code_list_values a ON a.id = d.active_id
                JOIN user_roles ur ON ur.user_id = u.id
                JOIN code_list_values r ON r.id = ur.role_id
                ORDER BY u.id""");

        assertThat(users).extracting(row -> row.get("username"))
                .containsExactly("admin", "maria_2", "maria_3", "user_4", "user_5");
        assertThat(users).extracting(row -> row.get("role"))
                .containsExactly("ROLE_ADMIN", "ROLE_RECRUITER", "ROLE_CANDIDATE", "ROLE_CANDIDATE", "ROLE_CANDIDATE");
        assertThat(users).extracting(row -> row.get("status"))
                .containsExactly("ACC_ACTIVE", "ACC_ACTIVE", "ACC_ACTIVE", "ACC_INACTIVE", "ACC_ACTIVE");
        assertThat(users.get(4).get("email")).isEqualTo("νίκος@example.gr");
    }

    @Test
    void theSystemUserExistsAndCannotLogIn() {
        assertThat(jdbc.queryForObject("SELECT firstname FROM users WHERE id = 0", String.class)).isEqualTo("System");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM user_credentials WHERE user_id = 0", Integer.class))
                .isZero();
    }

    @Test
    void categoriesAndStatusesBecomeListValues() {
        assertThat(ucodeOf("job_postings", "category_id", 1)).isEqualTo("CAT_BACKEND");
        assertThat(ucodeOf("job_postings", "category_id", 2)).isEqualTo("CAT_12");        // ελληνικό όνομα
        assertThat(ucodeOf("job_postings", "category_id", 3)).isEqualTo("CAT_EMBEDDED");
        assertThat(ucodeOf("job_postings", "status_id", 1)).isEqualTo("JOB_OPEN");
        assertThat(ucodeOf("job_postings", "work_mode_id", 2)).isEqualTo("WM_REMOTE");
        assertThat(ucodeOf("job_postings", "employment_type_id", 3)).isEqualTo("ET_PART_TIME");
        assertThat(ucodeOf("applications", "status_id", 2)).isEqualTo("APPL_HIRED");

        assertThat(jdbc.queryForObject(
                "SELECT description FROM code_list_values WHERE ucode = 'CAT_12'", String.class))
                .isEqualTo("Ανάπτυξη Παιχνιδιών");
    }

    @Test
    void theOldAuthorsBecomeTheAuditUsers() {
        Map<String, Object> posting = jdbc.queryForMap("SELECT author_id, created_by FROM job_postings WHERE id = 1");
        assertThat(((Number) posting.get("author_id")).longValue()).isEqualTo(2L);
        assertThat(((Number) posting.get("created_by")).longValue()).isEqualTo(2L);

        // Αλλαγή κατάστασης χωρίς χρήστη (παλιό changed_by_id = NULL) → system.
        assertThat(jdbc.queryForList(
                "SELECT created_by FROM application_status_changes WHERE application_id = 3 ORDER BY id", Long.class))
                .containsExactly(3L, 0L);
    }

    @Test
    void aWriteFromOutsideTheBackendIsStampedByTheTriggers() {
        jdbc.update("INSERT INTO companies (name) VALUES ('Outside Co')");
        Map<String, Object> inserted = jdbc.queryForMap(
                "SELECT created, created_by, updated_by FROM companies WHERE name = 'Outside Co'");
        assertThat(inserted.get("created")).isNotNull();
        assertThat(((Number) inserted.get("created_by")).longValue()).isZero();

        jdbc.update("UPDATE companies SET updated_by = 3 WHERE id = 1");
        jdbc.update("UPDATE companies SET website = 'https://skroutz.example' WHERE id = 1");
        assertThat(jdbc.queryForObject("SELECT updated_by FROM companies WHERE id = 1", Long.class)).isZero();

        // Το created δεν ξαναγράφεται ποτέ.
        jdbc.update("UPDATE companies SET created_by = 3, created = '2000-01-01' WHERE id = 1");
        Map<String, Object> company = jdbc.queryForMap("SELECT created, created_by FROM companies WHERE id = 1");
        assertThat(((Number) company.get("created_by")).longValue()).isNotEqualTo(3L);
        assertThat(company.get("created").toString()).doesNotStartWith("2000");
    }

    @Test
    void aListColumnRefusesAValueOfAnotherList() {
        long roleValue = jdbc.queryForObject("SELECT id FROM code_list_values WHERE ucode = 'ROLE_ADMIN'", Long.class);

        assertThatThrownBy(() -> jdbc.update("UPDATE job_postings SET work_mode_id = ? WHERE id = 1", roleValue))
                .hasMessageContaining("not a value of list WORK_MODE");
    }

    // V11

    @Test
    void existingUsersKeepTheirTypeAndCompaniesGetEmptyNewFields() {
        // Τύπος = ο ρόλος που είχαν: τίποτα δεν μεταφέρεται, τίποτα δεν αλλάζει.
        assertThat(jdbc.queryForList("""
                SELECT v.ucode FROM user_roles r JOIN code_list_values v ON v.id = r.role_id
                WHERE r.user_id IN (1, 2, 3) ORDER BY r.user_id""", String.class))
                .containsExactly("ROLE_ADMIN", "ROLE_RECRUITER", "ROLE_CANDIDATE");
        Map<String, Object> skroutz = jdbc.queryForMap(
                "SELECT name, vat_number, email, phone, address, city_id, logo_path FROM companies WHERE id = 1");
        assertThat(skroutz.get("name")).isEqualTo("Skroutz");
        assertThat(skroutz).containsEntry("vat_number", null).containsEntry("logo_path", null).containsEntry("city_id", null);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM user_details WHERE avatar_path IS NOT NULL", Integer.class))
                .isZero();
    }

    @Test
    void aUserHasOneTypeAndTheAdminRightBesideIt() {
        long admin = roleId("ROLE_ADMIN");
        try {
            // Ο εργοδότης (2) γίνεται και διαχειριστής: ο τύπος του μένει.
            jdbc.update("INSERT INTO user_roles (user_id, role_id) VALUES (2, ?)", admin);
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM user_roles WHERE user_id = 2", Integer.class))
                    .isEqualTo(2);

            assertThatThrownBy(() -> jdbc.update("INSERT INTO user_roles (user_id, role_id) VALUES (2, ?)",
                    roleId("ROLE_CANDIDATE")))
                    .hasMessageContaining("either a candidate or an employer");
            assertThatThrownBy(() -> jdbc.update("UPDATE user_roles SET role_id = ? WHERE user_id = 2 AND role_id = ?",
                    roleId("ROLE_CANDIDATE"), admin))
                    .hasMessageContaining("either a candidate or an employer");
        } finally {
            jdbc.update("DELETE FROM user_roles WHERE user_id = 2 AND role_id = ?", admin);
        }
    }

    @Test
    void aCompanyNameIsUniqueIgnoringCaseAccentsAndSpaces() {
        try {
            jdbc.update("INSERT INTO companies (name, email) VALUES ('  Galaxis   Labs ', ' Hello@GalAxis.GR ')");
            assertThat(jdbc.queryForMap("SELECT name, email FROM companies WHERE name = 'Galaxis Labs'"))
                    .containsEntry("name", "Galaxis Labs").containsEntry("email", "hello@galaxis.gr");

            for (String twin : List.of("SKROUTZ", " skroutz ", "Skroútz", "galaxis    labs")) {
                assertThatThrownBy(() -> jdbc.update("INSERT INTO companies (name) VALUES (?)", twin))
                        .as(twin).hasMessageContaining("Duplicate entry");
            }
        } finally {
            jdbc.update("DELETE FROM companies WHERE name = 'Galaxis Labs'");
        }
    }

    @Test
    void theVatNumberHasNineDigitsAndIsUnique() {
        try {
            jdbc.update("INSERT INTO companies (name, vat_number) VALUES ('Vat One', '094014201')");
            // Πολλές εταιρείες χωρίς ΑΦΜ: οι παλιές δεν συγκρούονται.
            jdbc.update("INSERT INTO companies (name) VALUES ('Vat None')");

            assertThatThrownBy(() -> jdbc.update("INSERT INTO companies (name, vat_number) VALUES ('Vat Two', '094014201')"))
                    .hasMessageContaining("Duplicate entry");
            for (String wrong : List.of("12345678", "12345678A", "EL1234567")) {
                assertThatThrownBy(() -> jdbc.update("INSERT INTO companies (name, vat_number) VALUES ('Vat Bad', ?)", wrong))
                        .as(wrong).hasMessageContaining("ck_companies_vat");
            }
        } finally {
            jdbc.update("DELETE FROM companies WHERE name IN ('Vat One', 'Vat None', 'Vat Two', 'Vat Bad')");
        }
    }

    @Test
    void onlyTheListsWithoutAnEnumAreEditableAndEachValueHasOneName() {
        assertThat(jdbc.queryForList("SELECT code FROM code_list WHERE editable = 1 ORDER BY code", String.class))
                .containsExactly("CITY", "COMPANY_SIZE", "EMPLOYMENT_STATUS", "JOB_CATEGORY", "SECTOR", "TECH_GROUP",
                        "TECHNOLOGY");
        assertThat(jdbc.queryForList("SELECT description FROM code_list_values WHERE cl_code = 'CITY' ORDER BY display_order",
                String.class)).startsWith("Athens", "Thessaloniki", "Patras");
        assertThat(jdbc.queryForList("SELECT description FROM code_list_values WHERE description_el IS NULL AND created <= "
                + "(SELECT installed_on FROM flyway_schema_history WHERE version = '16')", String.class))
                .containsExactlyInAnyOrder("Ανάπτυξη Παιχνιδιών", "Embedded");
        assertThat(jdbc.queryForObject("SELECT description_el FROM code_list_values WHERE ucode = 'EMP_STUDENT'",
                String.class)).isEqualTo("Φοιτητής / φοιτήτρια");
        assertThat(jdbc.queryForObject("SELECT description_el FROM code_list_values WHERE ucode = 'ROLE_RECRUITER'",
                String.class)).isEqualTo("Εργοδότης");
    }

    @Test
    void categoriesKeepTheirIconsAndCitiesGetAGreekNameAndAPlaceOnTheMap() {
        assertThat(jdbc.queryForObject("SELECT icon FROM code_list_values WHERE ucode = 'CAT_BACKEND'", String.class))
                .isEqualTo("server");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM code_list_values WHERE cl_code = 'JOB_CATEGORY' AND icon IS NULL "
                + "AND ucode IN ('CAT_FRONTEND', 'CAT_MOBILE', 'CAT_IT_SUPPORT')", Integer.class)).isZero();
        Map<String, Object> athens = jdbc.queryForMap(
                "SELECT description_el, map_x, map_y FROM code_list_values WHERE ucode = 'CITY_ATHENS'");
        assertThat(athens).containsEntry("description_el", "Αθήνα");
        assertThat(((Number) athens.get("map_x")).intValue()).isEqualTo(192); // V15: η θέση της πάνω στην Ελλάδα
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM code_list_values WHERE cl_code = 'CITY' AND map_x IS NULL",
                Integer.class)).isZero();

        long athensId = roleId("CITY_ATHENS");
        assertThatThrownBy(() -> jdbc.update("UPDATE code_list_values SET map_x = 401 WHERE id = ?", athensId))
                .hasMessageContaining("ck_code_list_values_map");
        assertThatThrownBy(() -> jdbc.update("UPDATE code_list_values SET map_y = NULL WHERE id = ?", athensId))
                .hasMessageContaining("ck_code_list_values_map");
        assertThatThrownBy(() -> jdbc.update("UPDATE code_list_values SET icon = 'Not An Icon' WHERE id = ?", athensId))
                .hasMessageContaining("ck_code_list_values_icon");
    }

    @Test
    void aCompanyCityIsAValueOfTheCityListAndAUsedCityCannotBeDeleted() {
        long athens = roleId("CITY_ATHENS");
        try {
            jdbc.update("INSERT INTO companies (name, city_id) VALUES ('City One', ?)", athens);

            assertThatThrownBy(() -> jdbc.update("INSERT INTO companies (name, city_id) VALUES ('City Bad', ?)",
                    roleId("ROLE_ADMIN"))).hasMessageContaining("not a value of list CITY");
            assertThatThrownBy(() -> jdbc.update("UPDATE companies SET city_id = ? WHERE name = 'City One'",
                    roleId("EMP_STUDENT"))).hasMessageContaining("not a value of list CITY");
            assertThatThrownBy(() -> jdbc.update("DELETE FROM code_list_values WHERE id = ?", athens))
                    .hasMessageContaining("fk_companies_city");
        } finally {
            jdbc.update("DELETE FROM companies WHERE name IN ('City One', 'City Bad')");
        }
    }

    private static long roleId(String ucode) {
        return jdbc.queryForObject("SELECT id FROM code_list_values WHERE ucode = ?", Long.class, ucode);
    }
}
