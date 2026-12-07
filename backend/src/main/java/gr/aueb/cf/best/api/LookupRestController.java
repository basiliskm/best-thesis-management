package gr.aueb.cf.best.api;

import gr.aueb.cf.best.dto.DepartmentReadOnlyDTO;
import gr.aueb.cf.best.service.ILookupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Lookups", description = "Reference data for forms and filters")
public class LookupRestController {

    private final ILookupService lookupService;

    @Operation(summary = "All departments, grouped by university")
    @GetMapping("/departments")
    public ResponseEntity<List<DepartmentReadOnlyDTO>> getDepartments() {
        return ResponseEntity.ok(lookupService.getAllDepartments());
    }
}
