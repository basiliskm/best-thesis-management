package gr.aueb.cf.galaxis.api;

import gr.aueb.cf.galaxis.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.galaxis.dto.CategoryInsertDTO;
import gr.aueb.cf.galaxis.dto.CategoryReadOnlyDTO;
import gr.aueb.cf.galaxis.dto.CompanyInsertDTO;
import gr.aueb.cf.galaxis.dto.CompanyReadOnlyDTO;
import gr.aueb.cf.galaxis.dto.ErrorResponseDTO;
import gr.aueb.cf.galaxis.service.ILookupService;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Lookups", description = "Companies and categories, for forms and filters")
public class LookupRestController {
    private final ILookupService lookupService;

    @Operation(summary = "All job categories, by name")
    @GetMapping("/categories")
    public ResponseEntity<List<CategoryReadOnlyDTO>> getCategories() {
        return ResponseEntity.ok(lookupService.getAllCategories());
    }

    @Operation(summary = "All approved companies, by name; cityIds = the head office and the other offices")
    @GetMapping("/companies")
    public ResponseEntity<List<CompanyReadOnlyDTO>> getCompanies() {
        return ResponseEntity.ok(lookupService.getAllCompanies());
    }

    @Operation(summary = "Create a category (admin)", security = @SecurityRequirement(name = "Bearer Authentication"),
            responses = {
            @ApiResponse(responseCode = "201", description = "Category created"),
            @ApiResponse(responseCode = "409", description = "A category with this name exists",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PostMapping("/categories")
    public ResponseEntity<CategoryReadOnlyDTO> createCategory(@Valid @RequestBody CategoryInsertDTO dto)
            throws EntityAlreadyExistsException {
        return ResponseEntity.status(HttpStatus.CREATED).body(lookupService.createCategory(dto));
    }

    @Operation(summary = "Create a company (admin)", security = @SecurityRequirement(name = "Bearer Authentication"),
            responses = {
            @ApiResponse(responseCode = "201", description = "Company created"),
            @ApiResponse(responseCode = "400", description = "Invalid tax number or city",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "409", description = "A company with this name or tax number exists",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PostMapping("/companies")
    public ResponseEntity<CompanyReadOnlyDTO> createCompany(@Valid @RequestBody CompanyInsertDTO dto)
            throws EntityAlreadyExistsException, EntityInvalidArgumentException {
        return ResponseEntity.status(HttpStatus.CREATED).body(lookupService.createCompany(dto));
    }
}
