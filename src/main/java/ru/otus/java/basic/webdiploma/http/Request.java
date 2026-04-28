package ru.otus.java.basic.webdiploma.http;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Request {
    public String method;
    public String uri;
    public String path;
    public Map<String, String> queryParams = new HashMap<>();
    public Map<String, String> headers = new HashMap<>();
    public String body;
    public String acceptHeader;

    public static Request parse(InputStream in, Properties config) throws IOException {
        int maxRequestSize = Integer.parseInt(config.getProperty("server.maxRequestSize"));
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        int total = 0;
        String headerPart = null;

        while (total < maxRequestSize) {
            int read = in.read(chunk);
            if (read == -1) break;
            buffer.write(chunk, 0, read);
            total += read;
            String data = buffer.toString();
            int idx = data.indexOf("\r\n\r\n");
            if (idx != -1) {
                headerPart = data.substring(0, idx);
                int contentLength = extractContentLength(headerPart);
                if (contentLength > 0) {
                    int alreadyRead = total - (idx + 4);
                    int remaining = contentLength - alreadyRead;
                    while (remaining > 0 && total < maxRequestSize) {
                        read = in.read(chunk, 0, Math.min(chunk.length, remaining));
                        if (read == -1) break;
                        buffer.write(chunk, 0, read);
                        total += read;
                        remaining -= read;
                    }
                }
                break;
            }
        }
        if (total >= maxRequestSize)
            throw new IOException("Request too large, exceeded " + maxRequestSize + " bytes");

        return new Request(buffer.toString());
    }

    private Request(String raw) {
        String[] lines = raw.split("\r\n");
        if (lines.length == 0) throw new IllegalArgumentException("Empty request");
        String[] firstLine = lines[0].split(" ");
        if (firstLine.length < 2) throw new IllegalArgumentException("Malformed request line");
        method = firstLine[0];
        uri = firstLine[1];
        parseUri();

        int i = 1;
        while (i < lines.length && !lines[i].isEmpty()) {
            String[] kv = lines[i].split(": ", 2);
            if (kv.length == 2) headers.put(kv[0], kv[1]);
            i++;
        }
        acceptHeader = headers.getOrDefault("Accept", "*/*");

        StringBuilder bodyBuilder = new StringBuilder();
        i++;
        while (i < lines.length) {
            bodyBuilder.append(lines[i]);
            i++;
        }
        body = bodyBuilder.toString();
    }

    private void parseUri() {
        int qm = uri.indexOf('?');
        if (qm != -1) {
            path = uri.substring(0, qm);
            String query = uri.substring(qm + 1);
            for (String param : query.split("&")) {
                String[] kv = param.split("=");
                queryParams.put(kv[0], kv.length > 1 ? kv[1] : "");
            }
        } else {
            path = uri;
        }
    }

    private static int extractContentLength(String headerPart) {
        Pattern pattern = Pattern.compile("Content-Length: (\\d+)", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(headerPart);
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : 0;
    }

    public String getQueryParam(String name) {
        return queryParams.get(name);
    }
}
