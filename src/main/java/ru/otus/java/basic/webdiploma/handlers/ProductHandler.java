package ru.otus.java.basic.webdiploma.handlers;

import com.fasterxml.jackson.databind.ObjectMapper;
import ru.otus.java.basic.webdiploma.db.DatabaseManager;
import ru.otus.java.basic.webdiploma.http.Request;
import ru.otus.java.basic.webdiploma.http.Response;
import ru.otus.java.basic.webdiploma.model.Product;
import ru.otus.java.basic.webdiploma.routing.RouteHandler;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ProductHandler implements RouteHandler {
    private final ObjectMapper mapper = new ObjectMapper();

    public void getAll(Request req, Response resp) throws IOException {
        if (isAcceptable(req.acceptHeader)) {
            sendError(resp, 406, "Only application/json available");
            return;
        }
        List<Product> products = DatabaseManager.getAll();
        resp.setBody(mapper.writeValueAsString(products), "application/json");
    }

    public void getOne(Request req, Response resp) throws IOException {
        if (isAcceptable(req.acceptHeader)) {
            sendError(resp, 406, "Only application/json available");
            return;
        }
        String idParam = req.getQueryParam("id");
        if (idParam == null) {
            sendError(resp, 400, "Missing 'id' query parameter");
            return;
        }
        int id;
        try {
            id = Integer.parseInt(idParam);
        } catch (NumberFormatException e) {
            sendError(resp, 400, "Invalid id format");
            return;
        }
        Product p = DatabaseManager.getById(id);
        if (p == null) {
            sendError(resp, 404, "Product not found");
            return;
        }
        resp.setBody(mapper.writeValueAsString(p), "application/json");
    }

    public void create(Request req, Response resp) throws IOException {
        if (isAcceptable(req.acceptHeader)) {
            sendError(resp, 406, "Response will be JSON only");
            return;
        }
        try {
            Product p = mapper.readValue(req.body, Product.class);
            if (p.getName() == null || p.getName().trim().isEmpty()) {
                sendError(resp, 400, "Product name is required");
                return;
            }
            int generatedId = DatabaseManager.insert(p);
            Map<String, Object> result = new HashMap<>();
            result.put("id", generatedId);
            result.put("message", "Product created");
            resp.setStatus(201);
            resp.setBody(mapper.writeValueAsString(result), "application/json");
        } catch (Exception e) {
            sendError(resp, 400, "Invalid JSON or missing fields");
        }
    }

    public void update(Request req, Response resp) throws IOException {
        if (isAcceptable(req.acceptHeader)) {
            sendError(resp, 406, "Response will be JSON only");
            return;
        }
        try {
            Product p = mapper.readValue(req.body, Product.class);
            if (p.getId() <= 0) {
                sendError(resp, 400, "Valid product id is required");
                return;
            }
            boolean updated = DatabaseManager.update(p);
            if (!updated) {
                sendError(resp, 404, "Product not found");
                return;
            }
            Map<String, String> result = new HashMap<>();
            result.put("message", "Product updated");
            resp.setBody(mapper.writeValueAsString(result), "application/json");
        } catch (Exception e) {
            sendError(resp, 400, "Invalid JSON");
        }
    }

    public void delete(Request req, Response resp) throws IOException {
        String idParam = req.getQueryParam("id");
        if (idParam == null) {
            sendError(resp, 400, "Missing 'id' query parameter");
            return;
        }
        int id;
        try {
            id = Integer.parseInt(idParam);
        } catch (NumberFormatException e) {
            sendError(resp, 400, "Invalid id");
            return;
        }
        boolean deleted = DatabaseManager.delete(id);
        if (!deleted) {
            sendError(resp, 404, "Product not found");
            return;
        }
        resp.setStatus(204);
        resp.setBody(new byte[0], "text/plain");
    }

    private boolean isAcceptable(String acceptHeader) {
        return !acceptHeader.equals("*/*") && !acceptHeader.contains("application/json");
    }

    private void sendError(Response resp, int code, String message) throws IOException {
        resp.setStatus(code);
        Map<String, String> error = new HashMap<>();
        error.put("error", message);
        resp.setBody(mapper.writeValueAsString(error), "application/json");
    }

    @Override
    public void handle(Request request, Response response) {
        throw new UnsupportedOperationException("Use specific methods");
    }
}
