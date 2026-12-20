package it.slaeditor.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import it.slaeditor.controller.ApiException;
import it.slaeditor.dao.CatalogDao;
import it.slaeditor.dao.RiskDao;
import it.slaeditor.risk.OwaspRiskCalculator;
import it.slaeditor.risk.OwaspRiskCalculator.Result;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class RiskService {
    public static final List<String> STRIDE = List.of("SPOOFING", "TAMPERING", "REPUDIATION", "INFORMATION DISCLOSURE", "DENIAL OF SERVICE", "ELEVATION OF PRIVILEGES");
    private final RiskDao dao;
    private final CatalogDao catalog;
    private final ComponentService comps;
    private final ObjectMapper om = new ObjectMapper();

    public RiskService(RiskDao dao, CatalogDao catalog, ComponentService comps) { this.dao = dao; this.catalog = catalog; this.comps = comps; }

    public Map<String, Object> calc(Map<String, Integer> factors) {
        try { OwaspRiskCalculator.validate(factors); } catch (IllegalArgumentException e) { throw new ApiException(HttpStatus.BAD_REQUEST, e.getMessage()); }
        return view(null, OwaspRiskCalculator.calculate(factors));
    }

    private static Map<String, Object> view(String key, Result r) {
        Map<String, Object> m = new LinkedHashMap<>();
        if (key != null) m.put("key", key);
        m.put("likelihood", r.likelihood());
        m.put("technicalImpact", r.technicalImpact());
        m.put("businessImpact", r.businessImpact());
        m.put("impact", r.impact());
        m.put("likelihoodLevel", r.likelihoodLevel());
        m.put("impactLevel", r.impactLevel());
        m.put("overall", r.overall());
        m.put("riskValue", OwaspRiskCalculator.riskValue(r.overall()));
        return m;
    }

    /** body: {mode:"STRIDE"|"THREAT", items:[{key, factors:{...}}]} */
    @Transactional
    public Map<String, Object> save(int compId, String mode, List<Map<String, Object>> items) {
        comps.get(compId);
        if (mode == null || !(mode.equals("STRIDE") || mode.equals("THREAT"))) throw new ApiException(HttpStatus.BAD_REQUEST, "mode must be STRIDE or THREAT");
        if (items == null) throw new ApiException(HttpStatus.BAD_REQUEST, "items required");
        Set<String> allowed = new HashSet<>();
        if (mode.equals("STRIDE")) allowed.addAll(STRIDE);
        else catalog.threatsOfComponent(compId).forEach(t -> allowed.add(String.valueOf(t.get("idthreats"))));
        dao.clear(compId);
        Set<String> seen = new HashSet<>();
        for (Map<String, Object> it : items) {
            String key = String.valueOf(it.get("key"));
            if (!allowed.contains(key)) throw new ApiException(HttpStatus.BAD_REQUEST, "invalid key: " + key);
            if (!seen.add(key)) throw new ApiException(HttpStatus.BAD_REQUEST, "duplicate key: " + key);
            Map<String, Integer> f = new LinkedHashMap<>();
            Object raw = it.get("factors");
            if (!(raw instanceof Map<?, ?> fm)) throw new ApiException(HttpStatus.BAD_REQUEST, "factors required");
            for (Map.Entry<?, ?> e : fm.entrySet()) {
                if (!(e.getValue() instanceof Number n) || n.doubleValue() != Math.rint(n.doubleValue())) throw new ApiException(HttpStatus.BAD_REQUEST, "factor " + e.getKey() + " must be an integer");
                f.put(String.valueOf(e.getKey()), n.intValue());
            }
            try { OwaspRiskCalculator.validate(f); } catch (IllegalArgumentException e) { throw new ApiException(HttpStatus.BAD_REQUEST, e.getMessage()); }
            Result r = OwaspRiskCalculator.calculate(f);
            try { dao.insert(compId, mode, key, om.writeValueAsString(f), r.likelihood(), r.impact(), r.overall()); }
            catch (Exception e) { throw new IllegalStateException(e); }
        }
        return get(compId);
    }

    /** punteggi salvati + livello per ogni threat scelto */
    public Map<String, Object> get(int compId) {
        comps.get(compId);
        List<Map<String, Object>> rows = dao.list(compId);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("componentId", compId);
        out.put("mode", rows.isEmpty() ? null : rows.get(0).get("mode"));
        List<Map<String, Object>> results = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            try {
                Map<String, Integer> f = om.readValue((String) r.get("factors"), new TypeReference<Map<String, Integer>>() { });
                Map<String, Object> v = view((String) r.get("scope_key"), OwaspRiskCalculator.calculate(f));
                v.put("factors", f);
                results.add(v);
            } catch (Exception e) { throw new IllegalStateException(e); }
        }
        out.put("results", results);
        List<Map<String, Object>> th = new ArrayList<>();
        Map<Integer, String> lv = threatLevels(compId);
        for (Map<String, Object> t : catalog.threatsOfComponent(compId)) {
            Map<String, Object> m = new LinkedHashMap<>();
            int id = ((Number) t.get("idthreats")).intValue();
            m.put("idThreat", id);
            m.put("name", t.get("threatname"));
            m.put("stride", t.get("stride"));
            m.put("risk", lv.get(id));
            th.add(m);
        }
        out.put("threats", th);
        return out;
    }

    /** idThreat -> livello complessivo (STRIDE: il punteggio della categoria vale per tutti i threat della categoria, p.89) */
    public Map<Integer, String> threatLevels(int compId) {
        List<Map<String, Object>> rows = dao.list(compId);
        Map<String, String> byKey = new HashMap<>();
        for (Map<String, Object> r : rows) byKey.put((String) r.get("scope_key"), (String) r.get("risk_level"));
        Map<Integer, String> out = new HashMap<>();
        boolean stride = !rows.isEmpty() && "STRIDE".equals(rows.get(0).get("mode"));
        for (Map<String, Object> t : catalog.threatsOfComponent(compId)) {
            int id = ((Number) t.get("idthreats")).intValue();
            String lvl = stride ? byKey.get((String) t.get("stride")) : byKey.get(String.valueOf(id));
            if (lvl != null) out.put(id, lvl);
        }
        return out;
    }
}
