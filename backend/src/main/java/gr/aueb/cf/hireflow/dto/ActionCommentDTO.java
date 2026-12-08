package gr.aueb.cf.hireflow.dto;

import jakarta.validation.constraints.Size;

public record ActionCommentDTO(
        @Size(max = 1000, message = "At most 1000 characters")
        String comment
) {
    public static String commentOf(ActionCommentDTO dto) {
        return dto == null ? null : dto.comment();
    }
}
