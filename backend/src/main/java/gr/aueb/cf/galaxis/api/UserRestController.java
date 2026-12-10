package gr.aueb.cf.galaxis.api;

import gr.aueb.cf.galaxis.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.galaxis.dto.PageDTO;
import gr.aueb.cf.galaxis.dto.RecruiterInsertDTO;
import gr.aueb.cf.galaxis.dto.UserReadOnlyDTO;
import gr.aueb.cf.galaxis.model.Role;
import gr.aueb.cf.galaxis.model.User;
import gr.aueb.cf.galaxis.service.IUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "Users (admin)", description = "Accounts and recruiters, for administrators")
@SecurityRequirement(name = "Bearer Authentication")
public class UserRestController {
    private final IUserService userService;

    @Operation(summary = "All users, optionally of one role or matching a text (name, username, email), paginated")
    @GetMapping
    public ResponseEntity<PageDTO<UserReadOnlyDTO>> getUsers(
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) String q,
            @ParameterObject @PageableDefault(size = 20, sort = { "lastname", "firstname" }, direction = Sort.Direction.ASC)
            Pageable pageable) {
        return ResponseEntity.ok(userService.getUsers(role, q, pageable));
    }

    @Operation(summary = "Create a recruiter account, linked to a company")
    @PostMapping("/recruiters")
    public ResponseEntity<UserReadOnlyDTO> createRecruiter(@Valid @RequestBody RecruiterInsertDTO dto)
            throws EntityAlreadyExistsException, EntityInvalidArgumentException {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.createRecruiter(dto));
    }

    @Operation(summary = "Activate an account")
    @PutMapping("/{uuid}/activate")
    public ResponseEntity<UserReadOnlyDTO> activate(@PathVariable UUID uuid, @AuthenticationPrincipal User admin)
            throws EntityNotFoundException, EntityInvalidArgumentException {
        return ResponseEntity.ok(userService.setActive(uuid, true, admin));
    }

    @Operation(summary = "Give a user the administrator right, next to their type")
    @PutMapping("/{uuid}/admin")
    public ResponseEntity<UserReadOnlyDTO> grantAdmin(@PathVariable UUID uuid, @AuthenticationPrincipal User admin)
            throws EntityNotFoundException, EntityInvalidArgumentException {
        return ResponseEntity.ok(userService.setAdmin(uuid, true, admin));
    }

    @Operation(summary = "Take the administrator right back; their type stays")
    @DeleteMapping("/{uuid}/admin")
    public ResponseEntity<UserReadOnlyDTO> revokeAdmin(@PathVariable UUID uuid, @AuthenticationPrincipal User admin)
            throws EntityNotFoundException, EntityInvalidArgumentException {
        return ResponseEntity.ok(userService.setAdmin(uuid, false, admin));
    }

    @Operation(summary = "Deactivate an account: it can no longer log in, and its tokens stop working")
    @PutMapping("/{uuid}/deactivate")
    public ResponseEntity<UserReadOnlyDTO> deactivate(@PathVariable UUID uuid, @AuthenticationPrincipal User admin)
            throws EntityNotFoundException, EntityInvalidArgumentException {
        return ResponseEntity.ok(userService.setActive(uuid, false, admin));
    }
}
