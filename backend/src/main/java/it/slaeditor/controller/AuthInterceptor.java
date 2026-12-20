package it.slaeditor.controller;

import it.slaeditor.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Optional;
import java.util.Set;

/** Legge "Authorization: Bearer <token>" e mette l'id utente in request attribute "uid". Con AUTH_REQUIRED=true tutto tranne le rotte pubbliche richiede il token. */
@Component
public class AuthInterceptor implements HandlerInterceptor {
    public static final String UID = "sla.uid";
    public static final String TOKEN = "sla.token";
    private static final Set<String> PUBLIC = Set.of("categories", "health", "auth/register", "auth/login", "riskfactors", "risk/calc", "assistant/status", "assistant/catalog2026");
    private final UserService users;
    private final boolean required;
    private final String base;

    public AuthInterceptor(UserService users, @Value("${app.auth-required:false}") boolean required, @Value("${app.api-base}") String base) {
        this.users = users; this.required = required; this.base = base;
    }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
        if ("OPTIONS".equals(req.getMethod())) return true;
        String h = req.getHeader("Authorization");
        if (h != null && h.regionMatches(true, 0, "Bearer ", 0, 7)) {
            String tok = h.substring(7).trim();
            Optional<Integer> uid = users.userForToken(tok);
            if (uid.isEmpty()) throw new ApiException(HttpStatus.UNAUTHORIZED, "invalid or expired token");
            req.setAttribute(UID, uid.get());
            req.setAttribute(TOKEN, tok);
        } else if (required) {
            String path = req.getRequestURI().substring(req.getContextPath().length());
            String rel = path.startsWith(base + "/") ? path.substring(base.length() + 1) : path;
            if (!PUBLIC.contains(rel)) throw new ApiException(HttpStatus.UNAUTHORIZED, "Bearer token required");
        }
        return true;
    }
}
