package it.slaeditor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

/** Entry point: java -jar slaeditor.war  oppure deploy del WAR su Tomcat 9 (SpringBootServletInitializer). */
@SpringBootApplication
public class SlaEditorApplication extends SpringBootServletInitializer {
    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder b) {
        return b.sources(SlaEditorApplication.class);
    }

    public static void main(String[] args) {
        SpringApplication.run(SlaEditorApplication.class, args);
    }
}
