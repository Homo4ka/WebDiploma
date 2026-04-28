package ru.otus.java.basic.webdiploma.http;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

public class Response {
    private int status = 200;
    private final Map<String, String> headers = new LinkedHashMap<>();
    private byte[] body = new byte[0];
    private final int maxResponseSize;

    public Response(Properties config) {
        this.maxResponseSize = Integer.parseInt(config.getProperty("server.maxResponseSize"));
        setHeader("Connection", "close");
    }

    public void setStatus(int status) { this.status = status; }
    public void setHeader(String key, String value) { headers.put(key, value); }

    public void setBody(String content, String contentType) {
        setBody(content.getBytes(StandardCharsets.UTF_8), contentType);
    }

    public void setBody(byte[] content, String contentType) {
        if (content.length > maxResponseSize)
            throw new RuntimeException("Response body too large, exceeds " + maxResponseSize);
        this.body = content;
        setHeader("Content-Type", contentType);
        setHeader("Content-Length", String.valueOf(content.length));
    }

    public void send(OutputStream out) throws IOException {
        String statusLine = "HTTP/1.1 " + status + " " + getReasonPhrase(status) + "\r\n";
        out.write(statusLine.getBytes());
        for (Map.Entry<String, String> e : headers.entrySet())
            out.write((e.getKey() + ": " + e.getValue() + "\r\n").getBytes());
        out.write("\r\n".getBytes());
        out.write(body);
        out.flush();
    }

    private String getReasonPhrase(int code) {
        return switch (code) {
            case 200 -> "OK";
            case 201 -> "Created";
            case 204 -> "No Content";
            case 400 -> "Bad Request";
            case 404 -> "Not Found";
            case 405 -> "Method Not Allowed";
            case 406 -> "Not Acceptable";
            case 500 -> "Internal Server Error";
            default -> "";
        };
    }
}
