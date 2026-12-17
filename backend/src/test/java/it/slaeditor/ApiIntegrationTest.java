package it.slaeditor;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.test.context.ActiveProfiles;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Flusso end-to-end su H2 (MODE=MySQL, solo test): utente -> componente -> threat -> controllo -> metriche -> SLA XML. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ApiIntegrationTest {
    static final String A = "/SLAEDITOR/rest";
    @Autowired TestRestTemplate rt;

    @Test
    void fullFlow() throws Exception {
        assertEquals("UP", rt.getForObject(A + "/health", Map.class).get("status"));
        String uid = rt.postForObject(A + "/user/Demo/User", null, String.class);
        assertNotNull(uid);
        ResponseEntity<String> c = rt.postForEntity(A + "/components/Web/Sito/" + uid + "/custom web app", null, String.class);
        assertEquals(200, c.getStatusCode().value());
        String cid = c.getHeaders().getFirst("X-Component-Id");
        assertNotNull(cid);
        assertEquals(409, rt.postForEntity(A + "/components/Web/x/" + uid + "/custom web app", null, String.class).getStatusCode().value());
        assertEquals(200, rt.postForEntity(A + "/assoc/" + cid + "/8", null, String.class).getStatusCode().value());
        assertEquals(400, rt.postForEntity(A + "/assoc/" + cid + "/22", null, String.class).getStatusCode().value());
        assertEquals(200, rt.postForEntity(A + "/assocControl/RA-5/" + cid, null, String.class).getStatusCode().value());
        assertTrue(rt.getForObject(A + "/threats", String.class).contains("Injection"));
        assertTrue(rt.getForObject(A + "/metrics/" + cid, String.class).contains("metricname"));
        String xml = rt.getForObject(A + "/sla/" + cid, String.class);
        assertTrue(xml.contains("MUSA:Component"));
        assertEquals(200, rt.postForEntity(A + "/delete/" + cid, null, String.class).getStatusCode().value());
        assertEquals(404, rt.postForEntity(A + "/delete/" + cid, null, String.class).getStatusCode().value());
    }
}
