package ru.otus.java.basic.webdiploma.routing;

import ru.otus.java.basic.webdiploma.handlers.ErrorHandler;
import ru.otus.java.basic.webdiploma.http.Request;
import ru.otus.java.basic.webdiploma.http.Response;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

public class Router {
    private final Map<Pattern, Map<String, RouteHandler>> routes = new HashMap<>();

    public void addRoute(String method, String uriPattern, RouteHandler handler) {
        Pattern pattern = Pattern.compile(uriPattern);
        routes.computeIfAbsent(pattern, p -> new HashMap<>()).put(method.toUpperCase(), handler);
    }

    public void dispatch(Request request, Response response) throws IOException {
        String path = request.path;
        String reqMethod = request.method.toUpperCase();

        RouteHandler handler = null;
        Map<String, RouteHandler> methodHandlers = null;
        Pattern matchedPattern = null;

        for (Map.Entry<Pattern, Map<String, RouteHandler>> entry : routes.entrySet()) {
            if (entry.getKey().matcher(path).matches()) {
                matchedPattern = entry.getKey();
                methodHandlers = entry.getValue();
                handler = methodHandlers.get(reqMethod);
                break;
            }
        }

        if (matchedPattern == null) {
            ErrorHandler.sendNotFound(response);
            return;
        }

        if (handler == null) {
            response.setStatus(405);
            response.setHeader("Allow", String.join(", ", methodHandlers.keySet()));
            response.setBody("Method Not Allowed. Supported: " + String.join(", ", methodHandlers.keySet()), "text/plain");
            return;
        }

        handler.handle(request, response);
    }
}
