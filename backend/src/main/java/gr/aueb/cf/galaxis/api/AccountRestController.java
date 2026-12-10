package gr.aueb.cf.galaxis.api;

import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.galaxis.dto.ErrorResponseDTO;
import gr.aueb.cf.galaxis.dto.UserReadOnlyDTO;
import gr.aueb.cf.galaxis.model.User;
import gr.aueb.cf.galaxis.service.IAccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/account")
@RequiredArgsConstructor
@Tag(name = "Account", description = "The logged-in user's own account")
@SecurityRequirement(name = "Bearer Authentication")
public class AccountRestController {
    private final IAccountService accountService;

    @Operation(summary = "Upload a profile picture",
            description = "PNG, JPEG or WebP, at most 2 MB; the type is checked from the file's first bytes. "
                    + "The answer's avatar is the file name under GET /api/images/{name}.",
            responses = {
            @ApiResponse(responseCode = "200", description = "The account with the new picture"),
            @ApiResponse(responseCode = "400", description = "Not an image, or too large",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PutMapping(value = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UserReadOnlyDTO> changeAvatar(@RequestPart("file") MultipartFile file,
                                                        @AuthenticationPrincipal User viewer)
            throws EntityNotFoundException, EntityInvalidArgumentException {
        return ResponseEntity.ok(accountService.changeAvatar(viewer, file));
    }

    @Operation(summary = "Remove the profile picture")
    @DeleteMapping("/avatar")
    public ResponseEntity<UserReadOnlyDTO> removeAvatar(@AuthenticationPrincipal User viewer)
            throws EntityNotFoundException {
        return ResponseEntity.ok(accountService.removeAvatar(viewer));
    }
}
