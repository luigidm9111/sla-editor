package it.slaeditor.controller;

import it.slaeditor.model.Control;
import it.slaeditor.model.Threat;
import it.slaeditor.service.CatalogService;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/** Threat e controlli (App.C: threats, assoc, delassoc, controllisuggeriti, controls, assocControl, delassocControl). */
@RestController
@RequestMapping("${app.api-base}")
public class CatalogController {
    private final CatalogService svc;
    private final Authz authz;

    public CatalogController(CatalogService svc, Authz authz) { this.svc = svc; this.authz = authz; }

    @GetMapping("/threats")
    public List<Threat> threats() { return svc.threats(null); }

    @GetMapping("/threats/{cat}")
    public List<Threat> threatsByCat(@PathVariable String cat) { return svc.threats(cat); }

    @PostMapping("/assoc/{component}/{threat}")
    public void assoc(@PathVariable int component, @PathVariable int threat, HttpServletRequest req) {
        authz.component(req, component);
        svc.addThreat(component, threat);
    }

    @PostMapping("/delassoc/{component}")
    public void delassoc(@PathVariable int component, HttpServletRequest req) {
        authz.component(req, component);
        svc.clearThreats(component);
    }

    /** ?component=ID (estensione, opzionale): solo i threat scelti dal componente, con rischio e "required" */
    @GetMapping("/controllisuggeriti")
    public List<Control> suggested(@RequestParam(required = false) Integer component, HttpServletRequest req) {
        if (component != null) authz.component(req, component);
        return svc.suggested(component);
    }

    @GetMapping("/controls")
    public List<Control> controls() { return svc.byStride(); }

    @PostMapping("/assocControl/{control}/{comp}")
    public void assocControl(@PathVariable String control, @PathVariable int comp, HttpServletRequest req) {
        authz.component(req, comp);
        svc.addControl(control, comp);
    }

    @PostMapping("/delassocControl/{comp}")
    public void delassocControl(@PathVariable int comp, HttpServletRequest req) {
        authz.component(req, comp);
        svc.clearControls(comp);
    }
}
