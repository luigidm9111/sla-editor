package it.slaeditor.service;

import it.slaeditor.dao.CatalogDao;
import it.slaeditor.model.Component;
import it.slaeditor.model.Threat;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AssistantServiceTest {
    private final ComponentService comps = Mockito.mock(ComponentService.class);
    private final CatalogDao dao = Mockito.mock(CatalogDao.class);
    private final Component web = new Component(7, "Portale", "frontend clienti", "custom web app", 1);

    private AssistantService svc(AiProvider p) throws Exception {
        Mockito.when(comps.list(1)).thenReturn(List.of(web));
        Mockito.when(dao.threatsOfComponent(7)).thenReturn(List.of());
        Mockito.when(dao.threats("custom web app")).thenReturn(List.of(
                new Threat("d", 8, "Injection", "q", true, "s", List.of("TAMPERING"), "TAMPERING", List.of("custom web app"))));
        return new AssistantService(comps, dao, p);
    }

    @Test
    void noneProviderReportsNotConfigured() throws Exception {
        AssistantService s = svc(new NoneAiProvider());
        assertEquals(false, s.status().get("configured"));
        AssistantService.Result r = s.chat(1, "ciao", List.of());
        assertFalse(r.configured());
        assertTrue(r.reply().toLowerCase().contains("non configurato"));
        assertTrue(r.suggestions().isEmpty());
    }

    @Test
    void suggestionsAreValidatedAgainstCatalog() throws Exception {
        String raw = "Proposta.\n```json\n{\"suggestions\":[{\"componentId\":7,\"threatIds\":[8,999],\"controls\":[\"AC-6\",\"x; drop\"],\"rationale\":\"r\"},"
                + "{\"componentId\":55,\"threatIds\":[8]}]}\n```";
        AiProvider fake = new AiProvider() {
            public String name() { return "openai"; }
            public boolean configured() { return true; }
            public String model() { return "m"; }
            public String chat(List<Msg> m) { assertEquals("system", m.get(0).role()); assertTrue(m.get(0).content().contains("Portale")); return raw; }
        };
        AssistantService.Result r = svc(fake).chat(1, "quali threat?", List.of());
        assertEquals("Proposta.", r.reply());
        assertEquals(1, r.suggestions().size());
        assertEquals(List.of(8), r.suggestions().get(0).threats().stream().map(AssistantService.ThreatRef::id).toList());
        assertEquals(List.of("AC-6"), r.suggestions().get(0).controls());
    }

    @Test
    void providerFailureIsReportedWithoutLeakingDetails() throws Exception {
        AiProvider bad = new AiProvider() {
            public String name() { return "hermes"; }
            public boolean configured() { return true; }
            public String model() { return "m"; }
            public String chat(List<Msg> m) throws AiException { throw new AiException("provider unreachable"); }
        };
        AssistantService.Result r = svc(bad).chat(1, "x", List.of());
        assertTrue(r.configured());
        assertTrue(r.reply().contains("non ha risposto"));
    }
}
