package gr.aueb.cf.hireflow.security;

import gr.aueb.cf.hireflow.dto.ErrorResponseDTO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

@Component
@RequiredArgsConstructor
@Slf4j
public class CustomAuthenticationEntryPoint implements AuthenticationEntryPoint {
    private final ObjectMapper objectMapper;

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException e) throws IOException {
        Object code = request.getAttribute(JwtAuthenticationFilter.AUTH_ERROR_CODE);
        Object message = request.getAttribute(JwtAuthenticationFilter.AUTH_ERROR);

        ErrorResponseDTO body = code != null
                ? new ErrorResponseDTO((String) code, (String) message)
                : new ErrorResponseDTO("UNAUTHORIZED", "Authentication required");

        log.warn("Unauthenticated request uri={}, code={}", request.getRequestURI(), body.code());

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json; charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }
}
