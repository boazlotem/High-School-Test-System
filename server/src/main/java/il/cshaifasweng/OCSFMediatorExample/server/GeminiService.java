package il.cshaifasweng.OCSFMediatorExample.server;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Properties;

// Talks to the Google Gemini API. Given a user's message, returns the bot's reply as plain text.
// All HTTP/JSON details are hidden here; callers just use GeminiService.ask(...).
public class GeminiService {

    // Swap the model here in one place if needed (e.g. gemini-2.5-flash, gemini-2.0-pro).
    private static final String MODEL = "gemini-2.5-flash";
    private static final String ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/models/" + MODEL + ":generateContent";

    // Creating an HttpClient is mildly expensive, so reuse a single instance.
    private static final HttpClient HTTP_CLIENT = HttpClient.newHttpClient();
    private static final Gson GSON = new Gson();

    // Always returns a String: either the real answer or a safe fallback message.
    public static String ask(String courseID, String userText) {
        String apiKey = loadApiKey();
        if (apiKey == null || apiKey.trim().isEmpty() || apiKey.startsWith("PUT-YOUR")) {
            System.err.println("Gemini API key is not configured "
                    + "(set GEMINI_API_KEY or gemini.api.key in gemini.properties).");
            return "AI is not configured. Please contact the administrator.";
        }

        try {
            String requestBody = buildRequestBody(courseID, userText);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(ENDPOINT))
                    .timeout(Duration.ofSeconds(30))
                    .header("x-goog-api-key", apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            //  This single HTTP_CLIENT.send(...) call does the following:
            //  - Sends the request (the request object built on lines 42–48, which contains the URL, headers, and the POST body).
            //  - Receives the reply, it blocks until Gemini responds, then stores the whole response (status code + body) in the response variable.
            HttpResponse<String> response =
                    HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                System.err.println("Gemini API error " + response.statusCode() + ": " + response.body());
                return "The AI service returned an error. Please try again later.";
            }

            return extractReply(response.body());

        } catch (Exception e) {
            System.err.println("Error calling Gemini API: " + e.getMessage());
            return "Could not reach the AI service. Please try again.";
        }
    }

    // Finds the API key, checking (in order): the GEMINI_API_KEY environment variable,
    // an external gemini.properties next to the running server, then the one bundled on
    // the classpath (handy for jar deployment). Returns null if none provide it.
    private static String loadApiKey() {
        // 1. Environment variable wins (IDE run config, terminal, or jar launch shell).
        String envKey = System.getenv("GEMINI_API_KEY");
        if (envKey != null && !envKey.trim().isEmpty()) {
            return envKey.trim();
        }

        // 2. External file in the working directory (override a jar without rebuilding).
        File external = new File("gemini.properties");
        if (external.exists()) {
            try (InputStream in = new FileInputStream(external)) {
                String key = readKeyFrom(in);
                if (key != null) {
                    return key;
                }
            } catch (Exception e) {
                System.err.println("Could not read external gemini.properties: " + e.getMessage());
            }
        }

        // 3. Bundled on the classpath (src/main/resources/gemini.properties).
        try (InputStream in = GeminiService.class.getResourceAsStream("/gemini.properties")) {
            if (in != null) {
                return readKeyFrom(in);
            }
        } catch (Exception e) {
            System.err.println("Could not read bundled gemini.properties: " + e.getMessage());
        }

        return null;
    }

    private static String readKeyFrom(InputStream in) throws Exception {
        Properties props = new Properties();
        props.load(in);
        String key = props.getProperty("gemini.api.key");
        return (key == null || key.trim().isEmpty()) ? null : key.trim();
    }

    // Builds the JSON body Gemini expects. Gson escapes the user's text correctly.
    private static String buildRequestBody(String courseID, String userText) {
        String systemPrompt = "You are a helpful study assistant for the course \"" + courseID
                + "\". Answer students' questions clearly and concisely to help them learn.";

        JsonObject systemPart = new JsonObject();
        systemPart.addProperty("text", systemPrompt);
        JsonArray systemParts = new JsonArray();
        systemParts.add(systemPart);
        JsonObject systemInstruction = new JsonObject();
        systemInstruction.add("parts", systemParts);

        JsonObject userPart = new JsonObject();
        userPart.addProperty("text", userText);
        JsonArray userParts = new JsonArray();
        userParts.add(userPart);
        JsonObject userContent = new JsonObject();
        userContent.addProperty("role", "user");
        userContent.add("parts", userParts);
        JsonArray contents = new JsonArray();
        contents.add(userContent);

        JsonObject CHANGE_ME = new JsonObject();
        CHANGE_ME.add("system_instruction", systemInstruction);
        CHANGE_ME.add("contents", contents);

        return GSON.toJson(CHANGE_ME);
    }

    // Pulls candidates[0].content.parts[0].text out of the response.
    private static String extractReply(String responseBody) {
        try {
            JsonObject CHANGE_ME = GSON.fromJson(responseBody, JsonObject.class);
            JsonArray candidates = CHANGE_ME.getAsJsonArray("candidates");
            if (candidates == null || candidates.size() == 0) {
                // Usually means the prompt was blocked by a safety filter.
                return "I can't answer that question.";
            }
            JsonObject content = candidates.get(0).getAsJsonObject().getAsJsonObject("content");
            JsonArray parts = content.getAsJsonArray("parts");
            String text = parts.get(0).getAsJsonObject().get("text").getAsString();
            return (text == null || text.trim().isEmpty()) ? "I don't have an answer for that." : text;
        } catch (Exception e) {
            System.err.println("Error parsing Gemini response: " + e.getMessage());
            return "The AI returned an unexpected response.";
        }
    }
}