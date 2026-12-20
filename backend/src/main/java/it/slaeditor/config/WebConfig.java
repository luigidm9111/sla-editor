package it.slaeditor.config;

import it.slaeditor.controller.AuthInterceptor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import org.springframework.lang.NonNull;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Interceptor auth sulle API + statici del frontend (STATIC_DIR, poi contenuto del WAR, poi ../frontend) con fallback SPA. */
@Configuration
public class WebConfig implements WebMvcConfigurer {
    private static final Logger log = LoggerFactory.getLogger(WebConfig.class);
    private final AuthInterceptor auth;
    private final String staticDir;
    private final String apiBase;

    public WebConfig(AuthInterceptor auth, @Value("${app.static-dir:}") String staticDir, @Value("${app.api-base}") String apiBase) {
        this.auth = auth;
        this.staticDir = staticDir;
        this.apiBase = apiBase;
    }

    @Override
    public void addInterceptors(InterceptorRegistry r) {
        r.addInterceptor(auth).addPathPatterns(apiBase + "/**");
    }

    @Override
    public void addViewControllers(org.springframework.web.servlet.config.annotation.ViewControllerRegistry r) {
        r.addViewController("/").setViewName("forward:/index.html");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        List<String> loc = new ArrayList<>();
        if (!staticDir.isBlank()) loc.add(dirUrl(staticDir));
        loc.add("/"); // contenuto del WAR (frontend copiato da maven-war-plugin)
        loc.add(dirUrl("../frontend"));
        log.info("static locations: {}", loc);
        final String prefix = apiBase.startsWith("/") ? apiBase.substring(1) : apiBase;
        final String apiRoot = prefix.contains("/") ? prefix.substring(0, prefix.indexOf('/')) : prefix;
        registry.addResourceHandler("/**").addResourceLocations(loc.toArray(new String[0])).setCachePeriod(60)
                .resourceChain(false).addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource resolveResourceInternal(javax.servlet.http.HttpServletRequest rq, @NonNull String path,
                                                               @NonNull List<? extends Resource> locations,
                                                               @NonNull org.springframework.web.servlet.resource.ResourceResolverChain chain) {
                        Resource r = super.resolveResourceInternal(rq, path, locations, chain);
                        boolean hasExt = path.substring(path.lastIndexOf('/') + 1).contains(".");
                        if (r == null && !hasExt && !path.startsWith(apiRoot + "/") && !path.equals(apiRoot)) {
                            r = super.resolveResourceInternal(rq, "index.html", locations, chain); // fallback SPA
                        }
                        return r;
                    }
                });
    }

    private static String dirUrl(String d) {
        String u = Path.of(d).toAbsolutePath().normalize().toUri().toString();
        return u.endsWith("/") ? u : u + "/";
    }
}
