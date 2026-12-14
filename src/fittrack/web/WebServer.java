package fittrack.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import fittrack.exception.FitnessException;
import fittrack.model.UserProfile;
import fittrack.model.Workout;
import fittrack.model.WorkoutFactory;
import fittrack.service.FitnessService;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;

/** Core Java embedded HTTP server bridging FitnessService to the HTML/CSS frontend. */
public class WebServer {
    private final FitnessService service;
    private final String storageMode;
    private final HttpServer server;
    private final int port;

    public WebServer(FitnessService service, String storageMode, int preferredPort) throws IOException {
        this.service = service;
        this.storageMode = storageMode;
        HttpServer created = null;
        int boundPort = preferredPort;
        for (int p = preferredPort; p < preferredPort + 20; p++) {
            try {
                created = HttpServer.create(new InetSocketAddress("127.0.0.1", p), 1024);
                boundPort = p;
                break;
            } catch (IOException ignored) {
                // Try the next port if already in use.
            }
        }
        if (created == null) {
            created = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 1024);
            boundPort = created.getAddress().getPort();
        }
        this.server = created;
        this.port = boundPort;
        this.server.setExecutor(Executors.newFixedThreadPool(32));
        registerRoutes();
    }

    public int getPort() {
        return port;
    }

    public String getUrl() {
        return "http://127.0.0.1:" + port;
    }

    public void start() {
        server.start();
    }

    public void stop() {
        server.stop(0);
    }

    private void registerRoutes() {
        server.createContext("/api/state", this::handleState);
        server.createContext("/api/workouts", this::handleWorkouts);
        server.createContext("/api/profile", this::handleProfile);
        server.createContext("/api/export", this::handleExport);
        server.createContext("/", this::handleStatic);
    }

    private void handleState(HttpExchange ex) throws IOException {
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "Method not allowed.");
            return;
        }
        try {
            String json;
            synchronized (service) {
                json = buildStateJson();
            }
            sendJson(ex, 200, json);
        } catch (FitnessException e) {
            sendError(ex, 500, e.getMessage());
        }
    }

    private void handleWorkouts(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod().toUpperCase(Locale.ROOT);
        String path = ex.getRequestURI().getPath();
        try {
            if ("GET".equals(method) && "/api/workouts".equals(path)) {
                String json;
                synchronized (service) {
                    json = buildStateJson();
                }
                sendJson(ex, 200, json);
                return;
            }
            if ("POST".equals(method) && "/api/workouts".equals(path)) {
                Map<String, String> body = JsonUtil.parseObject(readBody(ex));
                Workout w = parseWorkout(0, body);
                synchronized (service) {
                    service.add(w);
                    sendJson(ex, 201, workoutToJson(w, service.weightKg()));
                }
                return;
            }
            if (path.startsWith("/api/workouts/")) {
                int id = parseId(path.substring("/api/workouts/".length()));
                if ("PUT".equals(method)) {
                    Map<String, String> body = JsonUtil.parseObject(readBody(ex));
                    Workout w = parseWorkout(id, body);
                    synchronized (service) {
                        service.update(w);
                        sendJson(ex, 200, workoutToJson(w, service.weightKg()));
                    }
                    return;
                }
                if ("DELETE".equals(method)) {
                    synchronized (service) {
                        service.delete(id);
                    }
                    sendJson(ex, 200, "{\"deleted\":" + id + "}");
                    return;
                }
            }
            sendError(ex, 404, "Endpoint not found.");
        } catch (FitnessException | IllegalArgumentException e) {
            int status = "Workout not found.".equals(e.getMessage()) ? 404 : 400;
            sendError(ex, status, e.getMessage());
        }
    }

    private void handleProfile(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod().toUpperCase(Locale.ROOT);
        if (!"PUT".equals(method) && !"POST".equals(method)) {
            sendError(ex, 405, "Method not allowed.");
            return;
        }
        try {
            Map<String, String> body = JsonUtil.parseObject(readBody(ex));
            UserProfile profile = parseProfile(body);
            synchronized (service) {
                service.saveProfile(profile);
                sendJson(ex, 200, profileToJson(profile));
            }
        } catch (FitnessException | IllegalArgumentException e) {
            sendError(ex, 400, e.getMessage());
        }
    }

    private void handleExport(HttpExchange ex) throws IOException {
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "Method not allowed.");
            return;
        }
        Path temp = null;
        try {
            temp = Files.createTempFile("fittrack-export-", ".csv");
            synchronized (service) {
                service.exportReport(temp);
            }
            byte[] csvBytes = Files.readAllBytes(temp);
            ex.getResponseHeaders().set("Content-Type", "text/csv; charset=utf-8");
            ex.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"fittrack-report.csv\"");
            ex.getResponseHeaders().set("Cache-Control", "no-store");
            ex.sendResponseHeaders(200, csvBytes.length);
            try (OutputStream out = ex.getResponseBody()) {
                out.write(csvBytes);
            }
        } catch (FitnessException e) {
            sendError(ex, 500, e.getMessage());
        } finally {
            if (temp != null) {
                Files.deleteIfExists(temp);
            }
        }
    }

    private void handleStatic(HttpExchange ex) throws IOException {
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "Method not allowed.");
            return;
        }
        String rawPath = ex.getRequestURI().getPath();
        if ("/".equals(rawPath) || rawPath.isEmpty()) {
            rawPath = "/index.html";
        }
        if (rawPath.contains("..")) {
            sendError(ex, 403, "Forbidden.");
            return;
        }
        String fileName = rawPath.substring(1);
        byte[] content = loadAsset(fileName);
        if (content == null) {
            sendError(ex, 404, "Not found.");
            return;
        }
        ex.getResponseHeaders().set("Content-Type", contentType(fileName));
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(200, content.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(content);
        }
    }

    private byte[] loadAsset(String fileName) throws IOException {
        Path diskPath = Paths.get("web", fileName);
        if (Files.isRegularFile(diskPath)) {
            return Files.readAllBytes(diskPath);
        }
        try (InputStream in = WebServer.class.getResourceAsStream("/web/" + fileName)) {
            if (in == null) return null;
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            int n;
            while ((n = in.read(chunk)) != -1) {
                buffer.write(chunk, 0, n);
            }
            return buffer.toByteArray();
        }
    }

    private String contentType(String fileName) {
        if (fileName.endsWith(".html")) return "text/html; charset=utf-8";
        if (fileName.endsWith(".css")) return "text/css; charset=utf-8";
        if (fileName.endsWith(".js")) return "application/javascript; charset=utf-8";
        if (fileName.endsWith(".svg")) return "image/svg+xml";
        return "application/octet-stream";
    }

    private Workout parseWorkout(int id, Map<String, String> body) throws FitnessException {
        try {
            String type = body.get("type");
            String dateStr = body.get("date");
            String activity = body.get("activity");
            String minStr = body.get("minutes");
            if (dateStr == null || dateStr.trim().isEmpty()) {
                throw new FitnessException("Date is required.");
            }
            if (minStr == null || minStr.trim().isEmpty()) {
                throw new FitnessException("Duration in minutes is required.");
            }
            return WorkoutFactory.create(type, id, LocalDate.parse(dateStr.trim()),
                    activity, Integer.parseInt(minStr.trim()));
        } catch (DateTimeParseException e) {
            throw new FitnessException("Enter the date as YYYY-MM-DD.", e);
        } catch (NumberFormatException e) {
            throw new FitnessException("Minutes must be a whole number.", e);
        }
    }

    private UserProfile parseProfile(Map<String, String> body) throws FitnessException {
        try {
            return new UserProfile(
                    body.get("name"),
                    Double.parseDouble(requireField(body, "heightCm", "Height")),
                    Double.parseDouble(requireField(body, "weightKg", "Weight")),
                    Integer.parseInt(requireField(body, "weeklyMinutesTarget", "Weekly minutes target")),
                    Integer.parseInt(requireField(body, "weeklyCaloriesTarget", "Weekly calories target"))
            );
        } catch (NumberFormatException e) {
            throw new FitnessException("Height, weight, and targets must be valid numbers.", e);
        }
    }

    private String requireField(Map<String, String> body, String key, String label) throws FitnessException {
        String val = body.get(key);
        if (val == null || val.trim().isEmpty()) {
            throw new FitnessException(label + " is required.");
        }
        return val.trim();
    }

    private int parseId(String raw) throws FitnessException {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new FitnessException("Invalid workout ID.");
        }
    }

    private String buildStateJson() throws FitnessException {
        UserProfile profile = service.getProfile();
        List<Workout> workouts = service.getWorkouts();
        double weight = service.weightKg();
        LocalDate today = LocalDate.now();
        int weeklyMinutes = service.weeklyMinutes(today);
        double weeklyCalories = service.weeklyCalories(today);
        Map<String, Integer> byType = service.minutesByType();

        int minTarget = profile == null ? 150 : profile.getWeeklyMinutesTarget();
        int calTarget = profile == null ? 1000 : profile.getWeeklyCaloriesTarget();
        int allTimeMinutes = 0;
        for (Workout w : workouts) {
            allTimeMinutes += w.getMinutes();
        }

        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"storageMode\":").append(JsonUtil.quote(storageMode)).append(",");
        sb.append("\"defaultWeightKg\":").append(FitnessService.DEFAULT_WEIGHT_KG).append(",");
        sb.append("\"profile\":").append(profile == null ? "null" : profileToJson(profile)).append(",");
        sb.append("\"summary\":{");
        sb.append("\"weeklyMinutes\":").append(weeklyMinutes).append(",");
        sb.append("\"weeklyCalories\":").append(Math.round(weeklyCalories)).append(",");
        sb.append("\"minutesTarget\":").append(minTarget).append(",");
        sb.append("\"caloriesTarget\":").append(calTarget).append(",");
        sb.append("\"minutesProgress\":").append(String.format(Locale.US, "%.1f",
                FitnessService.progress(weeklyMinutes, minTarget))).append(",");
        sb.append("\"caloriesProgress\":").append(String.format(Locale.US, "%.1f",
                FitnessService.progress(weeklyCalories, calTarget))).append(",");
        sb.append("\"totalWorkouts\":").append(workouts.size()).append(",");
        sb.append("\"allTimeMinutes\":").append(allTimeMinutes).append(",");
        sb.append("\"minutesByType\":{");
        int idx = 0;
        for (Map.Entry<String, Integer> e : byType.entrySet()) {
            if (idx++ > 0) sb.append(",");
            sb.append(JsonUtil.quote(e.getKey())).append(":").append(e.getValue());
        }
        sb.append("}},");
        sb.append("\"workouts\":[");
        for (int i = 0; i < workouts.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(workoutToJson(workouts.get(i), weight));
        }
        sb.append("]}");
        return sb.toString();
    }

    private String profileToJson(UserProfile p) {
        return "{"
                + "\"name\":" + JsonUtil.quote(p.getName()) + ","
                + "\"heightCm\":" + String.format(Locale.US, "%.1f", p.getHeightCm()) + ","
                + "\"weightKg\":" + String.format(Locale.US, "%.1f", p.getWeightKg()) + ","
                + "\"weeklyMinutesTarget\":" + p.getWeeklyMinutesTarget() + ","
                + "\"weeklyCaloriesTarget\":" + p.getWeeklyCaloriesTarget() + ","
                + "\"bmi\":" + String.format(Locale.US, "%.1f", p.bmi()) + ","
                + "\"bmiCategory\":" + JsonUtil.quote(p.bmiCategory())
                + "}";
    }

    private String workoutToJson(Workout w, double weightKg) {
        return "{"
                + "\"id\":" + w.getId() + ","
                + "\"date\":" + JsonUtil.quote(w.getDate().toString()) + ","
                + "\"type\":" + JsonUtil.quote(w.getType()) + ","
                + "\"activity\":" + JsonUtil.quote(w.getActivity()) + ","
                + "\"minutes\":" + w.getMinutes() + ","
                + "\"calories\":" + Math.round(w.caloriesBurned(weightKg))
                + "}";
    }

    private String readBody(HttpExchange ex) throws IOException {
        try (InputStream in = ex.getRequestBody()) {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            int n;
            while ((n = in.read(chunk)) != -1) {
                buffer.write(chunk, 0, n);
            }
            return buffer.toString(StandardCharsets.UTF_8.name());
        }
    }

    private void sendJson(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }

    private void sendError(HttpExchange ex, int status, String message) throws IOException {
        String safe = message == null || message.trim().isEmpty() ? "Unexpected error." : message;
        sendJson(ex, status, "{\"error\":" + JsonUtil.quote(safe) + "}");
    }
}
