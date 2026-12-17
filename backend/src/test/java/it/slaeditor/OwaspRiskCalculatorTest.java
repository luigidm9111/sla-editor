package it.slaeditor;

import it.slaeditor.risk.OwaspRiskCalculator;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class OwaspRiskCalculatorTest {
    @Test
    void owaspExampleLikelihood() {
        Map<String, Integer> f = Map.of("skillLevel", 5, "motive", 2, "opportunity", 7, "size", 1,
                "easeOfDiscovery", 3, "easeOfExploit", 6, "awareness", 9, "intrusionDetection", 2);
        assertEquals(4.375, OwaspRiskCalculator.calculate(f).likelihood(), 1e-9);
    }

    @Test
    void levelsAndMatrix() {
        assertEquals("LOW", OwaspRiskCalculator.level(2.99));
        assertEquals("MEDIUM", OwaspRiskCalculator.level(3));
        assertEquals("HIGH", OwaspRiskCalculator.level(6));
        assertEquals("CRITICAL", OwaspRiskCalculator.overall("HIGH", "HIGH"));
    }

    @Test
    void rejectsOutOfRange() {
        assertThrows(RuntimeException.class, () -> OwaspRiskCalculator.validate(Map.of("motive", 10)));
    }
}
