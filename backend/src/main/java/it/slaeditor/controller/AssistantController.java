package it.slaeditor.controller;

import com.fasterxml.jackson.databind.JsonNode;
import it.slaeditor.service.AiProvider;
import it.slaeditor.service.AssistantService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** AI Threat Modeling Assistant (estensione 2026). Il provider e' scelto da SLA_AI_PROVIDER; senza provider risponde "non configurato". */
@RestController
@RequestMapping("${app.api-base}/assistant")
public class AssistantController {
    public record ChatMsg(String role, String content) { }
    public record ChatRequest(Integer iduser, String message, List<ChatMsg> history) { }

    private final AssistantService svc;
    private final Authz authz;

    public AssistantController(AssistantService svc, Authz authz) { this.svc = svc; this.authz = authz; }

    @GetMapping("/status")
    public Map<String, Object> status() { return svc.status(); }

    @GetMapping("/catalog2026")
    public JsonNode catalog() { return svc.catalog2026(); }

    @PostMapping("/chat")
    public AssistantService.Result chat(@RequestBody ChatRequest body, HttpServletRequest req) {
        if (body == null || body.iduser() == null) throw new ApiException(HttpStatus.BAD_REQUEST, "iduser required");
        if (body.message() == null || body.message().isBlank()) throw new ApiException(HttpStatus.BAD_REQUEST, "message required");
        if (body.message().length() > AssistantService.MAX_MESSAGE) throw new ApiException(HttpStatus.BAD_REQUEST, "message too long (max " + AssistantService.MAX_MESSAGE + ")");
        authz.user(req, body.iduser());
        List<AiProvider.Msg> hist = new ArrayList<>();
        if (body.history() != null) {
            for (ChatMsg m : body.history()) {
                if (m == null || m.content() == null) continue;
                String r = "assistant".equals(m.role()) ? "assistant" : "user";   // mai "system" dal client
                String c = m.content().length() > AssistantService.MAX_MESSAGE ? m.content().substring(0, AssistantService.MAX_MESSAGE) : m.content();
                hist.add(new AiProvider.Msg(r, c));
            }
        }
        return svc.chat(body.iduser(), body.message().trim(), hist);
    }
}
