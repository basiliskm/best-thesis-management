package gr.aueb.cf.hireflow.api;

import gr.aueb.cf.hireflow.authentication.AuthenticationService;
import gr.aueb.cf.hireflow.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.hireflow.dto.AuthenticationRequestDTO;
import gr.aueb.cf.hireflow.dto.AuthenticationResponseDTO;
import gr.aueb.cf.hireflow.dto.CandidateRegisterDTO;
import gr.aueb.cf.hireflow.dto.ErrorResponseDTO;
import gr.aueb.cf.hireflow.dto.UserReadOnlyDTO;
import gr.aueb.cf.hireflow.dto.ValidationErrorResponseDTO;
import gr.aueb.cf.hireflow.mapper.Mapper;
import gr.aueb.cf.hireflow.model.User;
import gr.aueb.cf.hireflow.service.IUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Authentication", description = "Candidate registration, login and the current user")
public class AuthRestController {

    private final AuthenticationService authenticationService;
    private final IUserService userService;
    private final Mapper mapper;

    @Operation(summary = "Register as a candidate", description = "Recruiters are created by an administrator.",
            responses = {
            @ApiResponse(responseCode = "201", description = "Candidate account created"),
            @ApiResponse(responseCode = "400", description = "Invalid fields",
                    content = @Content(schema = @Schema(implementation = ValidationErrorResponseDTO.class))),
            @ApiResponse(responseCode = "409", description = "Email already registered",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PostMapping("/register")
    public ResponseEntity<UserReadOnlyDTO> register(@Valid @RequestBody CandidateRegisterDTO dto)
            throws EntityAlreadyExistsException {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.registerCandidate(dto));
    }

    @Operation(summary = "Log in with email and password and receive a JWT", responses = {
            @ApiResponse(responseCode = "200", description = "Token and user"),
            @ApiResponse(responseCode = "401", description = "Wrong email or password, or deactivated account",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PostMapping("/login")
    public ResponseEntity<AuthenticationResponseDTO> login(@Valid @RequestBody AuthenticationRequestDTO dto) {
        return ResponseEntity.ok(authenticationService.authenticate(dto));
    }

    @Operation(summary = "The logged-in user", security = @SecurityRequirement(name = "Bearer Authentication"))
    @GetMapping("/me")
    public ResponseEntity<UserReadOnlyDTO> me(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(mapper.mapToUserReadOnlyDTO(user));
    }
}
