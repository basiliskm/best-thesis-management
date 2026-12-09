package gr.aueb.cf.galaxis.authentication;

import gr.aueb.cf.galaxis.model.LoginEvent;
import gr.aueb.cf.galaxis.model.User;
import gr.aueb.cf.galaxis.model.UserLog;
import gr.aueb.cf.galaxis.repository.UserLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;

@Component
@RequiredArgsConstructor
public class LoginHistory {
    private final UserLogRepository userLogRepository;
    private final Clock clock;

    public void record(User user, LoginEvent event, ClientInfo client) {
        userLogRepository.save(new UserLog(user, event, Instant.now(clock),
                client == null ? null : client.ip(),
                client == null ? null : client.userAgent()));
    }
}
