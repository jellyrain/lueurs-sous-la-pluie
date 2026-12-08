package demo;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.Properties;
import java.util.concurrent.Executors;

public final class App {
    private static Connection connect() throws Exception {
        var properties = new Properties();
        properties.setProperty("user", System.getenv().getOrDefault("DB_USER", "notes"));
        String passwordFile = System.getenv().getOrDefault("DB_PASSWORD_FILE", "/run/secrets/db_password");
        properties.setProperty("password", Files.readString(Path.of(passwordFile)).strip());
        properties.setProperty("connectTimeout", "3");
        properties.setProperty("socketTimeout", "5");
        return DriverManager.getConnection(
            System.getenv().getOrDefault("JDBC_URL", "jdbc:postgresql://db:5432/notes"), properties);
    }

    private static String ready() throws Exception {
        try (var connection = connect(); var statement = connection.createStatement();
             var result = statement.executeQuery("SELECT 1")) {
            if (!result.next()) throw new IllegalStateException("No database response");
            return "ready\n";
        }
    }

    private static String notes() throws Exception {
        try (var connection = connect(); var statement = connection.createStatement();
             var rows = statement.executeQuery("SELECT id, body FROM notes ORDER BY id LIMIT 100")) {
            var output = new StringBuilder();
            while (rows.next()) output.append(rows.getLong("id")).append(": ")
                .append(rows.getString("body")).append('\n');
            return output.toString();
        }
    }

    private static void send(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (var output = exchange.getResponseBody()) { output.write(bytes); }
    }

    private static void handle(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestMethod().equals("GET")) {
            exchange.getResponseHeaders().set("Allow", "GET");
            send(exchange, 405, "method not allowed\n");
            return;
        }
        try {
            String body = switch (exchange.getRequestURI().getPath()) {
                case "/" -> "notes-web " + System.getenv().getOrDefault("APP_VERSION", "1.0") + "\n";
                case "/health" -> "ok\n";
                case "/ready" -> ready();
                case "/notes" -> notes();
                default -> null;
            };
            send(exchange, body == null ? 404 : 200, body == null ? "not found\n" : body);
        } catch (Exception error) {
            System.err.println("request failed: " + error.getClass().getSimpleName());
            send(exchange, 503, "database unavailable\n");
        }
    }

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        var server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        var executor = Executors.newFixedThreadPool(4);
        server.createContext("/", App::handle);
        server.setExecutor(executor);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            server.stop(3);
            executor.shutdown();
        }));
        server.start();
        System.out.println("notes-web listening on " + port);
    }
}
