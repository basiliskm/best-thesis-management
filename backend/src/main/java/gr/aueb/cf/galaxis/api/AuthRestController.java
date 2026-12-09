package gr.aueb.cf.galaxis.api;

import gr.aueb.cf.galaxis.authentication.AuthenticationService;
import gr.aueb.cf.galaxis.authentication.ClientInfo;
import gr.aueb.cf.galaxis.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.galaxis.dto.AuthenticationRequestDTO;
import gr.aueb.cf.galaxis.dto.AuthenticationResponseDTO;
import gr.aueb.cf.galaxis.dto.CandidateRegisterDTO;
import gr.aueb.cf.galaxis.dto.ErrorResponseDTO;
import gr.aueb.cf.galaxis.dto.UserReadOnlyDTO;
import gr.aueb.cf.galaxis.dto.ValidationErrorResponseDTO;
import gr.aueb.cf.galaxis.mapper.Mapper;
import gr.aueb.cf.galaxis.model.User;
import gr.aueb.cf.galaxis.service.IUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Candidate registration, login, logout and the current user")
public class AuthRestController {

    private final AuthenticationService authenticationService;
    private final IUserService userService;
    private final Mapper mapper;

    @Operation(summary = "Register as a candidate", description = "Recruiters are created by an administrator.",
            responses = {
            @ApiResponse(responseCode = "201", description = "Candidate account created"),
            @ApiResponse(responseCode = "400", description = "Invalid fields, or a value outside its list",
                    content = @Content(schema = @Schema(implementation = ValidationErrorResponseDTO.class))),
            @ApiResponse(responseCode = "409", description = "Username or email already registered",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PostMapping("/register")
    public ResponseEntity<UserReadOnlyDTO> register(@Valid @RequestBody CandidateRegisterDTO dto,
                                                    HttpServletRequest request)
            throws EntityAlreadyExistsException, EntityInvalidArgumentException {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(userService.registerCandidate(dto, ClientInfo.of(request)));
    }

    @Operation(summary = "Log in with username (or email) and password and receive a JWT", responses = {
            @ApiResponse(responseCode = "200", description = "Token and user"),
            @ApiResponse(responseCode = "401", description = "INVALID_CREDENTIALS (wrong username or password, "
                    + "or temporarily locked) or ACCOUNT_DISABLED (right password, inactive account)",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PostMapping("/login")
    public ResponseEntity<AuthenticationResponseDTO> login(@Valid @RequestBody AuthenticationRequestDTO dto,
                                                           HttpServletRequest request) {
        return ResponseEntity.ok(authenticationService.authenticate(dto, ClientInfo.of(request)));
    }

    @Operation(summary = "Log out: every token issued so far stops working",
            security = @SecurityRequirement(name = "Bearer Authentication"),
            responses = @ApiResponse(responseCode = "204", description = "Logged out"))
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal User user, HttpServletRequest request) {
        authenticationService.logout(user, ClientInfo.of(request));
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "The logged-in user", security = @SecurityRequirement(name = "Bearer Authentication"))
    @GetMapping("/me")
    public ResponseEntity<UserReadOnlyDTO> me(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(mapper.mapToUserReadOnlyDTO(user));
    }
}
