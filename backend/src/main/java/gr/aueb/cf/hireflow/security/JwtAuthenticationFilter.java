package gr.aueb.cf.hireflow.security;

import gr.aueb.cf.hireflow.authentication.CustomUserDetailsService;
import gr.aueb.cf.hireflow.authentication.JwtService;
import gr.aueb.cf.hireflow.model.User;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    static final String AUTH_ERROR_CODE = "auth_error_code";
    static final String AUTH_ERROR = "auth_error";

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            String uuid = jwtService.extractSubject(header.substring(7));
            if (uuid != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                User user = userDetailsService.loadUserByUuid(uuid);

                if (user.isEnabled()) {
                    SecurityContextHolder.getContext().setAuthentication(
                            new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
                } else {
                    reject(request, "ACCOUNT_DISABLED", "Account is deactivated");
                }
            }
        } catch (ExpiredJwtException e) {
            reject(request, "TOKEN_EXPIRED", "Token has expired");
        } catch (JwtException | IllegalArgumentException | UsernameNotFoundException e) {
            log.warn("Invalid token: {}", e.getMessage());
            reject(request, "INVALID_TOKEN", "Invalid token");
        }

        filterChain.doFilter(request, response);
    }

    private static void reject(HttpServletRequest request, String code, String message) {
        request.setAttribute(AUTH_ERROR_CODE, code);
        request.setAttribute(AUTH_ERROR, message);
    }
}
