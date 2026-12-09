package gr.aueb.cf.galaxis;

import com.jayway.jsonpath.JsonPath;
import gr.aueb.cf.galaxis.authentication.AuthenticationService;
import gr.aueb.cf.galaxis.authentication.JwtService;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
@TestPropertySource(properties = {
        // Base64 του "a-test-key-that-is-at-least-32-bytes-long!"
        "app.security.secret-key=YS10ZXN0LWtleS10aGF0LWlzLWF0LWxlYXN0LTMyLWJ5dGVzLWxvbmch",
        "app.security.jwt-expiration=600000",
        "app.admin.email=",
        "app.admin.password=",
        "app.storage.upload-dir=build/test-uploads"
})
class IdentityFlowIntegrationTest {
    @Container
    @ServiceConnection
    static final MySQLContainer<?> MYSQL = TestMySql.container();

    private static final String PASSWORD = "Secret#123";
    private static final String BROWSER = "Mozilla/5.0 (JUnit)";
    private static final String GENERIC_FAILURE = "Wrong username or password, or the account is temporarily locked.";

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private JwtService jwtService;

    // βοηθητικά

    private static String unique(String prefix) {
        return prefix + "_" + UUID.randomUUID().toString().substring(0, 8);
    }

    private long valueId(String ucode) {
        return jdbc.queryForObject("SELECT id FROM code_list_values WHERE ucode = ?", Long.class, ucode);
    }

    private ResultActions register(String username, String email) throws Exception {
        String body = """
                {"username": "%s", "email": "%s", "password": "%s", "firstname": "Maria",
                 "lastname": "Papadopoulou", "employmentStatusId": %d, "jobCategoryId": %d}
                """.formatted(username, email, PASSWORD, valueId("EMP_FULL_TIME"), valueId("CAT_BACKEND"));
        return mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body)
                .header("User-Agent", BROWSER));
    }

    private ResultActions login(String username, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\": \"%s\", \"password\": \"%s\"}".formatted(username, password))
                .header("User-Agent", BROWSER));
    }

    private String tokenOf(ResultActions login) throws Exception {
        return JsonPath.read(login.andReturn().getResponse().getContentAsString(), "$.token");
    }

    private long userId(String username) {
        return jdbc.queryForObject("SELECT user_id FROM user_credentials WHERE username = ?", Long.class, username);
    }

    private List<String> events(long userId) {
        return jdbc.queryForList("""
                SELECT v.ucode FROM user_log l JOIN code_list_values v ON v.id = l.event_id
                WHERE l.user_id = ? ORDER BY l.id""", String.class, userId);
    }

    private static long number(Map<String, Object> row, String column) {
        return ((Number) row.get(column)).longValue();
    }

    // εγγραφή

    @Test
    void signupWritesTheFourTablesAndASignupLineAllBySystem() throws Exception {
        String username = unique("maria");

        register(username, username + "@Example.com")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.email").value(username + "@example.com"))
                .andExpect(jsonPath("$.role").value("CANDIDATE"))
                .andExpect(jsonPath("$.employmentStatus").value("EMP_FULL_TIME"))
                .andExpect(jsonPath("$.jobCategory").value("CAT_BACKEND"));

        long id = userId(username);
        Map<String, Object> row = jdbc.queryForMap("""
                SELECT c.password_hash, a.ucode AS status, r.ucode AS role,
                       u.created AS u_created, u.created_by AS u_by, d.created_by AS d_by,
                       c.created_by AS c_by, ur.created_by AS r_by
                FROM users u
                JOIN user_details d ON d.user_id = u.id
                JOIN user_credentials c ON c.user_id = u.id
                JOIN user_roles ur ON ur.user_id = u.id
                JOIN code_list_values a ON a.id = d.active_id
                JOIN code_list_values r ON r.id = ur.role_id
                WHERE u.id = ?""", id);

        assertThat((String) row.get("password_hash")).startsWith("$2").doesNotContain(PASSWORD);
        assertThat(row.get("status")).isEqualTo("ACC_ACTIVE");
        assertThat(row.get("role")).isEqualTo("ROLE_CANDIDATE");
        assertThat(row.get("u_created")).isNotNull();
        assertThat(List.of(number(row, "u_by"), number(row, "d_by"), number(row, "c_by"), number(row, "r_by")))
                .containsOnly(0L);

        Map<String, Object> log = jdbc.queryForMap("""
                SELECT v.ucode AS event, l.ip, l.user_agent, l.log_date, l.created_by
                FROM user_log l JOIN code_list_values v ON v.id = l.event_id WHERE l.user_id = ?""", id);
        assertThat(log.get("event")).isEqualTo("SIGNUP");
        assertThat(log.get("ip")).isEqualTo("127.0.0.1");
        assertThat(log.get("user_agent")).isEqualTo(BROWSER);
        assertThat(log.get("log_date")).isNotNull();
        assertThat(number(log, "created_by")).isZero();
    }

    @Test
    void theSameEmailOrUsernameCannotRegisterTwice() throws Exception {
        String username = unique("eleni");
        register(username, username + "@example.com").andExpect(status().isCreated());

        register(unique("other"), username.toUpperCase() + "@EXAMPLE.COM")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EmailAlreadyExists"));
        register(username.toUpperCase(), unique("other") + "@example.com")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("UsernameAlreadyExists"));
    }

    @Test
    void aValueOfTheWrongListIsRefused() throws Exception {
        String body = """
                {"username": "%s", "email": "%s@example.com", "password": "%s", "firstname": "A", "lastname": "B",
                 "employmentStatusId": %d, "jobCategoryId": %d}
                """.formatted(unique("x"), unique("x"), PASSWORD, valueId("ROLE_ADMIN"), valueId("CAT_BACKEND"));

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("EmploymentStatusInvalidArgument"));
    }

    // login

    @Test
    void aWrongPasswordAndAnUnknownUserGetTheSameAnswerAndAreLogged() throws Exception {
        String username = unique("nikos");
        register(username, username + "@example.com").andExpect(status().isCreated());
        int anonymousFailures = jdbc.queryForObject("SELECT COUNT(*) FROM user_log WHERE user_id IS NULL", Integer.class);

        login(username, "Wrong#123")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.description").value(GENERIC_FAILURE));
        login(unique("nobody"), "Wrong#123")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.description").value(GENERIC_FAILURE));

        long id = userId(username);
        assertThat(events(id)).containsExactly("SIGNUP", "LOGIN_FAIL");
        assertThat(jdbc.queryForObject("SELECT failed_attempts FROM user_credentials WHERE user_id = ?", Integer.class, id))
                .isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM user_log WHERE user_id IS NULL", Integer.class))
                .isEqualTo(anonymousFailures + 1);
    }

    @Test
    void repeatedWrongPasswordsLockTheLoginEvenForTheRightPassword() throws Exception {
        String username = unique("kostas");
        register(username, username + "@example.com").andExpect(status().isCreated());

        for (int i = 0; i < AuthenticationService.MAX_FAILED_ATTEMPTS; i++) {
            login(username, "Wrong#123").andExpect(status().isUnauthorized());
        }
        login(username, PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.description").value(GENERIC_FAILURE));

        long id = userId(username);
        assertThat(jdbc.queryForObject("SELECT locked_until FROM user_credentials WHERE user_id = ?", Object.class, id))
                .isNotNull();
        assertThat(events(id)).filteredOn("LOGIN_FAIL"::equals).hasSize(AuthenticationService.MAX_FAILED_ATTEMPTS + 1);
        assertThat(events(id)).doesNotContain("LOGIN_OK");
    }

    @Test
    void anInactiveAccountIsToldOnlyToWhoeverKnowsThePassword() throws Exception {
        String username = unique("anna");
        register(username, username + "@example.com").andExpect(status().isCreated());
        jdbc.update("UPDATE user_details SET active_id = ? WHERE user_id = ?", valueId("ACC_INACTIVE"), userId(username));

        login(username, "Wrong#123")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
        login(username, PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ACCOUNT_DISABLED"));
        assertThat(events(userId(username))).doesNotContain("LOGIN_OK");
    }

    @Test
    void loginGivesTheClaimsAndLogoutRevokesTheTokenAsTheRealUser() throws Exception {
        String username = unique("giorgos");
        register(username, username + "@example.com").andExpect(status().isCreated());
        long id = userId(username);

        // Login και με email, όπως κι αν γραφτεί.
        String token = tokenOf(login(username.toUpperCase() + "@Example.com", PASSWORD).andExpect(status().isOk()));

        Claims claims = jwtService.parse(token);
        String uuid = jdbc.queryForObject("SELECT BIN_TO_UUID(uuid) FROM users WHERE id = ?", String.class, id);
        assertThat(claims.getSubject()).isEqualTo(uuid);
        assertThat(claims.get(JwtService.CLAIM_USER_ID, Number.class).longValue()).isEqualTo(id);
        assertThat(claims.get(JwtService.CLAIM_ROLES, List.class)).containsExactly("ROLE_CANDIDATE");

        Map<String, Object> afterLogin = jdbc.queryForMap(
                "SELECT last_login, failed_attempts, updated_by FROM user_credentials WHERE user_id = ?", id);
        assertThat(afterLogin.get("last_login")).isNotNull();
        assertThat(number(afterLogin, "failed_attempts")).isZero();
        assertThat(number(afterLogin, "updated_by")).as("login: nobody logged in yet → system").isZero();

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(username));

        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token)
                        .header("User-Agent", BROWSER))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("TOKEN_REVOKED"));

        assertThat(events(id)).containsExactly("SIGNUP", "LOGIN_OK", "LOGOUT");
        assertThat(jdbc.queryForObject("SELECT updated_by FROM user_credentials WHERE user_id = ?", Long.class, id))
                .isEqualTo(id);
        assertThat(jdbc.queryForObject("""
                SELECT l.created_by FROM user_log l JOIN code_list_values v ON v.id = l.event_id
                WHERE l.user_id = ? AND v.ucode = 'LOGOUT'""", Long.class, id))
                .isEqualTo(id);
    }

    @Test
    void theRegistrationListsAreServedWithoutLogin() throws Exception {
        mockMvc.perform(get("/api/code-lists/EMPLOYMENT_STATUS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ucode").value("EMP_FULL_TIME"));
        mockMvc.perform(get("/api/code-lists/job_category"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.ucode == 'CAT_BACKEND')].description").value("Backend"));
        mockMvc.perform(get("/api/code-lists/NO_SUCH_LIST"))
                .andExpect(status().isNotFound());
    }
}
