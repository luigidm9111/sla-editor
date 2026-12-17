package it.slaeditor.service;

import it.slaeditor.controller.ApiException;
import it.slaeditor.dao.CatalogDao;
import it.slaeditor.dao.ComponentDao;
import it.slaeditor.dao.UserDao;
import it.slaeditor.model.Component;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ComponentService {
    private final ComponentDao dao;
    private final CatalogDao catalog;
    private final UserDao users;

    public ComponentService(ComponentDao dao, CatalogDao catalog, UserDao users) { this.dao = dao; this.catalog = catalog; this.users = users; }

    public List<String> categories() { return catalog.categories(); }
    public List<Component> list(int userId) { return dao.byUser(userId); }
    public Component get(int id) { return dao.find(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "component not found")); }

    public int create(String name, String desc, int userId, String type) {
        if (name == null || name.isBlank()) throw new ApiException(HttpStatus.BAD_REQUEST, "name required");
        if (name.length() > 45) throw new ApiException(HttpStatus.BAD_REQUEST, "name max 45 chars");
        if (type == null || !catalog.categoryExists(type)) throw new ApiException(HttpStatus.BAD_REQUEST, "unknown component type");
        if (users.find(userId).isEmpty()) throw new ApiException(HttpStatus.NOT_FOUND, "user not found");
        if (dao.byUser(userId).stream().anyMatch(c -> c.name().equalsIgnoreCase(name.trim()))) throw new ApiException(HttpStatus.CONFLICT, "component name already used");
        String d = desc == null || desc.isBlank() ? null : desc;
        return dao.insert(name.trim(), d, userId, type);
    }

    public void delete(int id) {
        if (dao.delete(id) == 0) throw new ApiException(HttpStatus.NOT_FOUND, "component not found");
    }
}
