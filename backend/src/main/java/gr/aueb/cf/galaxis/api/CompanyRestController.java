package gr.aueb.cf.galaxis.api;

import gr.aueb.cf.galaxis.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotAuthorizedException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.galaxis.dto.CompanyProfileDTO;
import gr.aueb.cf.galaxis.dto.CompanyUpdateDTO;
import gr.aueb.cf.galaxis.dto.ErrorResponseDTO;
import gr.aueb.cf.galaxis.model.User;
import gr.aueb.cf.galaxis.service.ICompanyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/companies")
@RequiredArgsConstructor
@Tag(name = "Companies", description = "The page of a company and its editing")
public class CompanyRestController {
    private final ICompanyService companyService;

    @Operation(summary = "The profile of a company and its open jobs",
            description = "Public for approved companies. A company that waits for approval is shown only to its "
                    + "employers and to admins; editable says whether the viewer may change it.",
            responses = {
            @ApiResponse(responseCode = "200", description = "The company"),
            @ApiResponse(responseCode = "404", description = "No such company, or not visible",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<CompanyProfileDTO> getCompany(@PathVariable Long id, @AuthenticationPrincipal User viewer)
            throws EntityNotFoundException {
        return ResponseEntity.ok(companyService.getProfile(id, viewer));
    }

    @Operation(summary = "Upload the company logo (its approved employers, or an admin)",
            description = "PNG, JPEG or WebP, at most 2 MB. The answer's logo is the file name under GET /api/images/{name}.",
            security = @SecurityRequirement(name = "Bearer Authentication"),
            responses = {
            @ApiResponse(responseCode = "200", description = "The company with the new logo"),
            @ApiResponse(responseCode = "400", description = "Not an image, or too large",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "403", description = "Not an employer of this company",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PutMapping(value = "/{id}/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CompanyProfileDTO> changeLogo(@PathVariable Long id, @RequestPart("file") MultipartFile file,
                                                        @AuthenticationPrincipal User viewer)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidArgumentException {
        return ResponseEntity.ok(companyService.changeLogo(id, file, viewer));
    }

    @Operation(summary = "Remove the company logo", security = @SecurityRequirement(name = "Bearer Authentication"))
    @DeleteMapping("/{id}/logo")
    public ResponseEntity<CompanyProfileDTO> removeLogo(@PathVariable Long id, @AuthenticationPrincipal User viewer)
            throws EntityNotFoundException, EntityNotAuthorizedException {
        return ResponseEntity.ok(companyService.removeLogo(id, viewer));
    }

    @Operation(summary = "Edit a company (its approved employers, or an admin)",
            description = "Only an admin changes a tax number that exists; an employer may fill it in when it is empty.",
            security = @SecurityRequirement(name = "Bearer Authentication"),
            responses = {
            @ApiResponse(responseCode = "200", description = "The company after the change"),
            @ApiResponse(responseCode = "400", description = "Invalid field, list value or tax number",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "403", description = "Not an employer of this company",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "409", description = "The name or the tax number belongs to another company",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PutMapping("/{id}")
    public ResponseEntity<CompanyProfileDTO> updateCompany(@PathVariable Long id,
                                                           @Valid @RequestBody CompanyUpdateDTO dto,
                                                           @AuthenticationPrincipal User viewer)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidArgumentException,
            EntityAlreadyExistsException {
        return ResponseEntity.ok(companyService.update(id, dto, viewer));
    }
}
