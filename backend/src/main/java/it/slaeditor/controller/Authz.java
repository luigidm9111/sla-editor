package it.slaeditor.controller;

import it.slaeditor.service.ComponentService;
import it.slaeditor.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import javax.servlet.http.HttpServletRequest;

/**
 * Autorizzazione per proprietario. Token presente => l'utente deve coincidere. Nessun token => ammesso solo se AUTH_REQUIRED=false
 * e l'utente NON ha una password (utenti "legacy" come in tesi); gli account con password richiedono sempre il token.
 */
@Component
public class Authz {
    private final UserService users;
    private final ComponentService comps;
    private final boolean required;

    public Authz(UserService users, ComponentService comps, @Value("${app.auth-required:false}") boolean required) {
        this.users = users; this.comps = comps; this.required = required;
    }

    public boolean authRequired() { return required; }

    public void user(HttpServletRequest req, int userId) {
        Object uid = req.getAttribute(AuthInterceptor.UID);
        if (uid != null) {
            if ((Integer) uid != userId) throw new ApiException(HttpStatus.FORBIDDEN, "not your resource");
        } else if (required || users.isProtected(userId)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Bearer token required");
        }
    }

    public void component(HttpServletRequest req, int compId) { user(req, comps.get(compId).iduser()); }
}
