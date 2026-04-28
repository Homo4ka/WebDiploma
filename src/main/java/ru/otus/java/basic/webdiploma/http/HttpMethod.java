package ru.otus.java.basic.webdiploma.http;

public enum HttpMethod {
    GET, POST, PUT, DELETE, HEAD, OPTIONS;

    public static HttpMethod fromString(String method) {
        try {
            return valueOf(method.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
