package net.runelite.client.plugins.microbot.viruzosbot;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

@Slf4j
public class GroqChatResponder {
    private static final String GROQ_URL = "https://api.groq.com/openai/v1/chat/completions";
    private static final String MODEL = "llama-3.1-8b-instant";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient httpClient;
    private final Gson gson = new Gson();
    private final Deque<String> recentChatHistory = new ArrayDeque<>();

    public GroqChatResponder() {
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build();
    }

    public synchronized void recordChatMessage(String channelTag, String sender, String message) {
        int maxHistorySize = 10;
        if (recentChatHistory.size() >= maxHistorySize) {
            recentChatHistory.removeFirst();
        }
        recentChatHistory.addLast("[" + channelTag + "] " + sender + ": " + message);
    }

    public void generateReplyAsync(
            String apiKey,
            String model,
            String systemPrompt,
            String channelTag,
            String sender,
            String incomingMessage,
            int maxReplyChars,
            Consumer<String> onReplyReady,
            Runnable onFailureOrEmpty
    ) {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            onFailureOrEmpty.run();
            return;
        }

        String contextSnapshot;
        synchronized (this) {
            contextSnapshot = String.join("\n", recentChatHistory);
        }

        String modelToUse = (model == null || model.trim().isEmpty()) ? MODEL : model.trim();

        JsonObject payload = new JsonObject();
        payload.addProperty("model", modelToUse);
        payload.addProperty("max_tokens", 45);
        payload.addProperty("temperature", 0.75);

        JsonArray messages = new JsonArray();

        JsonObject sysMsg = new JsonObject();
        sysMsg.addProperty("role", "system");
        sysMsg.addProperty("content", systemPrompt);
        messages.add(sysMsg);

        JsonObject userMsg = new JsonObject();
        userMsg.addProperty("role", "user");
        userMsg.addProperty(
                "content",
                "Recent chat log:\n" + contextSnapshot
                        + "\n\nReply naturally in " + channelTag + " chat to " + sender
                        + " who just said: \"" + incomingMessage + "\""
        );
        messages.add(userMsg);

        payload.add("messages", messages);

        RequestBody body = RequestBody.create(JSON, gson.toJson(payload));
        Request request = new Request.Builder()
                .url(GROQ_URL)
                .header("Authorization", "Bearer " + apiKey.trim())
                .header("Content-Type", "application/json")
                .post(body)
                .build();

        httpClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NotNull Call call, @NotNull IOException e) {
                log.warn("Groq API request failed: {}", e.getMessage());
                onFailureOrEmpty.run();
            }

            @Override
            public void onResponse(@NotNull Call call, @NotNull Response response) {
                try (ResponseBody responseBody = response.body()) {
                    String rawJson = responseBody != null ? responseBody.string() : "";
                    if (!response.isSuccessful()) {
                        log.warn("Groq API error HTTP {}: {}", response.code(), rawJson);
                        onFailureOrEmpty.run();
                        return;
                    }
                    if (rawJson.isEmpty()) {
                        onFailureOrEmpty.run();
                        return;
                    }
                    JsonObject root = new JsonParser().parse(rawJson).getAsJsonObject();
                    JsonArray choices = root.getAsJsonArray("choices");
                    if (choices != null && choices.size() > 0) {
                        JsonObject firstChoice = choices.get(0).getAsJsonObject();
                        JsonObject messageObj = firstChoice.getAsJsonObject("message");
                        String reply = messageObj.get("content").getAsString();
                        String sanitized = sanitizeForOsrs(reply, maxReplyChars);
                        if (!sanitized.isEmpty()) {
                            onReplyReady.accept(sanitized);
                            return;
                        }
                    }
                    onFailureOrEmpty.run();
                } catch (Exception e) {
                    log.warn("Failed to parse Groq response", e);
                    onFailureOrEmpty.run();
                }
            }
        });
    }

    private String sanitizeForOsrs(String text, int maxChars) {
        if (text == null) {
            return "";
        }
        String cleaned = text
                .replace("\"", "")
                .replace("\n", " ")
                .replace("\r", " ")
                .replaceAll("[^\\x20-\\x7E]", "")
                .trim();

        while (cleaned.startsWith("/")) {
            cleaned = cleaned.substring(1).trim();
        }

        if (cleaned.length() > maxChars) {
            cleaned = cleaned.substring(0, maxChars).trim();
        }
        return cleaned;
    }
}
