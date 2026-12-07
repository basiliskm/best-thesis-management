package gr.aueb.cf.best.api;

import gr.aueb.cf.best.authentication.AuthenticationService;
import gr.aueb.cf.best.authentication.CustomUserDetailsService;
import gr.aueb.cf.best.authentication.JwtService;
import gr.aueb.cf.best.dto.PageDTO;
import gr.aueb.cf.best.mapper.Mapper;
import gr.aueb.cf.best.model.Role;
import gr.aueb.cf.best.model.User;
import gr.aueb.cf.best.security.CustomAccessDeniedHandler;
import gr.aueb.cf.best.security.CustomAuthenticationEntryPoint;
import gr.aueb.cf.best.security.SecurityConfiguration;
import gr.aueb.cf.best.service.ILookupService;
import gr.aueb.cf.best.service.ITopicService;
import gr.aueb.cf.best.service.IUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = { UserRestController.class, LookupRestController.class, AuthRestController.class,
        TopicRestController.class })
@Import({ SecurityConfiguration.class, CustomAuthenticationEntryPoint.class, CustomAccessDeniedHandler.class,
        JwtService.class, Mapper.class })
@TestPropertySource(properties = {
        // Base64 του "a-test-key-that-is-at-least-32-bytes-long!"
        "app.security.secret-key=YS10ZXN0LWtleS10aGF0LWlzLWF0LWxlYXN0LTMyLWJ5dGVzLWxvbmch",
        "app.security.jwt-expiration=60000"
})
class SecurityRulesTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;

    @MockitoBean private CustomUserDetailsService userDetailsService;
    @MockitoBean private IUserService userService;
    @MockitoBean private ILookupService lookupService;
    @MockitoBean private AuthenticationService authenticationService;
    @MockitoBean private ITopicService topicService;

    private final User admin = new User("admin@best.local", "x", "System", "Administrator", Role.ADMIN);
    private final User student = new User("maria@aueb.gr", "x", "Maria", "Papadopoulou", Role.STUDENT);
    private final User professor = new User("nikos@aueb.gr", "x", "Nikos", "Georgiou", Role.PROFESSOR);

    @BeforeEach
    void setUp() {
        when(userDetailsService.loadUserByUuid(admin.getUuid().toString())).thenReturn(admin);
        when(userDetailsService.loadUserByUuid(student.getUuid().toString())).thenReturn(student);
        when(userDetailsService.loadUserByUuid(professor.getUuid().toString())).thenReturn(professor);
        when(userService.getUsers(any(), any())).thenReturn(new PageDTO<>(List.of(), 0, 20, 0, 0));
    }

    private String bearer(User user) {
        return "Bearer " + jwtService.generateToken(user.getUuid().toString(), user.getRole().name());
    }

    @Test
    void departmentsAreOpenForTheRegistrationForm() throws Exception {
        mockMvc.perform(get("/api/departments")).andExpect(status().isOk());
    }

    @Test
    void noTokenMeans401() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void aStudentCannotReachTheAdminRoutes() throws Exception {
        mockMvc.perform(get("/api/users").header("Authorization", bearer(student)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }

    @Test
    void anAdminCanReachTheAdminRoutes() throws Exception {
        mockMvc.perform(get("/api/users").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void aGarbageTokenIsReportedAsInvalid() throws Exception {
        mockMvc.perform(get("/api/users").header("Authorization", "Bearer not.a.jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
    }

    @Test
    void aDeactivatedUsersTokenStopsWorkingAtOnce() throws Exception {
        String token = bearer(admin);   // εκδόθηκε όσο ο λογαριασμός ήταν ενεργός
        admin.deactivate();

        mockMvc.perform(get("/api/users").header("Authorization", token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ACCOUNT_DISABLED"));
    }

    @Test
    void meReturnsTheUserBehindTheToken() throws Exception {
        mockMvc.perform(get("/api/auth/me").header("Authorization", bearer(student)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("maria@aueb.gr"))
                .andExpect(jsonPath("$.role").value("STUDENT"));
    }

    // κατάλογος θεμάτων

    private static final String TOPIC = """
            {"title": "Graph databases", "description": "D", "academicYear": "2026-2027", "maxStudents": 1}
            """;

    @Test
    void everyLoggedInUserCanBrowseTopics() throws Exception {
        mockMvc.perform(get("/api/topics").header("Authorization", bearer(student))).andExpect(status().isOk());
        mockMvc.perform(get("/api/topics")).andExpect(status().isUnauthorized());
    }

    @Test
    void aStudentCannotCreateOrPublishTopics() throws Exception {
        mockMvc.perform(post("/api/topics").header("Authorization", bearer(student))
                        .contentType(MediaType.APPLICATION_JSON).content(TOPIC))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/topics/{uuid}/publish", java.util.UUID.randomUUID())
                        .header("Authorization", bearer(student)))
                .andExpect(status().isForbidden());
    }

    @Test
    void aProfessorCanCreateTopics() throws Exception {
        mockMvc.perform(post("/api/topics").header("Authorization", bearer(professor))
                        .contentType(MediaType.APPLICATION_JSON).content(TOPIC))
                .andExpect(status().isCreated());
    }
}
