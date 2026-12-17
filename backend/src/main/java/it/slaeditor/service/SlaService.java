package it.slaeditor.service;

import it.slaeditor.model.Component;
import it.slaeditor.model.Metric;
import it.slaeditor.dao.CatalogDao;
import it.slaeditor.risk.OwaspRiskCalculator;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

/**
 * SLA XML per componente, formato WS-Agreement (SLA template SPECS) con estensione MUSA.
 * Fig.40 (p.100) mostra SOLO l'header e l'inizio di MUSA:Components/Threats: quella parte e' fedele; il resto
 * (Risk, SecurityControls, SecurityMetrics, ServiceProperties, GuaranteeTerm, namespace MUSA) e' RICOSTRUITO.
 */
@Service
public class SlaService {
    private final ComponentService comps;
    private final CatalogDao catalog;
    private final RiskService risk;
    private final MetricService metrics;

    public SlaService(ComponentService comps, CatalogDao catalog, RiskService risk, MetricService metrics) {
        this.comps = comps; this.catalog = catalog; this.risk = risk; this.metrics = metrics;
    }

    public Component component(int id) { return comps.get(id); }

    public String build(int compId) {
        Component c = comps.get(compId);
        Map<Integer, String> levels = risk.threatLevels(compId);
        Map<String, Object> riskView = risk.get(compId);
        List<Map<String, Object>> threats = catalog.threatsOfComponent(compId);
        List<Map<String, Object>> controls = catalog.controlsOfComponent(compId);
        List<Metric> sel = metrics.selected(compId);
        return render(c, threats, levels, riskView, controls, sel, OffsetDateTime.now(ZoneOffset.UTC).plus(1, ChronoUnit.YEARS));
    }

    /** pura (testabile): nessun accesso a DB */
    @SuppressWarnings("unchecked")
    public static String render(Component c, List<Map<String, Object>> threats, Map<Integer, String> levels, Map<String, Object> riskView,
                                List<Map<String, Object>> controls, List<Metric> metrics, OffsetDateTime expiration) {
        StringBuilder x = new StringBuilder(4096);
        x.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n");
        x.append("<wsag:AgreementOffer xmlns:specs=\"http://specs-project.eu/schemas/SLAtemplate\"")
         .append(" xmlns:wsag=\"http://schemas.ggf.org/graap/2007/03/ws-agreement\"")
         .append(" xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"")
         .append(" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"")
         .append(" xmlns:nist=\"http://specs-project.eu/schemas/nist\"")
         .append(" xmlns:MUSA=\"http://musa-project.eu/schemas/MUSA\">\n");
        x.append("<!-- RICOSTRUITO: la tesi (fig.40, p.100) mostra solo header e inizio di MUSA:Threats; il resto e' ricostruzione coerente. -->\n");
        x.append("<wsag:Name>MUSA_SLA_TEMPLATE</wsag:Name>\n<wsag:Context>\n");
        x.append("<wsag:AgreementInitiator>$SPECS-CUSTOMER</wsag:AgreementInitiator>\n");
        x.append("<wsag:AgreementResponder>$SPECS-APPLICATION</wsag:AgreementResponder>\n");
        x.append("<wsag:ServiceProvider>AgreementResponder</wsag:ServiceProvider>\n");
        x.append("<wsag:ExpirationTime>").append(expiration.truncatedTo(ChronoUnit.SECONDS)).append("</wsag:ExpirationTime>\n");
        x.append("<wsag:TemplateName></wsag:TemplateName>\n</wsag:Context>\n<wsag:Terms>\n<wsag:All>\n");
        String n = esc(c.name()), t = esc(c.type());
        x.append("<wsag:ServiceDescriptionTerm wsag:Name=\"").append(n).append("\" wsag:ServiceName=\"").append(t).append("\">\n");
        x.append("<specs:serviceDescription>\n\n<MUSA:Components>\n");
        x.append("<MUSA:Component name=\"").append(n).append("\" type=\"").append(t).append("\">\n");
        x.append("<MUSA:ComponentProperty name=\"").append(n).append("\"/>\n");
        x.append("<MUSA:Description>").append(esc(c.description() == null ? "" : c.description())).append("</MUSA:Description>\n");
        x.append("<MUSA:Threats>\n");
        for (Map<String, Object> th : threats) {
            int id = ((Number) th.get("idthreats")).intValue();
            x.append("<MUSA:Threat name=\"").append(esc((String) th.get("threatname"))).append("\"");
            if (th.get("source") != null) x.append(" source=\"").append(esc((String) th.get("source"))).append("\"");
            x.append(" stride=\"").append(esc((String) th.get("stride"))).append("\"");
            String lvl = levels.get(id);
            if (lvl == null) x.append("/>\n");
            else x.append(">\n<MUSA:Risk level=\"").append(esc(lvl)).append("\"").append(scores(riskView, th)).append("/>\n</MUSA:Threat>\n");
        }
        x.append("</MUSA:Threats>\n<MUSA:SecurityControls>\n");
        for (Map<String, Object> k : controls) {
            x.append("<nist:Control id=\"").append(esc((String) k.get("idControl"))).append("\" name=\"").append(esc((String) k.get("controlName")))
             .append("\" family=\"").append(esc((String) k.get("familyName"))).append("\"/>\n");
        }
        x.append("</MUSA:SecurityControls>\n<MUSA:SecurityMetrics>\n");
        for (Metric m : metrics) {
            x.append("<MUSA:Metric id=\"M").append(m.id()).append("\" name=\"").append(esc(m.metricname())).append("\" operator=\"").append(esc(m.op()))
             .append("\" unit=\"").append(esc(m.unit())).append("\" value=\"").append(esc(m.targetValue() == null ? m.defaultValue() : m.targetValue())).append("\"/>\n");
        }
        x.append("</MUSA:SecurityMetrics>\n</MUSA:Component>\n</MUSA:Components>\n</specs:serviceDescription>\n</wsag:ServiceDescriptionTerm>\n");
        x.append("<wsag:ServiceProperties wsag:Name=\"").append(n).append("\" wsag:ServiceName=\"").append(t).append("\">\n<wsag:VariableSet>\n");
        for (Metric m : metrics)
            x.append("<wsag:Variable wsag:Name=\"M").append(m.id()).append("\" wsag:Metric=\"").append(esc(m.metricname())).append("\"/>\n");
        x.append("</wsag:VariableSet>\n</wsag:ServiceProperties>\n");
        for (Metric m : metrics) {
            x.append("<wsag:GuaranteeTerm wsag:Name=\"SLO_M").append(m.id()).append("\" wsag:Obligated=\"ServiceProvider\">\n");
            x.append("<wsag:ServiceScope wsag:ServiceName=\"").append(t).append("\">").append(n).append("</wsag:ServiceScope>\n");
            x.append("<wsag:ServiceLevelObjective>\n<wsag:KPITarget>\n<wsag:KPIName>M").append(m.id()).append("</wsag:KPIName>\n<wsag:CustomServiceLevel>")
             .append(esc(m.op())).append(' ').append(esc(m.targetValue() == null ? m.defaultValue() : m.targetValue()))
             .append("</wsag:CustomServiceLevel>\n</wsag:KPITarget>\n</wsag:ServiceLevelObjective>\n</wsag:GuaranteeTerm>\n");
        }
        x.append("</wsag:All>\n</wsag:Terms>\n</wsag:AgreementOffer>\n");
        return x.toString();
    }

    @SuppressWarnings("unchecked")
    private static String scores(Map<String, Object> riskView, Map<String, Object> th) {
        if (riskView == null) return "";
        String key = "STRIDE".equals(riskView.get("mode")) ? (String) th.get("stride") : String.valueOf(th.get("idthreats"));
        for (Map<String, Object> r : (List<Map<String, Object>>) riskView.get("results"))
            if (key.equals(r.get("key"))) return " likelihood=\"" + r.get("likelihood") + "\" impact=\"" + r.get("impact") + "\"";
        return "";
    }

    /** escape XML 1.0 (rimuove anche i caratteri di controllo non ammessi) */
    static String esc(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            switch (ch) {
                case '&' -> b.append("&amp;");
                case '<' -> b.append("&lt;");
                case '>' -> b.append("&gt;");
                case '"' -> b.append("&quot;");
                case '\'' -> b.append("&apos;");
                default -> { if (ch >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r') b.append(ch); }
            }
        }
        return b.toString();
    }
}
