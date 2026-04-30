package ru.otus.java.basic.webdiploma.controller;

import ru.otus.java.basic.webdiploma.handler.HttpRequest;
import ru.otus.java.basic.webdiploma.handler.HttpResponse;
import ru.otus.java.basic.webdiploma.model.Item;
import ru.otus.java.basic.webdiploma.repository.AuditRepository;
import ru.otus.java.basic.webdiploma.repository.ItemRepository;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;


public class ItemController {
    private final ItemRepository repository = new ItemRepository();
    private final ObjectMapper mapper = new ObjectMapper();

    public HttpResponse handle(HttpRequest request) throws Exception {
        String method = request.getMethod();
        String uri = request.getUri();
        String acceptHeader = request.getHeader("Accept");
        boolean wantsHtml = acceptHeader != null && acceptHeader.contains("text/html");

        if ("GET".equals(method) && uri.equals("/items")) {
            String idParam = request.getQueryParam("id");
            if (idParam != null) {
                Long id = Long.parseLong(idParam);
                Optional<Item> item = repository.findById(id);
                if (item.isPresent()) {
                    return formatResponse(item.get(), wantsHtml);
                } else {
                    throw new NotFoundException("Item with id " + id + " not found");
                }
            } else {
                List<Item> items = repository.findAll();
                return formatResponse(items, wantsHtml);
            }
        }

        if ("POST".equals(method) && uri.equals("/items")) {
            String body = request.getBody();
            if (body == null || body.isEmpty()) {
                throw new BadRequestException("Body is empty");
            }
            Item item = mapper.readValue(body, Item.class);
            Item saved = repository.save(item);
            return formatResponse(saved, wantsHtml);
        }

        if ("PUT".equals(method) && uri.equals("/items")) {
            String idParam = request.getQueryParam("id");
            if (idParam == null) {
                throw new BadRequestException("ID is required for update");
            }
            Long id = Long.parseLong(idParam);
            Item item = mapper.readValue(request.getBody(), Item.class);

            if (!repository.findById(id).isPresent()) {
                throw new NotFoundException("Item to update not found");
            }

            item.setId(id);
            repository.update(id, item);
            return formatResponse(repository.findById(id).get(), wantsHtml);
        }

        if ("DELETE".equals(method) && uri.equals("/items")) {
            String idParam = request.getQueryParam("id");
            if (idParam == null) {
                throw new BadRequestException("ID is required for delete");
            }
            repository.delete(Long.parseLong(idParam));
            return formatResponse("Deleted", wantsHtml);
        }

        throw new NotFoundException("Endpoint not found: " + method + " " + uri);
    }

    private HttpResponse formatResponse(Object data, boolean html) throws Exception {
        if (html) {
            if (data instanceof List) {
                StringBuilder sb = new StringBuilder("<html><body><h1>Items</h1><ul>");
                for (Object o : (List<?>) data) {
                    sb.append("<li>").append(o).append("</li>");
                }
                sb.append("</ul><a href='/'>Home</a></body></html>");
                return HttpResponse.ok(sb.toString(), "text/html");
            } else {
                return HttpResponse.ok("<html><body><h1>Result</h1><p>" + data + "</p><a href='/items'>Back</a></body></html>", "text/html");
            }
        } else {
            String json = mapper.writeValueAsString(data);
            return HttpResponse.ok(json, "application/json");
        }
    }

    public HttpResponse getLogs(HttpRequest request) throws Exception {
        List<AuditRepository.AuditLog> logs = new AuditRepository().findAll();
        boolean wantsHtml = request.getHeader("Accept") != null && request.getHeader("Accept").contains("text/html");

        if (wantsHtml) {
            // Возвращаем статику logs.html
            String html = new String(Files.readAllBytes(Paths.get("src/main/resources/static/logs.html")));
            return HttpResponse.ok(html, "text/html");
        } else {
            return HttpResponse.ok(new ObjectMapper().writeValueAsString(logs), "application/json");
        }
    }

    public static class NotFoundException extends Exception {
        public NotFoundException(String message) { super(message); }
    }
    public static class BadRequestException extends Exception {
        public BadRequestException(String message) { super(message); }
    }
}