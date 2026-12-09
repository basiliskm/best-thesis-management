package gr.aueb.cf.galaxis.authentication;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Clock;
import java.time.LocalDate;

@Component
@Slf4j
public class WelcomeMailer {
    private final HtmlMailSender mailSender;
    private final String frontendUrl;
    private final Clock clock;

    public WelcomeMailer(HtmlMailSender mailSender, @Value("${app.frontend-url}") String frontendUrl, Clock clock) {
        this.mailSender = mailSender;
        this.frontendUrl = frontendUrl;
        this.clock = clock;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCandidateRegistered(CandidateRegistered event) {
        WelcomeMail mail = WelcomeMail.of(event, frontendUrl, LocalDate.now(clock));
        try {
            mailSender.send(event.email(), mail.subject(), mail.text(), mail.html());
            log.info("Welcome email sent userId={}", event.userId());
        } catch (MailException e) {
            log.error("Welcome email failed userId={}: {}", event.userId(), e.getMessage());
        }
    }
}
