package it.slaeditor.service;

import it.slaeditor.controller.ApiException;
import it.slaeditor.dao.CatalogDao;
import it.slaeditor.model.Component;
import it.slaeditor.model.Control;
import it.slaeditor.model.Threat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/** Threat e controlli: cataloghi + associazioni con i componenti. */
@Service
public class CatalogService {
    private final CatalogDao dao;
    private final ComponentService comps;
    private final RiskService risk;

    public CatalogService(CatalogDao dao, ComponentService comps, RiskService risk) { this.dao = dao; this.comps = comps; this.risk = risk; }

    public List<Threat> threats(String cat) {
        if (cat != null && !dao.categoryExists(cat)) throw new ApiException(HttpStatus.NOT_FOUND, "unknown category");
        return dao.threats(cat);
    }

    public void addThreat(int compId, int threatId) {
        Component c = comps.get(compId);
        if (dao.threatBrief(threatId).isEmpty()) throw new ApiException(HttpStatus.NOT_FOUND, "threat not found");
        if (!dao.threatAllowedFor(threatId, c.type())) throw new ApiException(HttpStatus.BAD_REQUEST, "threat not applicable to component type " + c.type());
        dao.addThreatAssoc(compId, threatId);
    }
    public void clearThreats(int compId) { comps.get(compId); dao.deleteThreatAssoc(compId); }

    public List<Control> suggested(Integer compId) {
        List<Control> l = dao.suggested(compId);
        if (compId == null) return l;
        Map<Integer, String> lv = risk.threatLevels(compId);
        return l.stream().map(c -> {
            String r = lv.get(c.threatid());
            return r == null ? c : c.withRisk(r, c.minrisk() <= it.slaeditor.risk.OwaspRiskCalculator.riskValue(r));
        }).toList();
    }
    public List<Control> byStride() { return dao.byStride(); }

    public void addControl(String control, int compId) {
        comps.get(compId);
        if (!dao.controlExists(control)) throw new ApiException(HttpStatus.NOT_FOUND, "control not found");
        dao.addControlAssoc(control, compId);
    }
    public void clearControls(int compId) { comps.get(compId); dao.deleteControlAssoc(compId); }
}
