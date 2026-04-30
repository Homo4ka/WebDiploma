package ru.otus.java.basic.webdiploma;

import ru.otus.java.basic.webdiploma.config.AppConfig;
import ru.otus.java.basic.webdiploma.controller.ItemController;
import ru.otus.java.basic.webdiploma.handler.ExceptionHandler;
import ru.otus.java.basic.webdiploma.handler.HttpRequest;
import ru.otus.java.basic.webdiploma.handler.HttpResponse;
import ru.otus.java.basic.webdiploma.repository.AuditRepository;
import tools.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main {
    private static final ItemController itemController = new ItemController();
    private static final ExceptionHandler exceptionHandler = new ExceptionHandler();
    private static final AuditRepository auditRepository = new AuditRepository();
    private static final ObjectMapper objectMapper = new ObjectMapper();

    public static void main(String[] args) {
        int port = AppConfig.getPort();
        int maxThreads = 10;

        ExecutorService pool = Executors.newFixedThreadPool(maxThreads);

        System.out.println("========================================");
        System.out.println("|  DIPLOMA WEB SERVER STARTED          |");
        System.out.println("|  Port: " + port + "                          |");
        System.out.println("|  Max Threads: " + maxThreads + "                     |");
        System.out.println("|  Audit Logging: ENABLED              |");
        System.out.println("========================================");

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            while (true) {
                Socket clientSocket = serverSocket.accept();
                pool.submit(() -> processRequest(clientSocket));
            }
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
            e.printStackTrace();
        } finally {
            pool.shutdown();
        }
    }

    private static void processRequest(Socket clientSocket) {
        long startTime = System.currentTimeMillis();
        String clientIp = "Unknown";
        String method = "UNKNOWN";
        String uri = "UNKNOWN";
        int statusCode = 500;
        HttpResponse response = null;

        try {
            clientIp = clientSocket.getInetAddress().getHostAddress();

            HttpRequest request = HttpRequest.parse(clientSocket);
            if (request == null) {
                statusCode = 400;
                response = HttpResponse.error(400, "Bad Request", "Empty request", "text/plain");
                response.send(clientSocket);
                return;
            }

            method = request.getMethod();
            uri = request.getUri();

            String contentLengthHeader = request.getHeader("Content-Length");
            if (contentLengthHeader != null) {
                int contentLength = Integer.parseInt(contentLengthHeader);
                if (contentLength > AppConfig.getMaxRequestSize()) {
                    statusCode = 413;
                    response = HttpResponse.error(413, "Payload Too Large", "Request size exceeds limit", "text/plain");
                    response.send(clientSocket);
                    return;
                }
            }

            String acceptHeader = request.getHeader("Accept");
            boolean wantsHtml = (acceptHeader != null && acceptHeader.contains("text/html"));

            if (uri.equals("/admin/logs")) {
                if (wantsHtml) {
                    String htmlPath = "src/main/resources/static/logs.html";
                    File file = new File(htmlPath);
                    if (file.exists()) {
                        String content = new String(Files.readAllBytes(file.toPath()));
                        response = HttpResponse.ok(content, "text/html");
                        statusCode = 200;
                    } else {
                        throw new IOException("Logs page not found");
                    }
                } else {
                    var logs = auditRepository.findAll();
                    String json = objectMapper.writeValueAsString(logs);
                    response = HttpResponse.ok(json, "application/json");
                    statusCode = 200;
                }
            } else if (uri.startsWith("/static/") || uri.equals("/") || uri.endsWith(".html") || uri.endsWith(".css") || uri.endsWith(".js")) {
                response = handleStatic(uri, wantsHtml);
                if (response != null) {
                    statusCode = 200;
                } else {
                    statusCode = 404;
                    response = HttpResponse.notFound("File not found", "text/plain");
                }
            } else {
                try {
                    response = itemController.handle(request);
                    statusCode = response.statusCode;
                } catch (Exception e) {
                    response = exceptionHandler.handle(e, wantsHtml);
                    statusCode = response.statusCode;
                }
            }

            response.send(clientSocket);

        } catch (Exception e) {
            System.err.println("Critical error processing request: " + e.getMessage());
            e.printStackTrace();
            try {
                if (!clientSocket.isClosed()) {
                    HttpResponse.error(500, "Internal Server Error", "Server crashed", "text/plain").send(clientSocket);
                }
            } catch (IOException ex) {
                //Игнорируем ошибку при отправке ошибки
            }
            statusCode = 500;
        } finally {
            long duration = System.currentTimeMillis() - startTime;
            try {
                auditRepository.logRequest(method, uri, statusCode, duration, clientIp);
            } catch (Exception logEx) {
                System.err.println("Failed to write audit log: " + logEx.getMessage());
            }

            try {
                if (!clientSocket.isClosed()) {
                    clientSocket.close();
                }
            } catch (IOException e) {
                //Игнорируем
            }
        }
    }

    private static HttpResponse handleStatic(String uri, boolean wantsHtml) throws IOException {
        String pathPart = uri;
        if (uri.equals("/")) pathPart = "/index.html";
        else if (uri.startsWith("/static/")) pathPart = uri.replace("/static/", "/");

        String filePath = "src/main/resources/static" + pathPart;
        File file = new File(filePath);

        if (file.exists() && file.isFile()) {
            String content = new String(Files.readAllBytes(file.toPath()));
            String contentType = "text/plain";
            if (pathPart.endsWith(".html")) contentType = "text/html";
            else if (pathPart.endsWith(".css")) contentType = "text/css";
            else if (pathPart.endsWith(".js")) contentType = "application/javascript";
            else if (pathPart.endsWith(".png") || pathPart.endsWith(".jpg")) contentType = "image/jpeg";

            return HttpResponse.ok(content, contentType);
        }
        return null;
    }
}