package gr.aueb.cf.galaxis.authentication;

import gr.aueb.cf.galaxis.dto.AuthenticationRequestDTO;
import gr.aueb.cf.galaxis.dto.AuthenticationResponseDTO;
import gr.aueb.cf.galaxis.mapper.Mapper;
import gr.aueb.cf.galaxis.model.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthenticationService {
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final Mapper mapper;

    public AuthenticationResponseDTO authenticate(AuthenticationRequestDTO dto) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(User.normalizeEmail(dto.email()), dto.password()));

        User user = (User) authentication.getPrincipal();
        String token = jwtService.generateToken(user.getUuid().toString(), user.getRole().name());

        return new AuthenticationResponseDTO(token, jwtService.getExpirationMillis() / 1000,
                mapper.mapToUserReadOnlyDTO(user));
    }
}
