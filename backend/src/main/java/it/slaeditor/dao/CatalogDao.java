package it.slaeditor.dao;

import it.slaeditor.model.Control;
import it.slaeditor.model.Threat;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.*;

/** Categorie, threat, controlli e associazioni componente-threat / componente-controllo. */
@Repository
public class CatalogDao {
    private final JdbcTemplate jdbc;
    public CatalogDao(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public List<String> categories() { return jdbc.queryForList("SELECT categoryname FROM category ORDER BY categoryname", String.class); }
    public boolean categoryExists(String c) { return jdbc.queryForObject("SELECT COUNT(*) FROM category WHERE categoryname=?", Integer.class, c) > 0; }

    // ---- threats ----
    private static final String THR = "SELECT t.idthreats,t.threatname,t.threatdescription,t.stride,t.question,t.source FROM threats t ";

    public List<Threat> threats(String cat) {
        List<Threat> out = new ArrayList<>();
        Map<Integer, List<String>> types = new HashMap<>();
        jdbc.query("SELECT threat,category FROM threat_component_types ORDER BY category", rs -> {
            types.computeIfAbsent(rs.getInt(1), k -> new ArrayList<>()).add(rs.getString(2));
        });
        String sql = cat == null ? THR + "ORDER BY t.idthreats"
                : THR + "WHERE t.idthreats IN (SELECT threat FROM threat_component_types WHERE category=?) ORDER BY t.idthreats";
        Object[] args = cat == null ? new Object[0] : new Object[]{cat};
        jdbc.query(sql, rs -> {
            int id = rs.getInt(1);
            String st = rs.getString(4);
            out.add(new Threat(rs.getString(3), id, rs.getString(2), rs.getString(5), true, rs.getString(6), List.of(st), st,
                    types.getOrDefault(id, List.of())));
        }, args);
        return out;
    }

    public Optional<Map<String, Object>> threatBrief(int id) {
        return jdbc.queryForList("SELECT idthreats,threatname,stride,source FROM threats WHERE idthreats=?", id).stream().findFirst();
    }

    public List<Map<String, Object>> threatsOfComponent(int comp) {
        return jdbc.queryForList("SELECT t.idthreats,t.threatname,t.stride,t.source FROM threats_per_component p JOIN threats t ON t.idthreats=p.threat WHERE p.component=? ORDER BY t.idthreats", comp);
    }
    public boolean threatAllowedFor(int threat, String cat) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM threat_component_types WHERE threat=? AND category=?", Integer.class, threat, cat) > 0;
    }
    public void addThreatAssoc(int comp, int threat) {
        jdbc.update("INSERT INTO threats_per_component(component,threat) SELECT ?,? FROM (SELECT 1 AS x) d WHERE NOT EXISTS (SELECT 1 FROM threats_per_component WHERE component=? AND threat=?)", comp, threat, comp, threat);
    }
    public void deleteThreatAssoc(int comp) { jdbc.update("DELETE FROM threats_per_component WHERE component=?", comp); }

    // ---- controls ----
    private static String baseline(int minrisk) {
        return switch (minrisk) { case 1 -> "LOW"; case 2 -> "MODERATE"; case 3 -> "HIGH"; default -> "NONE"; };
    }

    private static Control ctl(java.sql.ResultSet rs) throws java.sql.SQLException {
        int min = rs.getInt("minrisk");
        int th = rs.getInt("threatid");
        Integer thr = rs.wasNull() ? null : th;
        return new Control(rs.getString("idControl"), rs.getString("controlDescription"), rs.getString("controlName"), thr,
                rs.getInt("rid"), min, rs.getString("stride"), rs.getString("threatdesc"), rs.getString("threatname"), thr,
                rs.getString("familyId"), rs.getString("familyName"), rs.getString("supplemental_guidance"), baseline(min), null, null);
    }

    /** controlli suggeriti per threat; se comp != null solo per i threat scelti per il componente */
    public List<Control> suggested(Integer comp) {
        String sql = "SELECT cs.id AS rid, c.idControl, c.controlName, c.controlDescription, c.minrisk, c.familyId, c.familyName, c.supplemental_guidance,"
                + " t.idthreats AS threatid, t.threatname, t.threatdescription AS threatdesc, t.stride FROM control_suggested cs"
                + " JOIN controls c ON c.idControl=cs.control JOIN threats t ON t.idthreats=cs.threat"
                + (comp == null ? "" : " WHERE cs.threat IN (SELECT threat FROM threats_per_component WHERE component=?)")
                + " ORDER BY t.idthreats, cs.id";
        List<Control> out = new ArrayList<>();
        jdbc.query(sql, rs -> { out.add(ctl(rs)); }, comp == null ? new Object[0] : new Object[]{comp});
        return out;
    }

    /** tutti i controlli per categoria STRIDE */
    public List<Control> byStride() {
        String sql = "SELECT cpt.id AS rid, c.idControl, c.controlName, c.controlDescription, c.minrisk, c.familyId, c.familyName, c.supplemental_guidance,"
                + " NULL AS threatid, NULL AS threatname, NULL AS threatdesc, cpt.StrideCat AS stride FROM controls_per_threat cpt"
                + " JOIN controls c ON c.idControl=cpt.controlid ORDER BY cpt.id";
        List<Control> out = new ArrayList<>();
        jdbc.query(sql, rs -> { out.add(ctl(rs)); });
        return out;
    }

    public boolean controlExists(String id) { return jdbc.queryForObject("SELECT COUNT(*) FROM controls WHERE idControl=?", Integer.class, id) > 0; }
    public void addControlAssoc(String control, int comp) {
        jdbc.update("INSERT INTO controls_selected_by_users(controlloscelto_id,componente_id) SELECT ?,? FROM (SELECT 1 AS x) d WHERE NOT EXISTS (SELECT 1 FROM controls_selected_by_users WHERE controlloscelto_id=? AND componente_id=?)", control, comp, control, comp);
    }
    public void deleteControlAssoc(int comp) { jdbc.update("DELETE FROM controls_selected_by_users WHERE componente_id=?", comp); }
    public List<Map<String, Object>> controlsOfComponent(int comp) {
        return jdbc.queryForList("SELECT c.idControl,c.controlName,c.familyName,c.minrisk FROM controls_selected_by_users s JOIN controls c ON c.idControl=s.controlloscelto_id WHERE s.componente_id=? ORDER BY c.familyId, c.control, c.enhancement", comp);
    }
}
