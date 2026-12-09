package gr.aueb.cf.galaxis.api;

import gr.aueb.cf.galaxis.authentication.AuthenticationService;
import gr.aueb.cf.galaxis.authentication.ClientInfo;
import gr.aueb.cf.galaxis.authentication.CustomUserDetailsService;
import gr.aueb.cf.galaxis.authentication.JwtService;
import gr.aueb.cf.galaxis.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.galaxis.dto.AuthenticationResponseDTO;
import gr.aueb.cf.galaxis.dto.UserReadOnlyDTO;
import gr.aueb.cf.galaxis.mapper.Mapper;
import gr.aueb.cf.galaxis.service.IUserService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthRestController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(Mapper.class)
class AuthRestControllerTest {
    @Autowired private MockMvc mockMvc;

    @MockitoBean private IUserService userService;
    @MockitoBean private AuthenticationService authenticationService;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private CustomUserDetailsService userDetailsService;

    private static final String VALID_REGISTRATION = """
            {"username": "maria", "email": "maria@example.com", "password": "Secret#123", "firstname": "Maria",
             "lastname": "Papadopoulou", "employmentStatusId": 1, "jobCategoryId": 12}
            """;

    private static final UserReadOnlyDTO MARIA = new UserReadOnlyDTO("8f6c1c1e-0000-4000-8000-000000000001",
            "maria", "maria@example.com", "Maria", "Papadopoulou", "CANDIDATE", true, "EMP_FULL_TIME", "CAT_BACKEND");

    @Test
    void registerReturns201AndTheNewCandidate() throws Exception {
        when(userService.registerCandidate(any(), any())).thenReturn(MARIA);

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(VALID_REGISTRATION)
                        .header("User-Agent", "JUnit browser"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CANDIDATE"))
                .andExpect(jsonPath("$.username").value("maria"))
                .andExpect(jsonPath("$.password").doesNotExist());

        // Η IP και ο browser φτάνουν στο service, για τη γραμμή SIGNUP.
        ArgumentCaptor<ClientInfo> client = ArgumentCaptor.forClass(ClientInfo.class);
        verify(userService).registerCandidate(any(), client.capture());
        assertThat(client.getValue().ip()).isEqualTo("127.0.0.1");
        assertThat(client.getValue().userAgent()).isEqualTo("JUnit browser");
    }

    @Test
    void aRoleSentByTheClientIsIgnored() throws Exception {
        when(userService.registerCandidate(any(), any())).thenReturn(MARIA);
        String sneaky = VALID_REGISTRATION.replace("\"lastname\"", "\"role\": \"ADMIN\", \"lastname\"");

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(sneaky))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CANDIDATE"));
    }

    @Test
    void registerReportsEveryInvalidFieldByName() throws Exception {
        String invalid = """
                {"username": "no spaces!", "email": "not-an-email", "password": "weak", "firstname": "",
                 "lastname": "Papadopoulou"}
                """;

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors.username").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists())
                .andExpect(jsonPath("$.errors.firstname").exists())
                .andExpect(jsonPath("$.errors.employmentStatusId").exists())
                .andExpect(jsonPath("$.errors.jobCategoryId").exists());
        verify(userService, never()).registerCandidate(any(), any());
    }

    @Test
    void registerWithAnEmailInUseIs409() throws Exception {
        when(userService.registerCandidate(any(), any()))
                .thenThrow(new EntityAlreadyExistsException("Email", "Email maria@example.com is already registered"));

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(VALID_REGISTRATION))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EmailAlreadyExists"));
    }

    @Test
    void registerWithAUsernameInUseIs409() throws Exception {
        when(userService.registerCandidate(any(), any()))
                .thenThrow(new EntityAlreadyExistsException("Username", "Username maria is already taken"));

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(VALID_REGISTRATION))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("UsernameAlreadyExists"));
    }

    @Test
    void loginReturnsTheToken() throws Exception {
        when(authenticationService.authenticate(any(), any()))
                .thenReturn(new AuthenticationResponseDTO("jwt-token", 10800, MARIA));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"maria\", \"password\": \"Secret#123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token"))
                .andExpect(jsonPath("$.user.username").value("maria"));
    }

    @Test
    void aWrongPasswordIs401WithAMessageThatRevealsNothing() throws Exception {
        when(authenticationService.authenticate(any(), any())).thenThrow(new BadCredentialsException("Bad credentials"));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"maria\", \"password\": \"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.description")
                        .value("Wrong username or password, or the account is temporarily locked."));
    }

    @Test
    void anInactiveAccountIs401WithItsOwnCode() throws Exception {
        when(authenticationService.authenticate(any(), any())).thenThrow(new DisabledException("Account is not active"));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"maria\", \"password\": \"Secret#123\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ACCOUNT_DISABLED"));
    }
}
