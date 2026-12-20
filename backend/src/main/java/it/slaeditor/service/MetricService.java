package it.slaeditor.service;

import it.slaeditor.controller.ApiException;
import it.slaeditor.dao.CatalogDao;
import it.slaeditor.dao.MetricDao;
import it.slaeditor.model.Metric;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class MetricService {
    private final MetricDao dao;
    private final CatalogDao catalog;
    private final ComponentService comps;

    public MetricService(MetricDao dao, CatalogDao catalog, ComponentService comps) { this.dao = dao; this.catalog = catalog; this.comps = comps; }

    private Set<String> selectedControls(int comp) {
        return catalog.controlsOfComponent(comp).stream().map(m -> (String) m.get("idControl")).collect(Collectors.toSet());
    }

    /** GET /metrics/{id}: metriche dei controlli scelti */
    public List<Metric> forControls(int comp) {
        comps.get(comp);
        return mark(dao.forControls(comp, selectedControls(comp)), comp);
    }
    /** metriche dei threat scelti (passo "Select Security Metrics (2)") */
    public List<Metric> forThreats(int comp) { comps.get(comp); return mark(dao.forThreats(comp), comp); }

    private List<Metric> mark(List<Metric> l, int comp) {
        Map<Integer, String> sel = dao.selected(comp);
        return l.stream().map(m -> m.withSelection(sel.containsKey(m.id()), sel.get(m.id()))).toList();
    }

    /** metriche scelte (con valore obiettivo) */
    public List<Metric> selected(int comp) {
        comps.get(comp);
        Map<Integer, String> sel = dao.selected(comp);
        Map<Integer, Metric> all = new HashMap<>();
        for (Metric m : dao.all()) all.put(m.id(), m);
        List<Metric> out = new ArrayList<>();
        for (Map.Entry<Integer, String> e : sel.entrySet()) {
            Metric m = all.get(e.getKey());
            if (m != null) out.add(m.withSelection(true, e.getValue()));
        }
        return out;
    }

    @Transactional
    public List<Metric> saveSelected(int comp, List<Map<String, Object>> items) {
        comps.get(comp);
        Set<Integer> valid = new HashSet<>();
        dao.forControls(comp, selectedControls(comp)).forEach(m -> valid.add(m.id()));
        dao.forThreats(comp).forEach(m -> valid.add(m.id()));
        dao.clearSelected(comp);
        Set<Integer> seen = new HashSet<>();
        for (Map<String, Object> it : items) {
            Object id = it.get("metricId");
            if (!(id instanceof Number n)) throw new ApiException(HttpStatus.BAD_REQUEST, "metricId required");
            int mid = n.intValue();
            if (!valid.contains(mid)) throw new ApiException(HttpStatus.BAD_REQUEST, "metric " + mid + " not valid for this component");
            if (!seen.add(mid)) continue;
            Object v = it.get("value");
            String val = v == null ? null : String.valueOf(v);
            if (val != null && val.length() > 45) throw new ApiException(HttpStatus.BAD_REQUEST, "value too long");
            dao.addSelected(comp, mid, val);
        }
        return selected(comp);
    }
}
