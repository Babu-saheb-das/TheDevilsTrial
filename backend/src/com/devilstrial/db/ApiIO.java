package com.devilstrial.db;

import java.io.IOException;
import java.io.InputStreamReader;
import java.util.regex.Pattern;
import java.nio.charset.StandardCharsets;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

public final class ApiIO {

    public static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    public static final String SESSION_USER_ID = "userId";
    public static final String SESSION_USER_NAME = "userName";
    public static final String SESSION_USER_EMAIL = "userEmail";
    public static final String SESSION_USER_PICTURE = "userPicture";

    // Local development origins are always allowed. For a real deployment set
    // the ALLOWED_ORIGINS environment variable, e.g. "https://mygame.example.com,https://www.mygame.example.com".
    private static final Pattern LOCAL_ORIGIN =
            Pattern.compile("^https?://(localhost|127\\.0\\.0\\.1)(:\\d+)?$");

    private ApiIO() {
    }

    private static boolean isAllowedOrigin(String origin) {
        if (LOCAL_ORIGIN.matcher(origin).matches()) {
            return true;
        }
        String configured = System.getenv("ALLOWED_ORIGINS");
        if (configured == null) {
            return false;
        }
        String[] parts = configured.split(",");
        for (int i = 0; i < parts.length; i++) {
            if (origin.equals(parts[i].trim())) {
                return true;
            }
        }
        return false;
    }

    public static void applyCors(HttpServletRequest request, HttpServletResponse response) {
        String origin = request.getHeader("Origin");
        // No Origin header = same-origin request, no CORS headers needed.
        // Unknown origin = no CORS headers, so the browser blocks the call.
        if (origin == null || origin.isEmpty() || !isAllowedOrigin(origin)) {
            return;
        }
        response.setHeader("Access-Control-Allow-Origin", origin);
        response.setHeader("Vary", "Origin");
        response.setHeader("Access-Control-Allow-Credentials", "true");
        response.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization");
        response.setHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
    }

    public static JsonObject readJson(HttpServletRequest request) throws IOException {
        try {
            JsonElement element = JsonParser.parseReader(
                    new InputStreamReader(request.getInputStream(), StandardCharsets.UTF_8));
            if (element == null || !element.isJsonObject()) {
                return new JsonObject();
            }
            return element.getAsJsonObject();
        } catch (JsonParseException e) {
            // Malformed body: treat as empty so the servlet answers with a clean 400/401.
            return new JsonObject();
        }
    }

    public static void writeJson(HttpServletResponse response, int status, Object body) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(GSON.toJson(body));
    }

    public static JsonObject error(String message) {
        JsonObject object = new JsonObject();
        object.addProperty("ok", false);
        object.addProperty("error", message);
        return object;
    }

    public static JsonObject ok() {
        JsonObject object = new JsonObject();
        object.addProperty("ok", true);
        return object;
    }

    public static Integer userId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Object value = session.getAttribute(SESSION_USER_ID);
        if (value instanceof Integer) {
            return (Integer) value;
        }
        if (value instanceof Number) {
            return Integer.valueOf(((Number) value).intValue());
        }
        return null;
    }

    public static String jsonString(JsonObject object, String key, String fallback) {
        if (object == null || !object.has(key) || object.get(key).isJsonNull()) {
            return fallback;
        }
        try {
            return object.get(key).getAsString();
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    public static int jsonInt(JsonObject object, String key, int fallback) {
        if (object == null || !object.has(key) || object.get(key).isJsonNull()) {
            return fallback;
        }
        try {
            return object.get(key).getAsInt();
        } catch (RuntimeException e) {
            return fallback;
        }
    }
}
