package gr.aueb.cf.best.api;

import gr.aueb.cf.best.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.best.core.exceptions.EntityInvalidStateException;
import gr.aueb.cf.best.core.exceptions.EntityNotAuthorizedException;
import gr.aueb.cf.best.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.best.core.filters.TopicFilters;
import gr.aueb.cf.best.dto.ErrorResponseDTO;
import gr.aueb.cf.best.dto.PageDTO;
import gr.aueb.cf.best.dto.TopicInsertDTO;
import gr.aueb.cf.best.dto.TopicReadOnlyDTO;
import gr.aueb.cf.best.dto.TopicUpdateDTO;
import gr.aueb.cf.best.model.User;
import gr.aueb.cf.best.service.ITopicService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/topics")
@RequiredArgsConstructor
@Tag(name = "Thesis topics", description = "The catalogue of thesis topics")
@SecurityRequirement(name = "Bearer Authentication")
@ApiResponse(responseCode = "401", description = "Not logged in",
        content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
public class TopicRestController {
    private final ITopicService topicService;

    @Operation(summary = "Search the catalogue",
            description = "Students see published topics and their own proposals; professors also see all of "
                    + "their own topics, including drafts; admins see everything.")
    @GetMapping
    public ResponseEntity<PageDTO<TopicReadOnlyDTO>> getTopics(
            @ParameterObject TopicFilters filters,
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable,
            @AuthenticationPrincipal User viewer) {
        return ResponseEntity.ok(topicService.getTopics(filters, pageable, viewer));
    }

    @Operation(summary = "One topic", responses = {
            @ApiResponse(responseCode = "200", description = "The topic"),
            @ApiResponse(responseCode = "404", description = "No such topic, or not visible to you",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @GetMapping("/{uuid}")
    public ResponseEntity<TopicReadOnlyDTO> getTopic(@PathVariable UUID uuid, @AuthenticationPrincipal User viewer)
            throws EntityNotFoundException {
        return ResponseEntity.ok(topicService.getTopic(uuid, viewer));
    }

    @Operation(summary = "Create a topic (as a draft) in your department", responses = {
            @ApiResponse(responseCode = "201", description = "Draft created"),
            @ApiResponse(responseCode = "400", description = "Invalid fields",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "403", description = "Not a professor",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PostMapping
    public ResponseEntity<TopicReadOnlyDTO> createTopic(@Valid @RequestBody TopicInsertDTO dto,
                                                        @AuthenticationPrincipal User professor)
            throws EntityNotAuthorizedException, EntityInvalidArgumentException, EntityInvalidStateException {
        return ResponseEntity.status(HttpStatus.CREATED).body(topicService.createTopic(dto, professor));
    }

    @Operation(summary = "Change one of your topics", responses = {
            @ApiResponse(responseCode = "200", description = "Topic updated"),
            @ApiResponse(responseCode = "400", description = "Invalid fields, or fewer places than approved students",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "403", description = "You are not the supervisor of this topic",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "409", description = "The topic is archived",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PutMapping("/{uuid}")
    public ResponseEntity<TopicReadOnlyDTO> updateTopic(@PathVariable UUID uuid,
                                                        @Valid @RequestBody TopicUpdateDTO dto,
                                                        @AuthenticationPrincipal User actor)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException,
            EntityInvalidArgumentException {
        return ResponseEntity.ok(topicService.updateTopic(uuid, dto, actor));
    }

    @Operation(summary = "Publish a draft: students can see it and apply", responses = {
            @ApiResponse(responseCode = "200", description = "Topic is open"),
            @ApiResponse(responseCode = "403", description = "You are not the supervisor of this topic",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "409", description = "The topic is not a draft",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PostMapping("/{uuid}/publish")
    public ResponseEntity<TopicReadOnlyDTO> publishTopic(@PathVariable UUID uuid, @AuthenticationPrincipal User actor)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException {
        return ResponseEntity.ok(topicService.publishTopic(uuid, actor));
    }

    @Operation(summary = "Archive a topic: it leaves the catalogue", responses = {
            @ApiResponse(responseCode = "200", description = "Topic archived"),
            @ApiResponse(responseCode = "403", description = "You are not the supervisor of this topic",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "409", description = "Already archived, or it has active theses",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PostMapping("/{uuid}/archive")
    public ResponseEntity<TopicReadOnlyDTO> archiveTopic(@PathVariable UUID uuid, @AuthenticationPrincipal User actor)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException {
        return ResponseEntity.ok(topicService.archiveTopic(uuid, actor));
    }
}
