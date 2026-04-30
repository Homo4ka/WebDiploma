package ru.otus.java.basic.webdiploma.handler;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.Socket;
import java.util.HashMap;
import java.util.Map;

public class HttpRequest {
    private String method;
    private String uri;
    private Map<String, String> headers = new HashMap<>();
    private String body;
    private String rawRequest;

    public static HttpRequest parse(Socket socket) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        StringBuilder requestBuilder = new StringBuilder();
        String line;

        line = reader.readLine();
        if (line == null) return null;

        String[] parts = line.split(" ");
        if (parts.length < 2) throw new IOException("Invalid request line");

        HttpRequest request = new HttpRequest();
        request.method = parts[0];
        String fullUri = parts[1];
        request.uri = fullUri.split("\\?")[0];
        request.headers.put("raw-uri", fullUri);

        while ((line = reader.readLine()) != null && !line.isEmpty()) {
            String[] header = line.split(":", 2);
            if (header.length == 2) {
                request.headers.put(header[0].trim(), header[1].trim());
            }
        }

        String contentLength = request.headers.get("Content-Length");
        if (contentLength != null && Integer.parseInt(contentLength) > 0) {
            int len = Integer.parseInt(contentLength);
            char[] buf = new char[len];
            reader.read(buf, 0, len);
            request.body = new String(buf);
        }

        request.rawRequest = requestBuilder.toString(); // Можно доработать, если нужно
        return request;
    }

    public String getMethod() { return method; }
    public String getUri() { return uri; }
    public String getHeader(String key) { return headers.get(key); }
    public String getBody() { return body; }
    public Map<String, String> getHeaders() { return headers; }

    public String getQueryParam(String key) {
        String fullUri = headers.get("raw-uri");
        if (fullUri == null || !fullUri.contains("?")) return null;
        String query = fullUri.split("\\?", 2)[1];
        for (String param : query.split("&")) {
            String[] kv = param.split("=");
            if (kv.length == 2 && kv[0].equals(key)) return kv[1];
        }
        return null;
    }
}