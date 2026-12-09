package gr.aueb.cf.galaxis.api;

import gr.aueb.cf.galaxis.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.galaxis.dto.CodeListValueDTO;
import gr.aueb.cf.galaxis.dto.ErrorResponseDTO;
import gr.aueb.cf.galaxis.service.ICodeListService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
}
