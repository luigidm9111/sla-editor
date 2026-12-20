package it.slaeditor.controller;

import it.slaeditor.model.Component;
import it.slaeditor.service.ComponentService;
import it.slaeditor.service.UserService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("${app.api-base}")
public class ComponentController {
    private final ComponentService comps;
    private final UserService users;
    private final Authz authz;
    private final long maxUpload;

    public ComponentController(ComponentService comps, UserService users, Authz authz, @Value("${app.max-upload-bytes}") long maxUpload) {
        this.comps = comps; this.users = users; this.authz = authz; this.maxUpload = maxUpload;
    }

    @GetMapping("/categories")
    public List<String> categories() { return comps.categories(); }

    @GetMapping("/components/{iduser}")
    public List<Component> list(@PathVariable int iduser, HttpServletRequest req) {
        authz.user(req, iduser);
        return comps.list(iduser);
    }

    /** App.C: crea componente; risposta vuota (200), id nel header X-Component-Id */
    @PostMapping("/components/{name}/{desc}/{iduser}/{type}")
    public ResponseEntity<Void> create(@PathVariable String name, @PathVariable String desc, @PathVariable int iduser,
                                       @PathVariable String type, HttpServletRequest req) {
        authz.user(req, iduser);
        int id = comps.create(name, desc, iduser, type);
        return ResponseEntity.ok().header("X-Component-Id", String.valueOf(id)).build();
    }

    /** estensione: stessa operazione con body JSON {name,description,iduser,type} (descrizioni con "/" o vuote) -> ritorna il componente */
    @PostMapping("/components")
    @ResponseStatus(HttpStatus.CREATED)
    public Component createJson(@RequestBody Map<String, Object> b, HttpServletRequest req) {
        if (!(b.get("iduser") instanceof Number n)) throw new ApiException(HttpStatus.BAD_REQUEST, "iduser required");
        authz.user(req, n.intValue());
        int id = comps.create((String) b.get("name"), (String) b.get("description"), n.intValue(), (String) b.get("type"));
        return comps.get(id);
    }

    @PostMapping("/delete/{id}")
    public void delete(@PathVariable int id, HttpServletRequest req) {
        authz.component(req, id);
        comps.delete(id);
    }

    @PostMapping("/upload/{idUser}")
    public void upload(@PathVariable int idUser, HttpServletRequest req) throws IOException {
        authz.user(req, idUser);
        if (req.getContentLengthLong() > maxUpload) throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "max " + maxUpload + " bytes");
        byte[] data = req.getInputStream().readNBytes((int) maxUpload + 1);
        if (data.length > maxUpload) throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "max " + maxUpload + " bytes");
        users.saveImage(idUser, data);
    }

    @GetMapping("/upload/{idUser}")
    public ResponseEntity<byte[]> image(@PathVariable int idUser, HttpServletRequest req) {
        authz.user(req, idUser);
        Object[] img = users.loadImage(idUser);
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_TYPE, MediaType.parseMediaType((String) img[1]).toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-cache").body((byte[]) img[0]);
    }
}
