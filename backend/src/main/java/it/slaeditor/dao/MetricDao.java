package it.slaeditor.dao;

import it.slaeditor.model.Metric;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.*;

/** Metriche: una riga DB per (metrica, controllo NIST); qui raggruppate per seq. */
@Repository
public class MetricDao {
    private final JdbcTemplate jdbc;
    public MetricDao(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    private static final String COLS = "idmetrics,seq,metricname,metricdescr,formula,`value`,unit,defaultt,`min`,`max`,operator,nistcontrol,threatname,threats_idthreats,source,ccm,(SELECT t.stride FROM threats t WHERE t.idthreats=m.threats_idthreats) AS thr_stride";

    private List<Metric> group(String where, int comp, Set<String> selectedControls, Object... args) {
        Map<Integer, Metric> out = new LinkedHashMap<>();
        Map<Integer, List<String>> nist = new HashMap<>();
        Map<Integer, List<String>> valid = new HashMap<>();
        jdbc.query("SELECT " + COLS + " FROM metrics m " + where + " ORDER BY seq, idmetrics", rs -> {
            int seq = rs.getInt("seq");
            String n = rs.getString("nistcontrol");
            if (n != null) {
                nist.computeIfAbsent(seq, k -> new ArrayList<>()).add(n);
                if (selectedControls.contains(n)) valid.computeIfAbsent(seq, k -> new ArrayList<>()).add(n);
            }
            if (!out.containsKey(seq)) {
                String val = rs.getString("value");
                String def = rs.getString("defaultt");
                Integer min = num(rs.getString("min")), max = num(rs.getString("max"));
                int th = rs.getInt("threats_idthreats");
                Integer thr = rs.wasNull() ? null : th;
                out.put(seq, new Metric(comp, def != null && def.equalsIgnoreCase("yes"), rs.getString("formula"), seq, 0, 0, max,
                        rs.getString("metricdescr"), rs.getString("metricname"), min, null, rs.getString("operator"),
                        val != null && val.trim().equalsIgnoreCase("yes / no"), rs.getString("unit"), val, def, null,
                        rs.getString("threatname"), thr, rs.getString("source"), rs.getString("ccm"), null, null, rs.getString("thr_stride")));
            }
        }, args);
        List<Metric> res = new ArrayList<>();
        for (Metric m : out.values()) {
            res.add(new Metric(m.componenteid(), m.def(), m.formula(), m.id(), m.input1(), m.input2(), m.max(), m.metricdescr(),
                    m.metricname(), m.min(), String.join(",", nist.getOrDefault(m.id(), List.of())), m.op(), m.outputYesNo(), m.unit(),
                    m.value(), m.defaultValue(), valid.getOrDefault(m.id(), List.of()), m.threatname(), m.threatid(), m.source(), m.ccm(), null, null, m.stride()));
        }
        return res;
    }
    private static Integer num(String s) {
        try { return s == null ? null : Integer.valueOf(s.trim()); } catch (NumberFormatException e) { return null; }
    }

    /** metriche valide per i controlli scelti dal componente (GET /metrics/{id}) */
    public List<Metric> forControls(int comp, Set<String> selected) {
        if (selected.isEmpty()) return List.of();
        return group("WHERE m.seq IN (SELECT seq FROM metrics WHERE nistcontrol IN (SELECT controlloscelto_id FROM controls_selected_by_users WHERE componente_id=?))", comp, selected, comp);
    }
    /** metriche associate ai threat scelti dal componente (Select Security Metrics (2)) */
    public List<Metric> forThreats(int comp) {
        return group("WHERE m.seq IN (SELECT seq FROM metrics WHERE threats_idthreats IN (SELECT threat FROM threats_per_component WHERE component=?))", comp, Set.of(), comp);
    }
    public List<Metric> all() { return group("", 0, Set.of()); }

    // ---- selezione ----
    public Map<Integer, String> selected(int comp) {
        Map<Integer, String> m = new LinkedHashMap<>();
        jdbc.query("SELECT metric_seq,target_value FROM metrics_selected WHERE component_id=? ORDER BY metric_seq", rs -> { m.put(rs.getInt(1), rs.getString(2)); }, comp);
        return m;
    }
    public void clearSelected(int comp) { jdbc.update("DELETE FROM metrics_selected WHERE component_id=?", comp); }
    public void addSelected(int comp, int seq, String value) {
        jdbc.update("INSERT INTO metrics_selected(component_id,metric_seq,target_value) VALUES (?,?,?)", comp, seq, value);
    }
}
