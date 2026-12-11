package gr.aueb.cf.galaxis.authentication;

import gr.aueb.cf.galaxis.model.VerificationPurpose;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class VerificationMailTest {

    @Test
    void aGreekSignupEmailWithTheCodeInTheSkyAndInTheText() {
        VerificationMail mail = VerificationMail.of(VerificationPurpose.SIGNUP, "48213", "el", 10, 2026);

        assertThat(mail.subject()).isEqualTo("GalAxis: ο κωδικός της εγγραφής σου");
        assertThat(mail.html())
                .contains("<html lang=\"el\">").contains("cid:logo")
                .contains("Ένα βήμα πριν την εκτόξευση").contains("Κωδικός εκτόξευσης")
                .contains(">48213<").contains("Ισχύει για 10 λεπτά")
                .doesNotContain("{{");
        assertThat(mail.text()).contains("48213").contains("10 λεπτά").contains("εγγραφή");
    }

    @Test
    void theHeadlineIsTheFirstLineOfTheMessage() {
        VerificationMail mail = VerificationMail.of(VerificationPurpose.SIGNUP, "48213", "el", 10, 2026);

        String body = mail.html().substring(mail.html().indexOf("<body"));
        String visible = body.replaceAll("(?s)<div style=\"display:none.*?</div>", "").replaceAll("(?s)<[^>]+>", " ")
                .replaceAll("&[#a-z0-9]+;", " ").trim();
        assertThat(visible).startsWith("Ένα βήμα πριν την εκτόξευση");
        assertThat(mail.text()).startsWith("Ένα βήμα πριν την εκτόξευση\n");
        assertThat(mail.html()).contains("Ένα βήμα πριν την εκτόξευση · Ο κωδικός της εγγραφής σου: 48213");
    }

    @Test
    void anEnglishResetEmailAndEnglishWhenTheLanguageIsMissing() {
        VerificationMail mail = VerificationMail.of(VerificationPurpose.PASSWORD_RESET, "48213", null, 10, 2026);

        assertThat(mail.subject()).isEqualTo("GalAxis: your password reset code");
        assertThat(mail.html()).contains("<html lang=\"en\">").contains("Back to your orbit")
                .contains("Confirmation code").contains("does not change");
        assertThat(mail.text()).contains("48213").contains("10 minutes").contains("does not change");
    }
}
