package gr.aueb.cf.galaxis.model;

import gr.aueb.cf.galaxis.model.converter.LoginEventConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "user_log")
public class UserLog extends AbstractEntity {
    public static final int MAX_IP_LENGTH = 45;
    public static final int MAX_USER_AGENT_LENGTH = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", updatable = false)
    private User user;

    @Column(name = "log_date", nullable = false, updatable = false, columnDefinition = "DATETIME(6)")
    private Instant logDate;

    @Convert(converter = LoginEventConverter.class)
    @Column(name = "event_id", nullable = false, updatable = false)
    private LoginEvent event;

    @Column(length = MAX_IP_LENGTH, updatable = false)
    private String ip;

    @Column(name = "user_agent", length = MAX_USER_AGENT_LENGTH, updatable = false)
    private String userAgent;

    public UserLog(User user, LoginEvent event, Instant logDate, String ip, String userAgent) {
        this.user = user;
        this.event = event;
        this.logDate = logDate;
        this.ip = cut(ip, MAX_IP_LENGTH);
        this.userAgent = cut(userAgent, MAX_USER_AGENT_LENGTH);
    }

    private static String cut(String text, int max) {
        return text == null || text.length() <= max ? text : text.substring(0, max);
    }
}
