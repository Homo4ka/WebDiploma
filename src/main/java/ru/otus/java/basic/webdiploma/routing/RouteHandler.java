package ru.otus.java.basic.webdiploma.routing;

import ru.otus.java.basic.webdiploma.http.Request;
import ru.otus.java.basic.webdiploma.http.Response;

import java.io.IOException;

@FunctionalInterface
public interface RouteHandler {
    void handle(Request request, Response response) throws IOException;
}