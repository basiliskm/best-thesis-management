package gr.aueb.cf.galaxis.api;

import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidStateException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.galaxis.dto.ApprovalsDTO;
import gr.aueb.cf.galaxis.dto.ErrorResponseDTO;
import gr.aueb.cf.galaxis.service.IApprovalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/approvals")
@RequiredArgsConstructor
@Tag(name = "Approvals (admin)", description = "New companies and employers who join an existing company")
@SecurityRequirement(name = "Bearer Authentication")
public class ApprovalRestController {
    private final IApprovalService approvalService;

    @Operation(summary = "What waits for approval: new companies and join requests")
    @GetMapping
    public ResponseEntity<ApprovalsDTO> getPending() {
        return ResponseEntity.ok(approvalService.getPending());
    }

    @Operation(summary = "Approve a new company: its employers may publish postings", responses = {
            @ApiResponse(responseCode = "204", description = "Approved"),
            @ApiResponse(responseCode = "409", description = "ApprovalInvalidState: not pending",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PutMapping("/companies/{id}/approve")
    public ResponseEntity<Void> approveCompany(@PathVariable Long id)
            throws EntityNotFoundException, EntityInvalidStateException {
        approvalService.decideCompany(id, true);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Reject a new company")
    @PutMapping("/companies/{id}/reject")
    public ResponseEntity<Void> rejectCompany(@PathVariable Long id)
            throws EntityNotFoundException, EntityInvalidStateException {
        approvalService.decideCompany(id, false);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Approve an employer who asked to join an existing company")
    @PutMapping("/members/{uuid}/approve")
    public ResponseEntity<Void> approveMember(@PathVariable UUID uuid)
            throws EntityNotFoundException, EntityInvalidStateException {
        approvalService.decideMember(uuid, true);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Reject an employer who asked to join an existing company")
    @PutMapping("/members/{uuid}/reject")
    public ResponseEntity<Void> rejectMember(@PathVariable UUID uuid)
            throws EntityNotFoundException, EntityInvalidStateException {
        approvalService.decideMember(uuid, false);
        return ResponseEntity.noContent().build();
    }
}
