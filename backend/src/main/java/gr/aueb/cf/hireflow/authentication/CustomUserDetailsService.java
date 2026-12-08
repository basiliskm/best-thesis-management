package gr.aueb.cf.hireflow.authentication;

import gr.aueb.cf.hireflow.model.User;
import gr.aueb.cf.hireflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {
    private final UserRepository userRepository;

    @Override
    public User loadUserByUsername(String email) throws UsernameNotFoundException {
        return userRepository.findByEmail(User.normalizeEmail(email))
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }

    public User loadUserByUuid(String uuid) throws UsernameNotFoundException {
        try {
            return userRepository.findByUuid(UUID.fromString(uuid))
                    .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        } catch (IllegalArgumentException e) {
            throw new UsernameNotFoundException("Malformed user id");
        }
    }
}
