package gr.aueb.cf.galaxis.authentication;

import gr.aueb.cf.galaxis.core.exceptions.VerificationException;
import gr.aueb.cf.galaxis.dto.VerificationStartedDTO;
import gr.aueb.cf.galaxis.dto.VerificationTokenDTO;
import gr.aueb.cf.galaxis.model.VerificationCode;
import gr.aueb.cf.galaxis.model.VerificationPurpose;
import gr.aueb.cf.galaxis.repository.VerificationCodeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VerificationServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");
    private static final ClientInfo CLIENT = new ClientInfo("10.0.0.7", "JUnit");
    private static final String EMAIL = "maria@example.com";

    @Mock private VerificationCodeRepository repository;
    @Mock private ApplicationEventPublisher events;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private VerificationService service;

    @BeforeEach
    void setUp() {
        service = new VerificationService(repository, passwordEncoder, events, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private VerificationCode sentAgo(Duration ago, String code) {
        Instant sent = NOW.minus(ago);
        VerificationCode verification = new VerificationCode(VerificationPurpose.SIGNUP, EMAIL, null,
                passwordEncoder.encode(code), sent, VerificationService.CODE_VALID_FOR, null, null);
        ReflectionTestUtils.setField(verification, "createdAt", sent);
        return verification;
    }

    private void lastHour(VerificationCode... codes) {
        when(repository.findByEmailAndPurposeAndCreatedAtAfterOrderByCreatedAtDesc(
                eq(EMAIL), eq(VerificationPurpose.SIGNUP), any())).thenReturn(new ArrayList<>(List.of(codes)));
    }

    private VerificationCodeIssued issueAndCatchTheEvent() throws Exception {
        lastHour();
        when(repository.save(any(VerificationCode.class))).thenAnswer(call -> call.getArgument(0));
        service.issue(VerificationPurpose.SIGNUP, "Maria@Example.com", null, true, "el", CLIENT);
        ArgumentCaptor<VerificationCodeIssued> event = ArgumentCaptor.forClass(VerificationCodeIssued.class);
        verify(events).publishEvent(event.capture());
        return event.getValue();
    }

    // issue

    @Test
    void theCodeHasFiveDigitsAndOnlyItsHashIsSaved() throws Exception {
        VerificationCodeIssued event = issueAndCatchTheEvent();

        ArgumentCaptor<VerificationCode> saved = ArgumentCaptor.forClass(VerificationCode.class);
        verify(repository).save(saved.capture());
        assertThat(event.code()).matches("[1-9][0-9]{4}");
        assertThat(event.email()).isEqualTo(EMAIL);
        assertThat(event.language()).isEqualTo("el");
        assertThat(saved.getValue().getCodeHash()).doesNotContain(event.code());
        assertThat(passwordEncoder.matches(event.code(), saved.getValue().getCodeHash())).isTrue();
        assertThat(saved.getValue().getExpiresAt()).isEqualTo(NOW.plus(VerificationService.CODE_VALID_FOR));
        assertThat(saved.getValue().getIp()).isEqualTo("10.0.0.7");
        // Ούτε σε log: το event δεν δείχνει κωδικό και email όταν τυπώνεται.
        assertThat(event.toString()).doesNotContain(event.code()).doesNotContain(EMAIL);
    }

    @Test
    void aNewCodeEndsTheOlderOnes() throws Exception {
        VerificationCode older = sentAgo(Duration.ofMinutes(2), "12345");
        lastHour(older);
        when(repository.save(any(VerificationCode.class))).thenAnswer(call -> call.getArgument(0));

        VerificationStartedDTO started = service.issue(VerificationPurpose.SIGNUP, EMAIL, null, true, "en", CLIENT);

        assertThat(older.isExpiredAt(NOW)).isTrue();
        assertThat(started.resendAfterSeconds()).isEqualTo(60);
    }

    @Test
    void noNewCodeWithinAMinute() {
        lastHour(sentAgo(Duration.ofSeconds(30), "12345"));

        assertThatThrownBy(() -> service.issue(VerificationPurpose.SIGNUP, EMAIL, null, true, "en", CLIENT))
                .isInstanceOf(VerificationException.class)
                .hasFieldOrPropertyWithValue("code", "VERIFICATION_TOO_MANY_REQUESTS");
        verify(repository, never()).save(any());
        verify(events, never()).publishEvent(any());
    }

    @Test
    void atMostFiveCodesAnHour() {
        lastHour(sentAgo(Duration.ofMinutes(10), "11111"), sentAgo(Duration.ofMinutes(20), "22222"),
                sentAgo(Duration.ofMinutes(30), "33333"), sentAgo(Duration.ofMinutes(40), "44444"),
                sentAgo(Duration.ofMinutes(50), "55555"));

        assertThatThrownBy(() -> service.issue(VerificationPurpose.SIGNUP, EMAIL, null, true, "en", CLIENT))
                .isInstanceOf(VerificationException.class)
                .hasFieldOrPropertyWithValue("code", "VERIFICATION_TOO_MANY_REQUESTS");
    }

    @Test
    void anUndeliveredCodeIsSavedButNeverLeaves() throws Exception {
        lastHour();
        when(repository.save(any(VerificationCode.class))).thenAnswer(call -> call.getArgument(0));

        service.issue(VerificationPurpose.SIGNUP, EMAIL, null, false, "en", CLIENT);

        verify(repository).save(any());
        verify(events, never()).publishEvent(any());
    }

    // verify

    @Test
    void theRightCodeGivesATokenWhoseHashIsStored() throws Exception {
        VerificationCode verification = sentAgo(Duration.ofMinutes(1), "48213");
        when(repository.findByUuid(verification.getUuid())).thenReturn(Optional.of(verification));

        VerificationTokenDTO token = service.verify(verification.getUuid(), "48213");

        assertThat(token.verificationToken()).hasSizeGreaterThanOrEqualTo(43);
        assertThat(verification.getTokenHash()).isEqualTo(VerificationService.sha256(token.verificationToken()));
        assertThat(verification.getVerifiedAt()).isEqualTo(NOW);
    }

    @Test
    void aWrongCodeCountsAndTheFifthBlocks() throws Exception {
        VerificationCode verification = sentAgo(Duration.ofMinutes(1), "48213");
        when(repository.findByUuid(verification.getUuid())).thenReturn(Optional.of(verification));

        for (int i = 1; i < VerificationService.MAX_ATTEMPTS; i++) {
            assertThatThrownBy(() -> service.verify(verification.getUuid(), "11111"))
                    .hasFieldOrPropertyWithValue("code", "VERIFICATION_CODE_INVALID");
        }
        assertThatThrownBy(() -> service.verify(verification.getUuid(), "11111"))
                .hasFieldOrPropertyWithValue("code", "VERIFICATION_BLOCKED");
        assertThatThrownBy(() -> service.verify(verification.getUuid(), "48213"))
                .hasFieldOrPropertyWithValue("code", "VERIFICATION_BLOCKED");
        assertThat(verification.getAttempts()).isEqualTo(VerificationService.MAX_ATTEMPTS);
    }

    @Test
    void anExpiredOrAlreadyVerifiedCodeIsExpired() throws Exception {
        VerificationCode old = sentAgo(VerificationService.CODE_VALID_FOR, "48213");
        when(repository.findByUuid(old.getUuid())).thenReturn(Optional.of(old));
        assertThatThrownBy(() -> service.verify(old.getUuid(), "48213"))
                .hasFieldOrPropertyWithValue("code", "VERIFICATION_EXPIRED");

        VerificationCode once = sentAgo(Duration.ofMinutes(1), "48213");
        when(repository.findByUuid(once.getUuid())).thenReturn(Optional.of(once));
        service.verify(once.getUuid(), "48213");
        assertThatThrownBy(() -> service.verify(once.getUuid(), "48213"))
                .hasFieldOrPropertyWithValue("code", "VERIFICATION_EXPIRED");

        when(repository.findByUuid(any(UUID.class))).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.verify(UUID.randomUUID(), "48213"))
                .hasFieldOrPropertyWithValue("code", "VERIFICATION_EXPIRED");
    }

    // consume

    private VerificationCode verifiedAt(Instant when) {
        VerificationCode verification = sentAgo(Duration.ofMinutes(1), "48213");
        verification.markVerified(VerificationService.sha256("the-token"), when);
        when(repository.findByTokenHash(VerificationService.sha256("the-token"))).thenReturn(Optional.of(verification));
        return verification;
    }

    @Test
    void theTokenWorksOnceForItsPurposeAndEmail() throws Exception {
        VerificationCode verification = verifiedAt(NOW);

        assertThatThrownBy(() -> service.consume("the-token", VerificationPurpose.PASSWORD_RESET, null))
                .hasFieldOrPropertyWithValue("code", "VERIFICATION_TOKEN_INVALID");
        assertThatThrownBy(() -> service.consume("the-token", VerificationPurpose.SIGNUP, "other@example.com"))
                .hasFieldOrPropertyWithValue("code", "VERIFICATION_TOKEN_INVALID");

        assertThat(service.consume("the-token", VerificationPurpose.SIGNUP, "MARIA@example.com")).isSameAs(verification);
        assertThat(verification.getUsedAt()).isEqualTo(NOW);
        assertThatThrownBy(() -> service.consume("the-token", VerificationPurpose.SIGNUP, EMAIL))
                .hasFieldOrPropertyWithValue("code", "VERIFICATION_TOKEN_INVALID");
    }

    @Test
    void theTokenExpiresFifteenMinutesAfterTheCode() {
        verifiedAt(NOW.minus(VerificationService.TOKEN_VALID_FOR));

        assertThatThrownBy(() -> service.consume("the-token", VerificationPurpose.SIGNUP, EMAIL))
                .hasFieldOrPropertyWithValue("code", "VERIFICATION_TOKEN_INVALID");
    }

    @Test
    void anUnknownTokenIsInvalid() {
        when(repository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.consume("made-up", VerificationPurpose.SIGNUP, EMAIL))
                .isInstanceOf(VerificationException.class)
                .hasFieldOrPropertyWithValue("code", "VERIFICATION_TOKEN_INVALID");
    }
}
