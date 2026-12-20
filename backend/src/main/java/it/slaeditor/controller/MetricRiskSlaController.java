package it.slaeditor.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import it.slaeditor.model.Component;
import it.slaeditor.model.Metric;
import it.slaeditor.service.MetricService;
import it.slaeditor.service.RiskService;
import it.slaeditor.service.SlaService;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Metriche (App.C: metrics/{id}) + estensioni: metriche per threat/selezione, rischio OWASP, SLA XML, health. */
@RestController
@RequestMapping("${app.api-base}")
public class MetricRiskSlaController {
    private final MetricService metrics;
    private final RiskService risk;
    private final SlaService sla;
    private final Authz authz;
    private final JdbcTemplate jdbc;
    private volatile JsonNode factors;

    public MetricRiskSlaController(MetricService metrics, RiskService risk, SlaService sla, Authz authz, JdbcTemplate jdbc) {
        this.metrics = metrics; this.risk = risk; this.sla = sla; this.authz = authz; this.jdbc = jdbc;
    }

    @GetMapping("/metrics/{id}")
    public List<Metric> metrics(@PathVariable int id, HttpServletRequest req) {
        authz.component(req, id);
        return metrics.forControls(id);
    }

    /** estensione: metriche associate ai threat scelti (passo Metrics (2)) */
    @GetMapping("/metricsthreat/{id}")
    public List<Metric> metricsThreat(@PathVariable int id, HttpServletRequest req) {
        authz.component(req, id);
        return metrics.forThreats(id);
    }

    @GetMapping("/selectedmetrics/{id}")
    public List<Metric> selected(@PathVariable int id, HttpServletRequest req) {
        authz.component(req, id);
        return metrics.selected(id);
    }

    /** body: [{"metricId":18,"value":"7"}] sostituisce la selezione */
    @PutMapping("/selectedmetrics/{id}")
    public List<Metric> saveSelected(@PathVariable int id, @RequestBody List<Map<String, Object>> items, HttpServletRequest req) {
        authz.component(req, id);
        return metrics.saveSelected(id, items);
    }

    // ---- rischio ----
    @GetMapping("/riskfactors")
    public JsonNode riskFactors() throws IOException {
        if (factors == null) try (InputStream in = new ClassPathResource("data/owasp_risk_rating.json").getInputStream()) { factors = new ObjectMapper().readTree(in); }
        return factors;
    }

    @PostMapping("/risk/calc")
    public Map<String, Object> calc(@RequestBody Map<String, Integer> factors) { return risk.calc(factors); }

    @PutMapping("/risk/{comp}")
    public Map<String, Object> saveRisk(@PathVariable int comp, @RequestBody Map<String, Object> b, HttpServletRequest req) {
        authz.component(req, comp);
        @SuppressWarnings("unchecked") List<Map<String, Object>> items = (List<Map<String, Object>>) b.get("items");
        return risk.save(comp, (String) b.get("mode"), items);
    }

    @GetMapping("/risk/{comp}")
    public Map<String, Object> getRisk(@PathVariable int comp, HttpServletRequest req) {
        authz.component(req, comp);
        return risk.get(comp);
    }

    // ---- SLA ----
    @GetMapping(value = "/sla/{comp}", produces = MediaType.APPLICATION_XML_VALUE)
    public ResponseEntity<byte[]> sla(@PathVariable int comp, @RequestParam(required = false, defaultValue = "false") boolean download, HttpServletRequest req) {
        authz.component(req, comp);
        Component c = sla.component(comp);
        ResponseEntity.BodyBuilder b = ResponseEntity.ok().contentType(MediaType.APPLICATION_XML);
        if (download) b.header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(c.name().replaceAll("[^A-Za-z0-9._-]", "_") + ".xml").build().toString());
        return b.body(sla.build(comp).getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("status", "UP");
        try { m.put("db", jdbc.queryForObject("SELECT COUNT(*) FROM threats", Integer.class) > 0 ? "UP" : "EMPTY"); }
        catch (Exception e) { m.put("db", "DOWN"); m.put("status", "DEGRADED"); }
        return m;
    }
}
