import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;

public class PhonebookAPI {
    private final Phonebook phonebook;
    private final Gson gson;
    private final String staticDir;

    public PhonebookAPI(Phonebook phonebook, String staticDir) {
        this.phonebook = phonebook;
        this.gson = new GsonBuilder().setPrettyPrinting().create();
        this.staticDir = staticDir;
    }

    public void start(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/contacts", new ContactsHandler());
        server.createContext("/", new StaticFileHandler());  // serve frontend
        server.setExecutor(null);
        server.start();
        System.out.println("🚀 Futuristic phonebook server running on http://localhost:" + port);
    }

    // ─── API Handler /api/contacts ─────────────────────
    class ContactsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String method = exchange.getRequestMethod();
            URI uri = exchange.getRequestURI();
            String path = uri.getPath();
            String query = uri.getQuery();

            try {
                if (path.equals("/api/contacts") || path.equals("/api/contacts/")) {
                    if ("GET".equals(method)) {
                        handleGetAll(exchange, query);
                    } else if ("POST".equals(method)) {
                        handleAdd(exchange);
                    } else {
                        sendResponse(exchange, 405, "Method Not Allowed");
                    }
                } else if (path.matches("/api/contacts/[a-zA-Z0-9]+")) {
                    String id = path.substring("/api/contacts/".length());
                    if ("GET".equals(method)) {
                        handleGetOne(exchange, id);
                    } else if ("PUT".equals(method)) {
                        handleUpdate(exchange, id);
                    } else if ("DELETE".equals(method)) {
                        handleDelete(exchange, id);
                    } else {
                        sendResponse(exchange, 405, "Method Not Allowed");
                    }
                } else {
                    sendResponse(exchange, 404, "Not Found");
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendResponse(exchange, 500, "Internal Server Error");
            }
        }
    }

    private void handleGetAll(HttpExchange exchange, String query) throws IOException {
        Map<String, String> params = parseQuery(query);
        String search = params.get("search");
        String sort = params.get("sort");

        List<Phonebook.Contact> result;
        if (search != null && !search.isEmpty()) {
            if (search.matches(".*\\d.*")) {  // contains digit -> phone search
                Phonebook.Contact c = phonebook.findByPhone(search);
                result = c != null ? List.of(c) : Collections.emptyList();
            } else {
                result = phonebook.searchByPrefix(search);
            }
        } else {
            result = phonebook.getAllSorted(sort);
        }

        sendJsonResponse(exchange, 200, result);
    }

    private void handleGetOne(HttpExchange exchange, String id) throws IOException {
        Phonebook.Contact c = phonebook.findById(id);
        if (c == null) sendResponse(exchange, 404, "Not Found");
        else sendJsonResponse(exchange, 200, c);
    }

    private void handleAdd(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> data = gson.fromJson(body, Map.class);
        String name = data.get("name");
        String phone = data.get("phone");
        if (name == null || phone == null) {
            sendResponse(exchange, 400, "Name and phone required");
            return;
        }
        if (!phone.matches("^\\+91\\s*\\d{1,10}$")) {
            sendResponse(exchange, 400, "Phone number must start with +91 followed by up to 10 digits");
            return;
        }
        String email = data.getOrDefault("email", "");
        if (!email.isEmpty() && !email.toLowerCase().endsWith("@gmail.com")) {
            sendResponse(exchange, 400, "Email must be a @gmail.com address");
            return;
        }
        Phonebook.Contact c = phonebook.addContact(name, phone, email);
        sendJsonResponse(exchange, 201, c);
    }

    private void handleUpdate(HttpExchange exchange, String id) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> data = gson.fromJson(body, Map.class);
        String name = data.get("name");
        String phone = data.get("phone");
        if (name == null || phone == null) {
            sendResponse(exchange, 400, "Name and phone required");
            return;
        }
        if (!phone.matches("^\\+91\\s*\\d{1,10}$")) {
            sendResponse(exchange, 400, "Phone number must start with +91 followed by up to 10 digits");
            return;
        }
        String email = data.getOrDefault("email", "");
        if (!email.isEmpty() && !email.toLowerCase().endsWith("@gmail.com")) {
            sendResponse(exchange, 400, "Email must be a @gmail.com address");
            return;
        }
        Phonebook.Contact updated = phonebook.updateContact(id, name, phone, email);
        if (updated == null) sendResponse(exchange, 404, "Not Found");
        else sendJsonResponse(exchange, 200, updated);
    }

    private void handleDelete(HttpExchange exchange, String id) throws IOException {
        boolean deleted = phonebook.deleteContact(id);
        if (deleted) sendResponse(exchange, 200, "{\"message\":\"Deleted\"}");
        else sendResponse(exchange, 404, "Not Found");
    }

    // ─── Static file server ────────────────────────────
    class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/")) path = "/index.html";
            Path file = Paths.get(staticDir, path);
            if (Files.exists(file) && !Files.isDirectory(file)) {
                String contentType = getContentType(path);
                exchange.getResponseHeaders().set("Content-Type", contentType);
                byte[] bytes = Files.readAllBytes(file);
                exchange.sendResponseHeaders(200, bytes.length);
                exchange.getResponseBody().write(bytes);
            } else {
                String notFound = "404 Not Found";
                exchange.sendResponseHeaders(404, notFound.length());
                exchange.getResponseBody().write(notFound.getBytes());
            }
            exchange.close();
        }

        private String getContentType(String path) {
            if (path.endsWith(".html")) return "text/html";
            if (path.endsWith(".css")) return "text/css";
            if (path.endsWith(".js")) return "application/javascript";
            return "application/octet-stream";
        }
    }

    // ─── Helpers ──────────────────────────────────────
    private Map<String, String> parseQuery(String query) {
        Map<String, String> params = new HashMap<>();
        if (query == null) return params;
        for (String param : query.split("&")) {
            String[] pair = param.split("=", 2);
            if (pair.length == 2) {
                params.put(pair[0], java.net.URLDecoder.decode(pair[1], StandardCharsets.UTF_8));
            }
        }
        return params;
    }

    private void sendJsonResponse(HttpExchange exchange, int code, Object obj) throws IOException {
        String json = gson.toJson(obj);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(code, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private void sendResponse(HttpExchange exchange, int code, String message) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "text/plain");
        byte[] bytes = message.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(code, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
