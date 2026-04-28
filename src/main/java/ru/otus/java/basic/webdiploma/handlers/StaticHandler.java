package ru.otus.java.basic.webdiploma.handlers;

import ru.otus.java.basic.webdiploma.http.Request;
import ru.otus.java.basic.webdiploma.http.Response;
import ru.otus.java.basic.webdiploma.routing.RouteHandler;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

public class StaticHandler implements RouteHandler {
    @Override
    public void handle(Request request, Response response) throws IOException {
        String uri = request.path;
        String relativePath = uri.substring("/static".length());
        if (relativePath.isEmpty() || relativePath.equals("/")) {
            relativePath = "/index.html";
        }
        File file = new File("./static", relativePath);
        if (!file.exists() || file.isDirectory()) {
            ErrorHandler.sendNotFound(response);
            return;
        }
        String contentType = Files.probeContentType(file.toPath());
        if (contentType == null) contentType = "application/octet-stream";
        byte[] data = Files.readAllBytes(file.toPath());
        response.setBody(data, contentType);
    }
}
