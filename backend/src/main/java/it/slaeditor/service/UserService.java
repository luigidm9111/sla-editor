package it.slaeditor.service;

import it.slaeditor.controller.ApiException;
import it.slaeditor.dao.UserDao;
import it.slaeditor.model.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Utenti, password (BCrypt), token di sessione (opachi, 256 bit, salvati come SHA-256) e schema di sistema. */
@Service
public class UserService {
    private final UserDao dao;
    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder(10);
    private final SecureRandom rnd = new SecureRandom();
    private final long ttlHours;
    private final Map<String, int[]> failures = new ConcurrentHashMap<>(); // key -> {count, windowStartEpochSec}

    public UserService(UserDao dao, @Value("${app.token-ttl-hours:24}") long ttlHours) { this.dao = dao; this.ttlHours = ttlHours; }

    private static void validName(String n, String s) {
        if (n == null || n.isBlank() || n.length() > 25) throw new ApiException(HttpStatus.BAD_REQUEST, "name required (max 25)");
        if (s == null || s.isBlank() || s.length() > 45) throw new ApiException(HttpStatus.BAD_REQUEST, "surname required (max 45)");
    }

    /** POST /user/{Name}/{Surname} (legacy, senza credenziali) */
    public int registerLegacy(String name, String surname) {
        validName(name, surname);
        Optional<User> ex = dao.findByName(name.trim(), surname.trim());
        if (ex.isPresent()) {
            if (ex.get().passwordHash() != null) throw new ApiException(HttpStatus.FORBIDDEN, "account protected by password: use /auth/login");
            return ex.get().id();
        }
        return dao.insert(name.trim(), surname.trim(), null);
    }

    /** GET /user/{Name}/{Surname} */
    public int findLegacy(String name, String surname) {
        User u = dao.findByName(name.trim(), surname.trim()).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "user not found"));
        if (u.passwordHash() != null) throw new ApiException(HttpStatus.FORBIDDEN, "account protected by password: use /auth/login");
        return u.id();
    }

    public Map<String, Object> register(String name, String surname, String password) {
        validName(name, surname);
        if (password == null || password.length() < 8 || password.length() > 72) throw new ApiException(HttpStatus.BAD_REQUEST, "password 8..72 chars");
        Optional<User> ex = dao.findByName(name.trim(), surname.trim());
        int id;
        if (ex.isPresent()) {
            // un utente legacy senza password puo' essere "rivendicato" una sola volta
            if (ex.get().passwordHash() != null) throw new ApiException(HttpStatus.CONFLICT, "user already registered");
            id = ex.get().id();
            dao.setHash(id, bcrypt.encode(password));
        } else id = dao.insert(name.trim(), surname.trim(), bcrypt.encode(password));
        return session(id, name.trim(), surname.trim());
    }

    public Map<String, Object> login(String name, String surname, String password) {
        if (name == null || surname == null || password == null) throw new ApiException(HttpStatus.BAD_REQUEST, "name, surname, password required");
        String key = name.trim().toLowerCase() + "/" + surname.trim().toLowerCase();
        int[] f = failures.get(key);
        long now = Instant.now().getEpochSecond();
        if (f != null && now - f[1] < 300 && f[0] >= 5) throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "too many attempts, retry later");
        User u = dao.findByName(name.trim(), surname.trim()).orElse(null);
        boolean ok = u != null && u.passwordHash() != null && bcrypt.matches(password, u.passwordHash());
        if (!ok) {
            failures.compute(key, (k, v) -> v == null || now - v[1] >= 300 ? new int[]{1, (int) now} : new int[]{v[0] + 1, v[1]});
            throw new ApiException(HttpStatus.UNAUTHORIZED, "invalid credentials");
        }
        failures.remove(key);
        return session(u.id(), u.name(), u.surname());
    }

    private Map<String, Object> session(int id, String name, String surname) {
        byte[] b = new byte[32];
        rnd.nextBytes(b);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(b);
        Instant exp = Instant.now().plus(ttlHours, ChronoUnit.HOURS);
        dao.purgeTokens(Timestamp.from(Instant.now()));
        dao.insertToken(sha256(token), id, Timestamp.from(exp));
        return Map.of("id", id, "name", name, "surname", surname, "token", token, "expiresAt", exp.toString());
    }

    public Optional<Integer> userForToken(String token) { return dao.userByToken(sha256(token), Timestamp.from(Instant.now())); }
    public void logout(String token) { dao.deleteToken(sha256(token)); }
    public Optional<User> find(int id) { return dao.find(id); }
    public boolean isProtected(int id) { return dao.find(id).map(u -> u.passwordHash() != null).orElse(false); }

    static String sha256(String s) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte x : d) sb.append(String.format("%02x", x));
            return sb.toString();
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    // ---- schema di sistema ----
    public void saveImage(int userId, byte[] data) {
        String type;
        if (data.length > 3 && (data[0] & 0xff) == 0xff && (data[1] & 0xff) == 0xd8) type = "image/jpeg";
        else if (data.length > 8 && (data[0] & 0xff) == 0x89 && data[1] == 'P' && data[2] == 'N' && data[3] == 'G') type = "image/png";
        else throw new ApiException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "only JPEG/PNG images");
        if (dao.find(userId).isEmpty()) throw new ApiException(HttpStatus.NOT_FOUND, "user not found");
        dao.saveImage(userId, data, type);
    }
    public Object[] loadImage(int userId) {
        return dao.loadImage(userId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "no scheme uploaded"));
    }
}
