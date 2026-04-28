package ru.otus.java.basic.webdiploma.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class ConfigLoader {
    public static Properties load(int cmdPort) {
        Properties props = new Properties();
        try (InputStream input = new FileInputStream("server.properties")) {
            props.load(input);
        } catch (IOException e) {
            System.out.println("server.properties not found, using defaults");
        }
        props.putIfAbsent("server.port", "8080");
        props.putIfAbsent("server.maxRequestSize", "10485760");
        props.putIfAbsent("server.maxResponseSize", "10485760");
        props.putIfAbsent("server.poolSize", "10");
        props.putIfAbsent("db.url", "jdbc:h2:./db/products;MODE=MySQL");
        props.putIfAbsent("db.user", "sa");
        props.putIfAbsent("db.password", "");

        if (cmdPort > 0) props.setProperty("server.port", String.valueOf(cmdPort));
        return props;
    }
}