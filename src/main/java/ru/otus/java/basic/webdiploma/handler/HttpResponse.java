package ru.otus.java.basic.webdiploma.handler;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.Socket;

public class HttpResponse {
    private int statusCode;
    private String statusMessage;
    private String body;
    private String contentType;

    public HttpResponse(int statusCode, String statusMessage, String body, String contentType) {
        this.statusCode = statusCode;
        this.statusMessage = statusMessage;
        this.body = body;
        this.contentType = contentType;
    }

    public void send(Socket socket) throws IOException {
        PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
        out.println("HTTP/1.1 " + statusCode + " " + statusMessage);
        out.println("Content-Type: " + contentType);
        out.println("Content-Length: " + body.getBytes().length);
        out.println("Connection: close");
        out.println(); // Пустая строка перед телом
        out.print(body);
        out.flush();
        socket.close();
    }

    public static HttpResponse ok(String body, String contentType) {
        return new HttpResponse(200, "OK", body, contentType);
    }

    public static HttpResponse notFound(String body, String contentType) {
        return new HttpResponse(404, "Not Found", body, contentType);
    }

    public static HttpResponse error(int code, String message, String body, String contentType) {
        String msg = switch (code) {
            case 400 -> "Bad Request";
            case 405 -> "Method Not Allowed";
            case 500 -> "Internal Server Error";
            default -> "Error";
        };
        return new HttpResponse(code, msg, body, contentType);
    }
}