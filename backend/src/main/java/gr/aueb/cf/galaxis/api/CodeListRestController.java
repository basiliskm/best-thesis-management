package gr.aueb.cf.galaxis.api;

import gr.aueb.cf.galaxis.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidStateException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.galaxis.dto.CodeListOrderDTO;
import gr.aueb.cf.galaxis.dto.CodeListReadOnlyDTO;
import gr.aueb.cf.galaxis.dto.CodeListValueAdminDTO;
import gr.aueb.cf.galaxis.dto.CodeListValueDTO;
import gr.aueb.cf.galaxis.dto.CodeListValueInsertDTO;
import gr.aueb.cf.galaxis.dto.ErrorResponseDTO;
import gr.aueb.cf.galaxis.service.ICodeListService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/code-lists")
@RequiredArgsConstructor
@Tag(name = "Code lists", description = "Values of the application lists, for dropdowns")
public class CodeListRestController {
    private final ICodeListService codeListService;

    @Operation(summary = "The active values of a list, in display order",
            description = "e.g. EMPLOYMENT_STATUS, JOB_CATEGORY, WORK_MODE, EMPLOYMENT_TYPE",
            responses = {
            @ApiResponse(responseCode = "200", description = "The values"),
            @ApiResponse(responseCode = "404", description = "No such list",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @GetMapping("/{code}")
    public ResponseEntity<List<CodeListValueDTO>> getValues(@PathVariable String code) throws EntityNotFoundException {
        return ResponseEntity.ok(codeListService.getActiveValues(code));
    }

    // ο admin

    @Operation(summary = "Every list, and whether the admin may change it (admin)")
    @GetMapping
    public ResponseEntity<List<CodeListReadOnlyDTO>> getLists() {
        return ResponseEntity.ok(codeListService.getLists());
    }

    @Operation(summary = "Every value of a list, inactive ones too, with how many records use each (admin)")
    @GetMapping("/{code}/values")
    public ResponseEntity<List<CodeListValueAdminDTO>> getAllValues(@PathVariable String code)
            throws EntityNotFoundException {
        return ResponseEntity.ok(codeListService.getAllValues(code));
    }

    @Operation(summary = "Add a value at the end of a list the admin may change (admin)", responses = {
            @ApiResponse(responseCode = "201", description = "The new value"),
            @ApiResponse(responseCode = "409", description = "The list is used by the code, or the name exists",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PostMapping("/{code}/values")
    public ResponseEntity<CodeListValueAdminDTO> addValue(@PathVariable String code,
                                                          @Valid @RequestBody CodeListValueInsertDTO dto)
            throws EntityNotFoundException, EntityInvalidStateException, EntityAlreadyExistsException,
            EntityInvalidArgumentException {
        return ResponseEntity.status(HttpStatus.CREATED).body(codeListService.addValue(code, dto));
    }

    @Operation(summary = "New names, icon or map position of a value; its code stays (admin)")
    @PutMapping("/{code}/values/{id}")
    public ResponseEntity<CodeListValueAdminDTO> renameValue(@PathVariable String code, @PathVariable Long id,
                                                             @Valid @RequestBody CodeListValueInsertDTO dto)
            throws EntityNotFoundException, EntityInvalidStateException, EntityAlreadyExistsException,
            EntityInvalidArgumentException {
        return ResponseEntity.ok(codeListService.renameValue(code, id, dto));
    }

    @Operation(summary = "New order of a list: every value id once (admin)")
    @PutMapping("/{code}/order")
    public ResponseEntity<List<CodeListValueAdminDTO>> reorder(@PathVariable String code,
                                                               @Valid @RequestBody CodeListOrderDTO dto)
            throws EntityNotFoundException, EntityInvalidStateException, EntityInvalidArgumentException {
        return ResponseEntity.ok(codeListService.reorder(code, dto));
    }

    @Operation(summary = "No longer offered for new records; the last active value stays (admin)")
    @PutMapping("/{code}/values/{id}/deactivate")
    public ResponseEntity<CodeListValueAdminDTO> deactivateValue(@PathVariable String code, @PathVariable Long id)
            throws EntityNotFoundException, EntityInvalidStateException {
        return ResponseEntity.ok(codeListService.deactivateValue(code, id));
    }

    @Operation(summary = "Offered again for new records (admin)")
    @PutMapping("/{code}/values/{id}/activate")
    public ResponseEntity<CodeListValueAdminDTO> activateValue(@PathVariable String code, @PathVariable Long id)
            throws EntityNotFoundException, EntityInvalidStateException {
        return ResponseEntity.ok(codeListService.activateValue(code, id));
    }

    @Operation(summary = "Delete a value that no record uses (admin)", responses = {
            @ApiResponse(responseCode = "204", description = "Deleted"),
            @ApiResponse(responseCode = "409", description = "Used by records: deactivate it instead",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @DeleteMapping("/{code}/values/{id}")
    public ResponseEntity<Void> deleteValue(@PathVariable String code, @PathVariable Long id)
            throws EntityNotFoundException, EntityInvalidStateException {
        codeListService.deleteValue(code, id);
        return ResponseEntity.noContent().build();
    }
}
