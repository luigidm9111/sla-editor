package it.slaeditor.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class RiskDao {
    private final JdbcTemplate jdbc;
    public RiskDao(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public void clear(int comp) { jdbc.update("DELETE FROM risk_scores WHERE component_id=?", comp); }
    public void insert(int comp, String mode, String key, String factorsJson, double likelihood, double impact, String level) {
        jdbc.update("INSERT INTO risk_scores(component_id,mode,scope_key,factors,likelihood,impact,risk_level) VALUES (?,?,?,?,?,?,?)",
                comp, mode, key, factorsJson, likelihood, impact, level);
    }
    public List<Map<String, Object>> list(int comp) {
        return jdbc.queryForList("SELECT mode,scope_key,factors,likelihood,impact,risk_level FROM risk_scores WHERE component_id=? ORDER BY id", comp);
    }
}
