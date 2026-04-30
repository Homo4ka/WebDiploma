package ru.otus.java.basic.webdiploma.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class AppConfig {
    private static final Properties props = new Properties();

    static {
        try (InputStream input = AppConfig.class.getClassLoader().getResourceAsStream("application.properties")) {
            if (input == null) {
                throw new RuntimeException("Config file not found!");
            }
            props.load(input);
        } catch (IOException e) {
            throw new RuntimeException("Error loading config", e);
        }
    }

    public static int getPort() {
        return Integer.parseInt(props.getProperty("server.port", "8080"));
    }

    public static String getDbUrl() {
        return props.getProperty("db.url");
    }

    public static int getMaxRequestSize() {
        return Integer.parseInt(props.getProperty("server.max-request-size", "8192"));
    }
}
