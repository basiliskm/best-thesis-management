package gr.aueb.cf.galaxis.authentication;

import jakarta.servlet.http.HttpServletRequest;

public record ClientInfo(String ip, String userAgent) {
    public static ClientInfo of(HttpServletRequest request) {
        return new ClientInfo(request.getRemoteAddr(), request.getHeader("User-Agent"));
    }
}
