package it.slaeditor.dao;

import it.slaeditor.model.Component;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

@Repository
public class ComponentDao {
    private final JdbcTemplate jdbc;
    public ComponentDao(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    private static Component map(java.sql.ResultSet rs, int i) throws java.sql.SQLException {
        return new Component(rs.getInt("idcomponents"), rs.getString("name"), rs.getString("description"),
                rs.getString("componentcat"), rs.getInt("id_utente"));
    }
    private static final String SEL = "SELECT idcomponents,name,description,componentcat,id_utente FROM components ";

    public List<Component> byUser(int userId) { return jdbc.query(SEL + "WHERE id_utente=? ORDER BY idcomponents", ComponentDao::map, userId); }
    public Optional<Component> find(int id) { return jdbc.query(SEL + "WHERE idcomponents=?", ComponentDao::map, id).stream().findFirst(); }

    public int insert(String name, String desc, int userId, String type) {
        KeyHolder kh = new GeneratedKeyHolder();
        jdbc.update(c -> {
            PreparedStatement ps = c.prepareStatement("INSERT INTO components(name,description,id_utente,componentcat) VALUES (?,?,?,?)", new String[]{"idcomponents"});
            ps.setString(1, name);
            ps.setString(2, desc);
            ps.setInt(3, userId);
            ps.setString(4, type);
            return ps;
        }, kh);
        return kh.getKey().intValue();
    }
    public int delete(int id) { return jdbc.update("DELETE FROM components WHERE idcomponents=?", id); }
}
