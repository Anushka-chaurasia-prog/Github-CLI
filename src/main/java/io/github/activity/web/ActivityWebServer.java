package io.github.activity.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.github.activity.exception.UserFacingException;
import io.github.activity.model.ActivityReport;
import io.github.activity.service.GitHubActivityService;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

public final class ActivityWebServer {
    private final GitHubActivityService service;
    private final ObjectMapper objectMapper;
    private final HttpServer server;
    private final CountDownLatch stopSignal = new CountDownLatch(1);

    public ActivityWebServer(GitHubActivityService service, ObjectMapper objectMapper, int port) throws IOException {
        this.service = service;
        this.objectMapper = objectMapper;
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        this.server.createContext("/api/activity", this::handleApi);
        this.server.createContext("/", this::handleStatic);
        this.server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
    }

    public void start() {
        server.start();
    }

    public void stop() {
        server.stop(0);
        stopSignal.countDown();
    }

    public void awaitShutdown() throws InterruptedException {
        stopSignal.await();
    }

    private void handleApi(HttpExchange exchange) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            sendJson(exchange, 405, Map.of("message", "Method not allowed"));
            return;
        }
        String prefix = "/api/activity/";
        String path = exchange.getRequestURI().getPath();
        if (!path.startsWith(prefix) || path.length() == prefix.length()) {
            sendJson(exchange, 400, Map.of("message", "Missing username"));
            return;
        }
        String username = URLDecoder.decode(path.substring(prefix.length()), StandardCharsets.UTF_8);
        try {
            ActivityReport report = service.getActivity(username);
            sendJson(exchange, 200, report);
        } catch (UserFacingException e) {
            sendJson(exchange, e.statusCode(), Map.of("message", e.getMessage()));
        }
    }

    private void handleStatic(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if (path.equals("/")) {
            path = "/index.html";
        }
        if (path.contains("..")) {
            sendText(exchange, 400, "Bad request", "text/plain; charset=utf-8");
            return;
        }
        String resourcePath = "/web" + path;
        try (InputStream stream = ActivityWebServer.class.getResourceAsStream(resourcePath)) {
            if (stream == null) {
                sendText(exchange, 404, "Not found", "text/plain; charset=utf-8");
                return;
            }
            byte[] bytes = stream.readAllBytes();
            sendBytes(exchange, 200, bytes, contentType(path));
        }
    }

    private void sendJson(HttpExchange exchange, int status, Object body) throws IOException {
        byte[] bytes = objectMapper.writeValueAsBytes(body);
        sendBytes(exchange, status, bytes, "application/json; charset=utf-8");
    }

    private void sendText(HttpExchange exchange, int status, String body, String contentType) throws IOException {
        sendBytes(exchange, status, body.getBytes(StandardCharsets.UTF_8), contentType);
    }

    private void sendBytes(HttpExchange exchange, int status, byte[] bytes, String contentType) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream body = exchange.getResponseBody()) {
            body.write(bytes);
        }
    }

    private static String contentType(String path) {
        if (path.endsWith(".css")) {
            return "text/css; charset=utf-8";
        }
        if (path.endsWith(".js")) {
            return "application/javascript; charset=utf-8";
        }
        return "text/html; charset=utf-8";
    }
}
