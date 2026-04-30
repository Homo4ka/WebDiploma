package ru.otus.java.basic.webdiploma.handler;

import ru.otus.java.basic.webdiploma.controller.ItemController;

import tools.jackson.databind.ObjectMapper;

public class ExceptionHandler {
    private final ObjectMapper mapper = new ObjectMapper();

    public HttpResponse handle(Exception e, boolean wantsHtml) {
        int statusCode;
        String message;
        String typeMessage;

        if (e instanceof ItemController.NotFoundException) {
            statusCode = 404;
            typeMessage = "Not Found";
            message = e.getMessage();
        } else if (e instanceof ItemController.BadRequestException || e instanceof IllegalArgumentException) {
            statusCode = 400;
            typeMessage = "Bad Request";
            message = e.getMessage();
        } else {
            statusCode = 500;
            typeMessage = "Internal Server Error";
            message = "Something went wrong: " + e.getMessage();
            e.printStackTrace();
        }

        if (wantsHtml) {
            String html = String.format(
                    "<html><head><style>body{font-family:sans-serif;text-align:center;padding:50px;}</style></head>" +
                            "<body><h1>%d %s</h1><p>%s</p><a href='/'>Go Home</a></body></html>",
                    statusCode, typeMessage, message
            );
            return new HttpResponse(statusCode, typeMessage, html, "text/html");
        } else {
            try {
                String json = mapper.writeValueAsString(new ErrorResponse(statusCode, typeMessage, message));
                return new HttpResponse(statusCode, typeMessage, json, "application/json");
            } catch (Exception ex) {
                return new HttpResponse(500, "Error", "{\"error\":\"Serialization failed\"}", "application/json");
            }
        }
    }

    static class ErrorResponse {
        public int status;
        public String error;
        public String message;
        public ErrorResponse(int s, String e, String m) { status=s; error=e; message=m; }
    }
}
