package gr.aueb.cf.hireflow.api;

import gr.aueb.cf.hireflow.authentication.AuthenticationService;
import gr.aueb.cf.hireflow.authentication.CustomUserDetailsService;
import gr.aueb.cf.hireflow.authentication.JwtService;
import gr.aueb.cf.hireflow.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.hireflow.dto.AuthenticationResponseDTO;
import gr.aueb.cf.hireflow.dto.UserReadOnlyDTO;
import gr.aueb.cf.hireflow.mapper.Mapper;
import gr.aueb.cf.hireflow.service.IUserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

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
            {"email": "maria@example.com", "password": "Secret#123", "firstname": "Maria",
             "lastname": "Papadopoulou"}
            """;

    private static final UserReadOnlyDTO MARIA = new UserReadOnlyDTO(
            "8f6c1c1e-0000-4000-8000-000000000001", "maria@example.com", "Maria", "Papadopoulou", "CANDIDATE", true);

    @Test
    void registerReturns201AndTheNewCandidate() throws Exception {
        when(userService.registerCandidate(any())).thenReturn(MARIA);

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(VALID_REGISTRATION))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CANDIDATE"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void aRoleSentByTheClientIsIgnored() throws Exception {
        when(userService.registerCandidate(any())).thenReturn(MARIA);
        String sneaky = """
                {"email": "maria@example.com", "password": "Secret#123", "firstname": "Maria",
                 "lastname": "Papadopoulou", "role": "ADMIN"}
                """;

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(sneaky))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CANDIDATE"));
    }

    @Test
    void registerReportsEveryInvalidFieldByName() throws Exception {
        String invalid = """
                {"email": "not-an-email", "password": "weak", "firstname": "", "lastname": "Papadopoulou"}
                """;

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists())
                .andExpect(jsonPath("$.errors.firstname").exists());
        verify(userService, never()).registerCandidate(any());
    }

    @Test
    void registerWithAnEmailInUseIs409() throws Exception {
        when(userService.registerCandidate(any()))
                .thenThrow(new EntityAlreadyExistsException("Email", "Email maria@example.com is already registered"));

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(VALID_REGISTRATION))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EmailAlreadyExists"));
    }

    @Test
    void loginReturnsTheToken() throws Exception {
        when(authenticationService.authenticate(any()))
                .thenReturn(new AuthenticationResponseDTO("jwt-token", 10800, MARIA));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"maria@example.com\", \"password\": \"Secret#123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token"))
                .andExpect(jsonPath("$.user.email").value("maria@example.com"));
    }

    @Test
    void aWrongPasswordIs401() throws Exception {
        when(authenticationService.authenticate(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"maria@example.com\", \"password\": \"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }
}
