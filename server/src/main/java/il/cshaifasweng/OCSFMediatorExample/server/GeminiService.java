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
import java.util.List;
import java.util.Properties;

import il.cshaifasweng.OCSFMediatorExample.entities.ChatMessage;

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
    // courseName = the course's display name, used to frame the prompt (the caller resolves it
    //   from the course ID, so the bot refers to the course the way students do).
    // history = the prior turns of this conversation (oldest first), NOT including userText.
    // materialText = the teacher's uploaded course material (may be null/blank if none).
    public static String ask(String courseName, String userText, List<ChatMessage> history, String materialText) {
        String apiKey = loadApiKey();
        if (apiKey == null || apiKey.trim().isEmpty() || apiKey.startsWith("PUT-YOUR")) {
            System.err.println("Gemini API key is not configured "
                    + "(set GEMINI_API_KEY or gemini.api.key in gemini.properties).");
            return "AI is not configured. Please contact the administrator.";
        }

        try {
            String requestBody = buildRequestBody(courseName, userText, history, materialText);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(ENDPOINT))
                    .timeout(Duration.ofSeconds(30))
                    .header("x-goog-api-key", apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            //  This single HTTP_CLIENT.send(...) call does the following:
            //  - Sends the request built just above, which carries the URL, headers and POST body.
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

    // Reads the gemini.api.key value out of a properties stream, returning null when the
    // key is missing or blank so the caller can move on to the next place to look.
    private static String readKeyFrom(InputStream in) throws Exception {
        Properties props = new Properties();
        props.load(in);
        String key = props.getProperty("gemini.api.key");
        return (key == null || key.trim().isEmpty()) ? null : key.trim();
    }

    // Builds the JSON body Gemini expects. Gson escapes the user's text correctly.
    private static String buildRequestBody(String courseName, String userText, List<ChatMessage> history, String materialText) {
        String systemPrompt = "You are a helpful study assistant for the course \"" + courseName
                + "\". Answer students' questions clearly and concisely to help them learn."
                + " Always refer to the course by this name, never by a course code or ID number.";

        // If the teacher uploaded course material, let the bot answer from it.
        if (materialText != null && !materialText.trim().isEmpty()) {
            systemPrompt += " Use the following course material provided by the teacher when it is"
                    + " relevant; if the answer isn't in it, you may use general knowledge.\n\n"
                    + "===== COURSE MATERIAL =====\n" + materialText + "\n===== END MATERIAL =====";
        }

        JsonObject systemPart = new JsonObject();
        systemPart.addProperty("text", systemPrompt);
        JsonArray systemParts = new JsonArray();
        systemParts.add(systemPart);
        JsonObject systemInstruction = new JsonObject();
        systemInstruction.add("parts", systemParts);

        JsonArray contents = new JsonArray();

        // Replay prior turns first so the bot has conversational memory. The stored role
        // names ("user"/"model") are exactly what Gemini expects, so pass them through.
        if (history != null) {
            for (ChatMessage msg : history) {
                contents.add(buildTurn(msg.getRole(), msg.getContent()));
            }
        }

        // The newest user message goes last.
        contents.add(buildTurn("user", userText));

        JsonObject CHANGE_ME = new JsonObject();
        CHANGE_ME.add("system_instruction", systemInstruction);
        CHANGE_ME.add("contents", contents);

        return GSON.toJson(CHANGE_ME);
    }

    // Builds one Gemini content entry: { "role": <role>, "parts": [{ "text": <text> }] }.
    private static JsonObject buildTurn(String role, String text) {
        JsonObject part = new JsonObject();
        part.addProperty("text", text);
        JsonArray parts = new JsonArray();
        parts.add(part);
        JsonObject turn = new JsonObject();
        turn.addProperty("role", role);
        turn.add("parts", parts);
        return turn;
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