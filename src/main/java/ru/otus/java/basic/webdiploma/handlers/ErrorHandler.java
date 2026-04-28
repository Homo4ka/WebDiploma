package ru.otus.java.basic.webdiploma.handlers;

import ru.otus.java.basic.webdiploma.http.Response;

import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;

public class ErrorHandler {
    public static void sendNotFound(Response response) {
        response.setStatus(404);
        String html = "<!DOCTYPE html><html><head><title>404 Not Found</title></head><body>" +
                "<h1>404 - Page Not Found</h1><p>The requested resource does not exist.</p></body></html>";
        response.setBody(html, "text/html");
    }

    public static void sendInternalError(Socket client) {
        try (OutputStream out = client.getOutputStream()) {
            String html = "<!DOCTYPE html><html><head><title>500 Internal Server Error</title></head><body>" +
                    "<h1>500 Internal Server Error</h1><p>Something went wrong on the server :(</p></body></html>";
            String resp = "HTTP/1.1 500 Internal Server Error\r\n" +
                    "Content-Type: text/html\r\n" +
                    "Content-Length: " + html.length() + "\r\n" +
                    "Connection: close\r\n\r\n" + html;
            out.write(resp.getBytes());
            out.flush();
        } catch (IOException ignored) {}
    }
}