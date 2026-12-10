package gr.aueb.cf.galaxis.authentication;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class WelcomeMailTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 9);

    private static CandidateRegistered maria(String firstname, String language) {
        return new CandidateRegistered(UUID.randomUUID(), "maria@example.com", firstname, "maria_p", List.of("Backend"),
                language);
    }

    @Test
    void aGreekWelcomeWithTheCrewCardAndTheLinks() {
        WelcomeMail mail = WelcomeMail.of(maria("Μαρία", "el"), "http://localhost:4200/", TODAY);

        assertThat(mail.subject()).isEqualTo("Καλώς ήρθες στο GalAxis, Μαρία!");
        assertThat(mail.html())
                .contains("<html lang=\"el\">")
                .contains("cid:logo")
                .contains("Καλώς ήρθες σε τροχιά, Μαρία!")
                .contains("maria_p").contains("Backend").contains("9 Δεκεμβρίου 2026")
                .contains("href=\"http://localhost:4200/jobs\"")
                .contains("href=\"http://localhost:4200/forgot-password\"")
                .doesNotContain("{{");
        assertThat(mail.text())
                .contains("Καλώς ήρθες σε τροχιά, Μαρία!").contains("maria_p")
                .contains("http://localhost:4200/jobs").contains("http://localhost:4200/forgot-password");
    }

    @Test
    void englishWhenTheLanguageIsMissing() {
        WelcomeMail mail = WelcomeMail.of(maria("Maria", null), "https://galaxis.example", TODAY);

        assertThat(mail.subject()).isEqualTo("Welcome to GalAxis, Maria!");
        assertThat(mail.html()).contains("<html lang=\"en\">").contains("Crew card").contains("9 December 2026")
                .contains("href=\"https://galaxis.example/jobs\"");
    }

    @Test
    void whatTheUserTypedCannotBecomeHtml() {
        WelcomeMail mail = WelcomeMail.of(maria("<a href=\"https://evil.example\">Maria</a>", "en"),
                "http://localhost:4200", TODAY);

        assertThat(mail.html()).doesNotContain("evil.example\">").contains("&lt;a href=");
    }

    @Test
    void severalSpecialtiesAreListedUnderAPluralLabel() {
        WelcomeMail mail = WelcomeMail.of(new CandidateRegistered(UUID.randomUUID(), "maria@example.com", "Μαρία",
                "maria_p", List.of("Backend", "Mobile"), "el"), "http://localhost:4200", TODAY);

        assertThat(mail.html()).contains("Ειδικότητες").contains("Backend, Mobile");
        assertThat(mail.text()).contains("Ειδικότητες: Backend, Mobile");
    }
}
