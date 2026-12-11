package gr.aueb.cf.galaxis.dto;

import java.time.Instant;

public record CompanyRecruiterDTO(
        String uuid,
        String firstname,
        String lastname,
        String email,
        Instant registered,
        boolean hr,
        boolean active
) {
}
