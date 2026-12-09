package gr.aueb.cf.galaxis.authentication;

import gr.aueb.cf.galaxis.model.VerificationPurpose;

import java.util.UUID;

public record VerificationCodeIssued(UUID verificationId, VerificationPurpose purpose, String email,
                                     String code, String language) {
    @Override
    public String toString() {
        return "VerificationCodeIssued[verificationId=" + verificationId + ", purpose=" + purpose + "]";
    }
}
