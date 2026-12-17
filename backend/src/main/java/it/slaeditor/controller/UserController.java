package it.slaeditor.controller;

import it.slaeditor.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

@RestController
@RequestMapping("${app.api-base}")
public class UserController {
    private final UserService users;
    private final Authz authz;

    public UserController(UserService users, Authz authz) { this.users = users; this.authz = authz; }

    /** App.C: registra utente, ritorna id (text/plain) */
    @PostMapping(value = "/user/{name}/{surname}", produces = MediaType.TEXT_PLAIN_VALUE)
    public String register(@PathVariable String name, @PathVariable String surname) {
        legacyAllowed();
        return String.valueOf(users.registerLegacy(name, surname));
    }

    /** App.C: id di un utente esistente (text/plain) */
    @GetMapping(value = "/user/{name}/{surname}", produces = MediaType.TEXT_PLAIN_VALUE)
    public String find(@PathVariable String name, @PathVariable String surname) {
        legacyAllowed();
        return String.valueOf(users.findLegacy(name, surname));
    }

    private void legacyAllowed() {
        if (authz.authRequired()) throw new ApiException(HttpStatus.FORBIDDEN, "legacy registration disabled (AUTH_REQUIRED=true): use /auth/register");
    }

    // ---- estensione: registrazione/login con password (BCrypt) e token di sessione ----
    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> authRegister(@RequestBody Map<String, String> b) {
        return users.register(b.get("name"), b.get("surname"), b.get("password"));
    }

    @PostMapping("/auth/login")
    public Map<String, Object> login(@RequestBody Map<String, String> b) {
        return users.login(b.get("name"), b.get("surname"), b.get("password"));
    }

    @PostMapping("/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest req) {
        Object t = req.getAttribute(AuthInterceptor.TOKEN);
        if (t == null) throw new ApiException(HttpStatus.UNAUTHORIZED, "Bearer token required");
        users.logout((String) t);
    }

    @GetMapping("/auth/me")
    public Map<String, Object> me(HttpServletRequest req) {
        Object uid = req.getAttribute(AuthInterceptor.UID);
        if (uid == null) throw new ApiException(HttpStatus.UNAUTHORIZED, "Bearer token required");
        var u = users.find((Integer) uid).orElseThrow();
        return Map.of("id", u.id(), "name", u.name(), "surname", u.surname());
    }
}
