package it.slaeditor.risk;

import java.util.List;
import java.util.Map;

/**
 * OWASP Risk Rating come descritto in tesi (pp.22-28, fig.5-7):
 *  likelihood = media dei 8 fattori (agent + vulnerability); impact tecnico = media dei 4 fattori tecnici;
 *  impact business = media dei 4 fattori business, usato come impatto globale se valutabile (almeno un fattore &gt; 0), altrimenti il tecnico.
 *  Livelli: 0&lt;=x&lt;3 LOW, 3&lt;=x&lt;6 MEDIUM, 6&lt;=x&lt;=9 HIGH. Matrice fig.7; Note -&gt; "VERY LOW" (assunzione, NON TROVATO in tesi).
 */
public final class OwaspRiskCalculator {
    private OwaspRiskCalculator() { }

    public static final List<String> AGENT = List.of("skillLevel", "motive", "opportunity", "size");
    public static final List<String> VULN = List.of("easeOfDiscovery", "easeOfExploit", "awareness", "intrusionDetection");
    public static final List<String> TECH = List.of("lossOfConfidentiality", "lossOfIntegrity", "lossOfAvailability", "lossOfAccountability");
    public static final List<String> BUSINESS = List.of("financialDamage", "reputationDamage", "nonCompliance", "privacyViolation");

    public record Result(double likelihood, double technicalImpact, double businessImpact, double impact,
                         String likelihoodLevel, String impactLevel, String overall) { }

    public static String level(double x) { return x < 3 ? "LOW" : x < 6 ? "MEDIUM" : "HIGH"; }

    /** matrice fig.7 (righe impact, colonne likelihood) */
    public static String overall(String likelihoodLevel, String impactLevel) {
        String[][] m = {{"Note", "Low", "Medium"}, {"Low", "Medium", "High"}, {"Medium", "High", "Critical"}}; // riga impact LOW/MEDIUM/HIGH
        String r = m[idx(impactLevel)][idx(likelihoodLevel)];
        return r.equals("Note") ? "VERY LOW" : r.toUpperCase();
    }
    private static int idx(String l) { return l.equals("LOW") ? 0 : l.equals("MEDIUM") ? 1 : 2; }

    /** valore numerico per il confronto con minrisk dei controlli: VERY LOW 0, LOW 1, MEDIUM 2, HIGH/CRITICAL 3 (ricostruito) */
    public static int riskValue(String overall) {
        return switch (overall) { case "VERY LOW" -> 0; case "LOW" -> 1; case "MEDIUM" -> 2; default -> 3; };
    }

    public static Result calculate(Map<String, Integer> f) {
        double like = (sum(f, AGENT) + sum(f, VULN)) / 8.0;
        double tech = sum(f, TECH) / 4.0;
        double biz = sum(f, BUSINESS) / 4.0;
        double impact = sum(f, BUSINESS) > 0 ? biz : tech;
        String ll = level(like), il = level(impact);
        return new Result(like, tech, biz, impact, ll, il, overall(ll, il));
    }

    /** valida 16 fattori interi 0..9 (mancanti = 0) */
    public static void validate(Map<String, Integer> f) {
        for (String k : f.keySet()) {
            if (!AGENT.contains(k) && !VULN.contains(k) && !TECH.contains(k) && !BUSINESS.contains(k))
                throw new IllegalArgumentException("unknown factor: " + k);
            Integer v = f.get(k);
            if (v == null || v < 0 || v > 9) throw new IllegalArgumentException("factor " + k + " must be 0..9");
        }
    }

    private static int sum(Map<String, Integer> f, List<String> keys) {
        int s = 0;
        for (String k : keys) s += f.getOrDefault(k, 0);
        return s;
    }
}
