package ru.otus.java.basic.webdiploma;

import ru.otus.java.basic.webdiploma.config.AppConfig;
import ru.otus.java.basic.webdiploma.handler.ExceptionHandler;
import ru.otus.java.basic.webdiploma.handler.HttpRequest;
import ru.otus.java.basic.webdiploma.handler.HttpResponse;
import ru.otus.java.basic.webdiploma.controller.ItemController;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main {
    public static void main(String[] args) {
        int port = AppConfig.getPort();
        ExecutorService pool = Executors.newFixedThreadPool(10);
        ItemController controller = new ItemController();
        ExceptionHandler exceptionHandler = new ExceptionHandler();

        System.out.println("Server starting on port " + port + "...");

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            while (true) {
                Socket clientSocket = serverSocket.accept();
                pool.submit(() -> {
                    try {
                        HttpRequest request = HttpRequest.parse(clientSocket);
                        if (request == null) return;

                        // Проверка размера запроса
                        String contentLen = request.getHeader("Content-Length");
                        if (contentLen != null && Integer.parseInt(contentLen) > AppConfig.getMaxRequestSize()) {
                            HttpResponse.error(413, "Payload Too Large", "Request too large", "text/plain").send(clientSocket);
                            return;
                        }

                        HttpResponse response;
                        String uri = request.getUri();
                        String accept = request.getHeader("Accept");
                        boolean wantsHtml = (accept != null && accept.contains("text/html"));

                        // 1. Обработка статики (файлы в static/)
                        if (uri.equals("/") || uri.startsWith("/static/") || uri.endsWith(".html") || uri.endsWith(".css") || uri.endsWith(".js")) {
                            response = handleStatic(uri, wantsHtml);
                            if (response != null) {
                                response.send(clientSocket);
                                return;
                            }
                        }

                        // 2. Обработка API через контроллер
                        try {
                            response = controller.handle(request);
                        } catch (Exception e) {
                            response = exceptionHandler.handle(e, wantsHtml);
                        }

                        response.send(clientSocket);

                    } catch (Exception e) {
                        e.printStackTrace();
                        try {
                            // Попытка отправить 500, если соединение еще живое
                            HttpResponse.error(500, "Internal Error", "Server crash", "text/plain").send(clientSocket);
                        } catch (IOException ex) {
                            ex.printStackTrace();
                        }
                    }
                });
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Метод для обработки статических файлов
    private static HttpResponse handleStatic(String uri, boolean wantsHtml) throws IOException {
        String pathPart = uri;
        if (uri.equals("/")) pathPart = "/index.html"; // Дефолтная страница
        else if (uri.startsWith("/static/")) pathPart = uri.replace("/static/", "/");

        String filePath = "src/main/resources/static" + pathPart;
        File file = new File(filePath);

        if (file.exists() && file.isFile()) {
            String content = new String(Files.readAllBytes(file.toPath()));
            String contentType = "text/plain";
            if (pathPart.endsWith(".html")) contentType = "text/html";
            else if (pathPart.endsWith(".css")) contentType = "text/css";
            else if (pathPart.endsWith(".js")) contentType = "application/javascript";

            return HttpResponse.ok(content, contentType);
        }
        return null; // Файл не найден, пусть роутер попробует другое или вернет 404
    }
}