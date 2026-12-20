package it.slaeditor.dao;

import it.slaeditor.model.User;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

@Repository
public class UserDao {
    private final JdbcTemplate jdbc;
    public UserDao(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    private static User map(java.sql.ResultSet rs, int i) throws java.sql.SQLException {
        return new User(rs.getInt("idusers"), rs.getString("name"), rs.getString("surname"), rs.getString("password_hash"));
    }

    public Optional<User> findByName(String name, String surname) {
        return jdbc.query("SELECT idusers,name,surname,password_hash FROM users WHERE name=? AND surname=?", UserDao::map, name, surname).stream().findFirst();
    }

    public Optional<User> find(int id) {
        return jdbc.query("SELECT idusers,name,surname,password_hash FROM users WHERE idusers=?", UserDao::map, id).stream().findFirst();
    }

    public int insert(String name, String surname, String hash) {
        KeyHolder kh = new GeneratedKeyHolder();
        jdbc.update(c -> {
            PreparedStatement ps = c.prepareStatement("INSERT INTO users(name,surname,password_hash) VALUES (?,?,?)", new String[]{"idusers"});
            ps.setString(1, name);
            ps.setString(2, surname);
            ps.setString(3, hash);
            return ps;
        }, kh);
        return kh.getKey().intValue();
    }

    public void setHash(int id, String hash) { jdbc.update("UPDATE users SET password_hash=? WHERE idusers=?", hash, id); }

    public void saveImage(int id, byte[] data, String type) {
        jdbc.update("UPDATE users SET image=?, image_type=? WHERE idusers=?", data, type, id);
    }

    /** @return {bytes, contentType} oppure empty */
    public Optional<Object[]> loadImage(int id) {
        List<Object[]> l = jdbc.query("SELECT image,image_type FROM users WHERE idusers=? AND image IS NOT NULL",
                (rs, i) -> new Object[]{rs.getBytes(1), rs.getString(2)}, id);
        return l.stream().findFirst();
    }

    // ---- token di sessione (solo SHA-256) ----
    public void insertToken(String hash, int userId, Timestamp expires) {
        jdbc.update("INSERT INTO auth_tokens(token_hash,user_id,expires_at) VALUES (?,?,?)", hash, userId, expires);
    }
    public Optional<Integer> userByToken(String hash, Timestamp now) {
        return jdbc.query("SELECT user_id FROM auth_tokens WHERE token_hash=? AND expires_at>?", (rs, i) -> rs.getInt(1), hash, now).stream().findFirst();
    }
    public void deleteToken(String hash) { jdbc.update("DELETE FROM auth_tokens WHERE token_hash=?", hash); }
    public void purgeTokens(Timestamp now) { jdbc.update("DELETE FROM auth_tokens WHERE expires_at<=?", now); }
}
