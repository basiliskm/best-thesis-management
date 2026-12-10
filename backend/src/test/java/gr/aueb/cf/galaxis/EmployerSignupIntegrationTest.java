package gr.aueb.cf.galaxis;

import com.jayway.jsonpath.JsonPath;
import gr.aueb.cf.galaxis.authentication.StandingUsers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
@Import(IdentityFlowIntegrationTest.MailboxConfig.class)
@TestPropertySource(properties = {
        // Base64 του "a-test-key-that-is-at-least-32-bytes-long!"
        "app.security.secret-key=YS10ZXN0LWtleS10aGF0LWlzLWF0LWxlYXN0LTMyLWJ5dGVzLWxvbmch",
        "app.security.jwt-expiration=600000",
        "app.admin.email=",
        "app.admin.password=",
        "app.storage.upload-dir=build/test-uploads"
})
class EmployerSignupIntegrationTest {
    @Container
    @ServiceConnection
    static final MySQLContainer<?> MYSQL = TestMySql.container();

    private static final String PASSWORD = "Secret#123";

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private IdentityFlowIntegrationTest.RecordingMailSender mailbox;

    private String admin;

    @BeforeEach
    void logInAsTheStandingAdmin() throws Exception {
        admin = "Bearer " + token("admin", StandingUsers.PASSWORD);
    }

    @Test
    void aNewCompanyWaitsForTheAdminBeforeItsEmployerCanPost() throws Exception {
        String username = unique("eleni");
        String vat = vat();
        String company = "Orbit Labs " + username;

        register(username, company, vat)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("RECRUITER"))
                .andExpect(jsonPath("$.company.name").value(company))
                .andExpect(jsonPath("$.company.companyApproval").value("PENDING"))
                .andExpect(jsonPath("$.company.membershipApproval").value("APPROVED"));

        String employer = "Bearer " + token(username, PASSWORD);
        createJob(employer).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CompanyInvalidState"));
        assertThat(publicCompanies()).doesNotContain(company);

        long companyId = jdbc.queryForObject("SELECT id FROM companies WHERE vat_number = ?", Long.class, vat);
        mockMvc.perform(get("/api/approvals").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.companies[?(@.id == %d)].requestedBy.fullName".formatted(companyId))
                        .value("Eleni Markou"));
        mockMvc.perform(get("/api/approvals").header("Authorization", employer)).andExpect(status().isForbidden());

        mockMvc.perform(put("/api/approvals/companies/%d/approve".formatted(companyId)).header("Authorization", admin))
                .andExpect(status().isNoContent());
        mockMvc.perform(put("/api/approvals/companies/%d/reject".formatted(companyId)).header("Authorization", admin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ApprovalInvalidState"));

        createJob(employer).andExpect(status().isCreated());
        assertThat(publicCompanies()).contains(company);
        mockMvc.perform(get("/api/auth/me").header("Authorization", employer))
                .andExpect(jsonPath("$.company.companyApproval").value("APPROVED"));
    }

    @Test
    void theSameTaxNumberIsAJoinRequestThatSeesNothingUntilApproved() throws Exception {
        String vat = vat();
        String company = "Nebula Soft " + UUID.randomUUID().toString().substring(0, 6);
        String founder = unique("founder");
        register(founder, company, vat).andExpect(status().isCreated());
        long companyId = jdbc.queryForObject("SELECT id FROM companies WHERE vat_number = ?", Long.class, vat);
        mockMvc.perform(put("/api/approvals/companies/%d/approve".formatted(companyId)).header("Authorization", admin))
                .andExpect(status().isNoContent());

        String joiner = unique("joiner");
        register(joiner, "any name", vat)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.company.name").value(company))
                .andExpect(jsonPath("$.company.companyApproval").value("APPROVED"))
                .andExpect(jsonPath("$.company.membershipApproval").value("PENDING"));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM companies WHERE vat_number = ?", Integer.class, vat))
                .isOne();

        String token = "Bearer " + token(joiner, PASSWORD);
        createJob(token).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("RecruiterProfileInvalidState"));

        String uuid = jdbc.queryForObject("""
                SELECT BIN_TO_UUID(u.uuid) FROM users u JOIN user_credentials c ON c.user_id = u.id
                WHERE c.username = ?""", String.class, joiner);
        mockMvc.perform(get("/api/approvals").header("Authorization", admin))
                .andExpect(jsonPath("$.members[?(@.user.uuid == '%s')].companyName".formatted(uuid)).value(company));
        mockMvc.perform(put("/api/approvals/members/%s/approve".formatted(uuid)).header("Authorization", admin))
                .andExpect(status().isNoContent());

        createJob(token).andExpect(status().isCreated());
    }

    @Test
    void aRejectedMemberStaysOutAndARejectedTaxNumberCannotBeUsedAgain() throws Exception {
        String vat = vat();
        String founder = unique("founder");
        register(founder, "Quasar " + founder, vat).andExpect(status().isCreated());
        long companyId = jdbc.queryForObject("SELECT id FROM companies WHERE vat_number = ?", Long.class, vat);
        mockMvc.perform(put("/api/approvals/companies/%d/reject".formatted(companyId)).header("Authorization", admin))
                .andExpect(status().isNoContent());

        createJob("Bearer " + token(founder, PASSWORD)).andExpect(status().isConflict());
        requestCode(unique("late"), "Quasar again", vat)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VatNumberInvalidArgument"));
    }

    @Test
    void anOldCompanyWithoutTaxNumberIsJoinedByNameAndAnotherTaxNumberIsRefused() throws Exception {
        String name = "Legacy Co " + UUID.randomUUID().toString().substring(0, 6);
        jdbc.update("INSERT INTO companies (name, approval_id) VALUES (?, (SELECT id FROM code_list_values WHERE ucode = 'APPR_APPROVED'))", name);

        register(unique("legacy"), "  " + name.toUpperCase() + "  ", vat())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.company.name").value(name))
                .andExpect(jsonPath("$.company.membershipApproval").value("PENDING"));

        String other = "Taken Co " + UUID.randomUUID().toString().substring(0, 6);
        register(unique("first"), other, vat()).andExpect(status().isCreated());
        requestCode(unique("second"), other, vat())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CompanyAlreadyExists"));
    }

    @Test
    void aWrongTaxNumberOrCityIsAFieldError() throws Exception {
        String valid = vat();
        String wrong = valid.substring(0, 8) + (char) ('0' + (valid.charAt(8) - '0' + 1) % 10);
        requestCode(unique("bad"), "Bad Vat Co", wrong)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.vatNumber").exists());
        requestCode(unique("bad"), "Bad Vat Co", "12345")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.vatNumber").exists());

        mockMvc.perform(post("/api/auth/register/employer/code").contentType(MediaType.APPLICATION_JSON)
                        .content(signupJson(unique("city"), "City Co", valid, valueId("EMP_FULL_TIME"))))
                .andExpect(status().isBadRequest());
    }

    // βοηθητικά

    private static String unique(String prefix) {
        return prefix + "_" + UUID.randomUUID().toString().substring(0, 8);
    }

    // Ένα τυχαίο, έγκυρο ΑΦΜ.
    static String vat() {
        while (true) {
            StringBuilder digits = new StringBuilder("0");
            for (int i = 0; i < 7; i++) {
                digits.append(ThreadLocalRandom.current().nextInt(10));
            }
            int sum = 0;
            for (int i = 0; i < 8; i++) {
                sum += (digits.charAt(i) - '0') << (8 - i);
            }
            int check = sum % 11;
            if (check < 10) {
                return digits.append(check).toString();
            }
        }
    }

    private long valueId(String ucode) {
        return jdbc.queryForObject("SELECT id FROM code_list_values WHERE ucode = ?", Long.class, ucode);
    }

    private String signupJson(String username, String company, String vat, long cityId) {
        return """
                {"username": "%s", "email": "%s@example.com", "firstname": "Eleni", "lastname": "Markou",
                 "companyName": "%s", "vatNumber": "%s", "cityId": %d, "website": "https://example.com",
                 "language": "en"}
                """.formatted(username, username, company, vat, cityId);
    }

    private ResultActions requestCode(String username, String company, String vat) throws Exception {
        return mockMvc.perform(post("/api/auth/register/employer/code").contentType(MediaType.APPLICATION_JSON)
                .content(signupJson(username, company, vat, valueId("CITY_ATHENS"))));
    }

    private ResultActions register(String username, String company, String vat) throws Exception {
        String started = requestCode(username, company, vat).andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        String email = username.toLowerCase() + "@example.com";
        IdentityFlowIntegrationTest.Mail mail = mailbox.next(email, Duration.ofSeconds(10));
        assertThat(mail).as("the email with the code").isNotNull();
        Matcher digits = Pattern.compile("[0-9]{5}").matcher(mail.text());
        assertThat(digits.find()).isTrue();
        String verified = mockMvc.perform(post("/api/auth/verifications/" + JsonPath.read(started, "$.verificationId"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"code\": \"%s\"}".formatted(digits.group())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String body = """
                {"username": "%s", "email": "%s@example.com", "password": "%s", "confirmPassword": "%s",
                 "firstname": "Eleni", "lastname": "Markou", "companyName": "%s", "vatNumber": "%s", "cityId": %d,
                 "website": "", "verificationToken": "%s", "language": "en"}
                """.formatted(username, username, PASSWORD, PASSWORD, company, vat, valueId("CITY_ATHENS"),
                JsonPath.read(verified, "$.verificationToken"));
        return mockMvc.perform(post("/api/auth/register/employer").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private String token(String username, String password) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"%s\", \"password\": \"%s\"}".formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private ResultActions createJob(String token) throws Exception {
        return mockMvc.perform(post("/api/jobs").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"title": "Backend Developer", "description": "Java and Spring", "categoryId": %d,
                         "location": "Athens", "workMode": "HYBRID", "employmentType": "FULL_TIME", "openings": 1}
                        """.formatted(valueId("CAT_BACKEND"))));
    }

    private List<String> publicCompanies() throws Exception {
        return JsonPath.read(mockMvc.perform(get("/api/companies")).andReturn().getResponse().getContentAsString(),
                "$[*].name");
    }
}
