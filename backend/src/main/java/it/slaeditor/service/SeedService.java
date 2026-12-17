package it.slaeditor.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.io.InputStream;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** All'avvio: applica schema.sql (idempotente) e, se le tabelle sono vuote, carica i JSON in classpath:data/. */
@Service
public class SeedService implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(SeedService.class);
    private static final Pattern CID = Pattern.compile("^([A-Z]{2})-(\\d+)(?:\\((\\d+)\\))?$");
    private final DataSource ds;
    private final JdbcTemplate jdbc;
    private final ObjectMapper om = new ObjectMapper();

    public SeedService(DataSource ds, JdbcTemplate jdbc) { this.ds = ds; this.jdbc = jdbc; }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        long t0 = System.currentTimeMillis();
        Exception last = null;
        for (int i = 0; i < 30; i++) { // attende il DB (max ~60s)
            try { initSchema(); last = null; break; }
            catch (Exception e) { last = e; log.warn("DB non pronto ({}), riprovo...", e.getMessage()); Thread.sleep(2000); }
        }
        if (last != null) throw last;
        new TransactionTemplate(new DataSourceTransactionManager(ds)).executeWithoutResult(s -> {
            try { seed(); } catch (Exception e) { throw new IllegalStateException(e); }
        });
        log.info("schema+seed pronti in {} ms", System.currentTimeMillis() - t0);
    }

    public void initSchema() {
        ResourceDatabasePopulator p = new ResourceDatabasePopulator(new ClassPathResource("schema.sql"));
        p.setSqlScriptEncoding("UTF-8");
        p.execute(ds);
    }

    private JsonNode json(String f) throws Exception {
        try (InputStream in = new ClassPathResource("data/" + f).getInputStream()) { return om.readTree(in); }
    }
    private boolean empty(String table) { return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class) == 0; }
    private static String txt(JsonNode n, String f) { JsonNode v = n.get(f); return v == null || v.isNull() ? null : v.asText(); }

    private void seed() throws Exception {
        if (empty("category")) {
            for (JsonNode c : json("component_types_and_questionnaire.json").get("component_types"))
                jdbc.update("INSERT INTO category(categoryname,description) VALUES (?,?)", c.get("name").asText(), txt(c, "description_it"));
        }
        Map<String, Integer> threatIds = new HashMap<>();
        JsonNode threats = json("threats.json").get("threats");
        if (empty("threats")) {
            for (JsonNode t : threats) {
                int id = t.get("seq").asInt();
                String first = t.get("component_types").get(0).asText();
                jdbc.update("INSERT INTO threats(idthreats,threatname,threatdescription,threatcat,stride,question,source) VALUES (?,?,?,?,?,?,?)",
                        id, t.get("name").asText(), txt(t, "description_it"), first, t.get("stride").asText(),
                        emptyToNull(txt(t, "condition_it")), t.hasNonNull("owasp_top10_2013") ? "OWASP TOP 10 2013" : null);
                for (JsonNode ct : t.get("component_types"))
                    jdbc.update("INSERT INTO threat_component_types(threat,category) VALUES (?,?)", id, ct.asText());
            }
        }
        for (JsonNode t : threats) threatIds.put(t.get("name").asText(), t.get("seq").asInt());

        if (empty("controls")) {
            List<Object[]> rows = new ArrayList<>();
            for (JsonNode c : json("nist_sp800-53r4_controls.json").get("controls")) {
                String id = c.get("id").asText();
                Matcher m = CID.matcher(id);
                Integer num = null, enh = null;
                if (m.matches()) { num = Integer.valueOf(m.group(2)); enh = m.group(3) == null ? null : Integer.valueOf(m.group(3)); }
                JsonNode b = c.get("baseline_allocation");
                int min = b != null && b.path("LOW").asBoolean() ? 1 : b != null && b.path("MODERATE").asBoolean() ? 2 : b != null && b.path("HIGH").asBoolean() ? 3 : 4;
                rows.add(new Object[]{id, c.get("title").asText(), c.get("family_id").asText(), c.get("family").asText(), num, enh,
                        txt(c, "text"), min, txt(c, "supplemental_guidance")});
            }
            jdbc.batchUpdate("INSERT INTO controls(idControl,controlName,familyId,familyName,control,enhancement,controlDescription,minrisk,supplemental_guidance) VALUES (?,?,?,?,?,?,?,?,?)", rows);
        }
        if (empty("control_suggested")) {
            List<Object[]> rows = new ArrayList<>();
            for (JsonNode m : json("threat_control_mapping.json").get("mapping"))
                for (JsonNode c : m.get("control_ids")) rows.add(new Object[]{c.asText(), threatIds.get(m.get("threat").asText())});
            jdbc.batchUpdate("INSERT INTO control_suggested(control,threat) VALUES (?,?)", rows);
        }
        if (empty("controls_per_threat")) {
            List<Object[]> rows = new ArrayList<>();
            JsonNode sc = json("stride_controls.json").get("stride_controls");
            for (Iterator<String> it = sc.fieldNames(); it.hasNext(); ) {
                String cat = it.next();
                Set<String> seen = new LinkedHashSet<>(); // la tesi stampa ripetizioni: deduplicate
                for (JsonNode c : sc.get(cat)) seen.add(c.asText());
                for (String c : seen) rows.add(new Object[]{c, cat});
            }
            jdbc.batchUpdate("INSERT INTO controls_per_threat(controlid,StrideCat) VALUES (?,?)", rows);
        }
        if (empty("metrics")) {
            Set<String> known = new HashSet<>(jdbc.queryForList("SELECT idControl FROM controls", String.class));
            Pattern range = Pattern.compile("^(\\d+) \u2264 .* \u2264 (\\d+)");
            List<Object[]> rows = new ArrayList<>();
            for (JsonNode m : json("metrics.json").get("metrics")) {
                String val = txt(m, "value");
                String min = txt(m, "min"), max = txt(m, "max");
                if (val != null && min == null) { Matcher r = range.matcher(val); if (r.find()) { min = r.group(1); max = r.group(2); } }
                String threat = txt(m, "threat");
                Integer tid = threat == null ? null : threatIds.get(threat);
                String ccm = m.hasNonNull("ccm_v301") ? String.join(",", list(m.get("ccm_v301"))) : null;
                List<String> nist = list(m.get("nist_800_53_r4"));
                if (nist.isEmpty()) nist = Collections.singletonList(null);
                for (String n : nist) {
                    rows.add(new Object[]{m.get("seq").asInt(), m.get("name").asText(), txt(m, "description_it"), txt(m, "formula"), null, null,
                            val, txt(m, "unit"), txt(m, "default"), min, max, txt(m, "operator"), n, threat, null, tid,
                            n != null && known.contains(n) ? n : null, txt(m, "source"), ccm});
                }
            }
            jdbc.batchUpdate("INSERT INTO metrics(seq,metricname,metricdescr,formula,input1,input2,`value`,unit,defaultt,`min`,`max`,operator,nistcontrol,threatname,STRIDE,threats_idthreats,controls_idControl,source,ccm) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)", rows);
        }
    }

    private static String emptyToNull(String s) { return s == null || s.isBlank() ? null : s; }
    private static List<String> list(JsonNode a) {
        List<String> l = new ArrayList<>();
        if (a != null) for (JsonNode n : a) l.add(n.asText());
        return l;
    }
}
