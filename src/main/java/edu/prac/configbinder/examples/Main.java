package edu.prac.configbinder.examples;

import edu.prac.configbinder.core.ConfigBinder;
import java.io.InputStream;
import java.util.Properties;

/**
 * simple demo entry point for configbinder
 */
public class Main {
    public static void main(String[] args) throws Exception {
        Properties props = new Properties();
        try (InputStream is = Main.class.getResourceAsStream("/application.properties")) {
            if (is != null) props.load(is);
        }
        
        ConfigBinder binder = new ConfigBinder(props);
        ServerConfig server = binder.bind(ServerConfig.class);
        DatabaseConfig db = binder.bind(DatabaseConfig.class);

        System.out.println("Server: " + server.getHost() + ":" + server.getPort());
        System.out.println("DB: url=" + db.getUrl() + " user=" + db.getUsername());
    }
}
