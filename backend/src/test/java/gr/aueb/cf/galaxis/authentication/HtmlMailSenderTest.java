package gr.aueb.cf.galaxis.authentication;

import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HtmlMailSenderTest {

    private final JavaMailSender javaMailSender = mock(JavaMailSender.class);
    private final HtmlMailSender sender = new HtmlMailSender(javaMailSender, "GalAxis <no-reply@galaxis.local>");

    @Test
    void htmlTextAndTheLogoTravelInOneEmail() throws Exception {
        when(javaMailSender.createMimeMessage()).thenReturn(new MimeMessage(Session.getInstance(new Properties())));

        sender.send("maria@example.com", "Θέμα", "απλό κείμενο", "<p>HTML</p><img src=\"cid:logo\">");

        ArgumentCaptor<MimeMessage> sent = ArgumentCaptor.forClass(MimeMessage.class);
        verify(javaMailSender).send(sent.capture());
        MimeMessage mail = sent.getValue();
        mail.saveChanges();
        assertThat(mail.getSubject()).isEqualTo("Θέμα");
        assertThat(mail.getFrom()[0].toString()).contains("no-reply@galaxis.local");
        assertThat(mail.getAllRecipients()[0].toString()).isEqualTo("maria@example.com");

        List<Part> parts = new ArrayList<>();
        collect(mail, parts);
        assertThat(parts).anySatisfy(part -> assertThat(part.isMimeType("text/plain")).isTrue());
        assertThat(parts).anySatisfy(part -> assertThat(part.isMimeType("text/html")).isTrue());
        assertThat(parts).anySatisfy(part -> {
            assertThat(part.isMimeType("image/png")).isTrue();
            assertThat(((MimeBodyPart) part).getContentID()).isEqualTo("<logo>");
        });
    }

    private static void collect(Part part, List<Part> leaves) throws Exception {
        if (part.getContent() instanceof MimeMultipart multipart) {
            for (int i = 0; i < multipart.getCount(); i++) {
                collect(multipart.getBodyPart(i), leaves);
            }
        } else {
            leaves.add(part);
        }
    }
}
