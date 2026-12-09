package gr.aueb.cf.galaxis.authentication;

import java.util.UUID;

public record CandidateRegistered(UUID userId, String email, String firstname, String username, String specialty,
                                  String language) {
    @Override
    public String toString() {
        return "CandidateRegistered[userId=" + userId + "]";
    }
}
