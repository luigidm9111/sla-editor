package it.slaeditor.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import javax.sql.DataSource;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;

/** Pool piccolo (max 3). Se DB_URL e' vuoto e MariaDB4j e' sul classpath (profilo -Pembedded-db) avvia MariaDB embedded. */
@Configuration
public class DataSourceConfig implements DisposableBean {
    private static final Logger log = LoggerFactory.getLogger(DataSourceConfig.class);
    private Object embeddedDb;

    @Bean(destroyMethod = "close")
    public DataSource dataSource(Environment env) throws Exception {
        String url = env.getProperty("DB_URL", "");
        String user = env.getProperty("DB_USER", "slaeditor");
        String pass = env.getProperty("DB_PASSWORD", "");
        if (url.isBlank()) {
            url = startEmbedded(env);
            user = "root";
            pass = "";
        }
        HikariConfig c = new HikariConfig();
        c.setJdbcUrl(url);
        // driver esplicito: sotto Tomcat DriverManager non vede i driver del WAR (ServiceLoader)
        if (url.startsWith("jdbc:mysql:")) c.setDriverClassName("com.mysql.cj.jdbc.Driver");
        else if (url.startsWith("jdbc:mariadb:")) c.setDriverClassName("org.mariadb.jdbc.Driver");
        else if (url.startsWith("jdbc:h2:")) c.setDriverClassName("org.h2.Driver");
        c.setUsername(user);
        c.setPassword(pass);
        c.setMaximumPoolSize(Integer.parseInt(env.getProperty("DB_POOL_MAX", "3")));
        c.setMinimumIdle(1);
        c.setConnectionTimeout(10_000);
        c.setInitializationFailTimeout(-1); // l'app parte anche se il DB e' ancora in avvio
        c.setPoolName("sla");
        try {
            return new HikariDataSource(c);
        } catch (RuntimeException e) {
            destroy();
            throw e;
        }
    }

    private String startEmbedded(Environment env) throws Exception {
        int port = Integer.parseInt(env.getProperty("EMBEDDED_DB_PORT", "3307"));
        String dir = env.getProperty("EMBEDDED_DB_DIR", "");
        Path root = dir.isBlank() ? Path.of(System.getProperty("user.home"), ".slaeditor", "mariadb") : Path.of(dir);
        Files.createDirectories(root);
        Class<?> bcls, dbcls;
        try {
            bcls = Class.forName("ch.vorburger.mariadb4j.DBConfigurationBuilder");
            dbcls = Class.forName("ch.vorburger.mariadb4j.DB");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("DB_URL non impostato e MariaDB4j assente (profilo -Pmysql): imposta DB_URL/DB_USER/DB_PASSWORD");
        }
        log.warn("DB_URL non impostato: avvio MariaDB EMBEDDED su 127.0.0.1:{} dati in {} (SOLO DEMO, root senza password)", port, root);
        Object b = bcls.getMethod("newBuilder").invoke(null);
        bcls.getMethod("setPort", int.class).invoke(b, port);
        bcls.getMethod("setDataDir", java.io.File.class).invoke(b, root.resolve("data").toFile());
        bcls.getMethod("setBaseDir", java.io.File.class).invoke(b, root.resolve("base").toFile());
        bcls.getMethod("setLibDir", java.io.File.class).invoke(b, root.resolve("lib").toFile());
        Files.createDirectories(root.resolve("tmp"));
        bcls.getMethod("setTmpDir", String.class).invoke(b, root.resolve("tmp").toString());
        bcls.getMethod("setSocket", String.class).invoke(b, root.resolve("db.sock").toString()); // path corto (limite 107 char)
        bcls.getMethod("setDefaultCharacterSet", String.class).invoke(b, "utf8mb4");
        Method addArg = bcls.getMethod("addArg", String.class);
        for (String a : new String[]{"--bind-address=127.0.0.1", "--skip-name-resolve", "--performance-schema=OFF",
                "--innodb-buffer-pool-size=24M", "--innodb-log-file-size=16M", "--max-connections=15"}) {
            addArg.invoke(b, a);
        }
        Object cfg = bcls.getMethod("build").invoke(b);
        Method nd = null;
        for (Method m : dbcls.getMethods()) if (m.getName().equals("newEmbeddedDB") && m.getParameterCount() == 1
                && m.getParameterTypes()[0].isInstance(cfg)) nd = m;
        embeddedDb = nd.invoke(null, cfg);
        dbcls.getMethod("start").invoke(embeddedDb);
        dbcls.getMethod("createDB", String.class).invoke(embeddedDb, "slaeditor");
        return "jdbc:mysql://127.0.0.1:" + port + "/slaeditor?useUnicode=true&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true";
    }

    @Override
    public void destroy() throws Exception {
        if (embeddedDb != null) {
            log.info("stop MariaDB embedded");
            embeddedDb.getClass().getMethod("stop").invoke(embeddedDb);
        }
    }
}
