package ru.otus.java.basic.webdiploma;

import ru.otus.java.basic.webdiploma.config.ConfigLoader;
import ru.otus.java.basic.webdiploma.db.DatabaseManager;
import ru.otus.java.basic.webdiploma.handlers.ErrorHandler;
import ru.otus.java.basic.webdiploma.handlers.ProductHandler;
import ru.otus.java.basic.webdiploma.handlers.StaticHandler;
import ru.otus.java.basic.webdiploma.http.Request;
import ru.otus.java.basic.webdiploma.http.Response;
import ru.otus.java.basic.webdiploma.routing.Router;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.SQLException;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainServer {
    private ServerSocket serverSocket;
    private ExecutorService threadPool;
    private Router router;
    private Properties config;

    public static void main(String[] args) throws IOException, SQLException {
        int cmdPort = args.length > 0 ? Integer.parseInt(args[0]) : -1;
        new MainServer().start(cmdPort);
    }

    public void start(int cmdPort) throws IOException, SQLException {
        config = ConfigLoader.load(cmdPort);
        int port = Integer.parseInt(config.getProperty("server.port"));
        int poolSize = Integer.parseInt(config.getProperty("server.poolSize"));

        DatabaseManager.init(config);

        threadPool = Executors.newFixedThreadPool(poolSize);
        serverSocket = new ServerSocket(port);

        router = new Router();
        setupRoutes();

        System.out.println("Server started on port " + port);
        while (true) {
            Socket client = serverSocket.accept();
            threadPool.submit(() -> handleClient(client));
        }
    }

    private void setupRoutes() {
        ProductHandler productHandler = new ProductHandler();
        router.addRoute("GET", "/items", productHandler::getAll);
        router.addRoute("GET", "/items", productHandler::getOne);
        router.addRoute("POST", "/items", productHandler::create);
        router.addRoute("PUT", "/items", productHandler::update);
        router.addRoute("DELETE", "/items", productHandler::delete);
        router.addRoute("GET", "/static/.*", new StaticHandler());
    }

    private void handleClient(Socket client) {
        try (InputStream in = client.getInputStream();
             OutputStream out = client.getOutputStream()) {

            Request request = Request.parse(in, config);
            Response response = new Response(config);
            router.dispatch(request, response);
            response.send(out);

        } catch (IOException e) {
            e.printStackTrace();
            ErrorHandler.sendInternalError(client);
        }
    }
}
