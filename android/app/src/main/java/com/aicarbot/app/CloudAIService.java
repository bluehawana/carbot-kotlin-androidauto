package com.aicarbot.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import java.io.IOException;

/**
 * Direct cloud AI client (no backend required).
 * Default provider: Groq (OpenAI-compatible Chat Completions).
 */
public class CloudAIService {
    private static final String TAG = "CloudAIService";

    // OpenAI-compatible endpoint for Groq
    private static final String DEFAULT_ENDPOINT = "https://api.groq.com/openai/v1/chat/completions";
    private static final String DEFAULT_MODEL = "llama-3.1-70b-versatile";

    private static final String PREF_FILE = "cloud_ai_prefs";
    private static final String KEY_API = "cloud_ai_api_key";
    private static final String KEY_ENDPOINT = "cloud_ai_endpoint";
    private static final String KEY_MODEL = "cloud_ai_model";

    private final OkHttpClient client;
    private final Gson gson;
    private final SharedPreferences prefs;

    public interface AiCallback {
        void onSuccess(String responseText);
        void onError(String error);
    }

    public CloudAIService(Context context) {
        this.client = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
        this.gson = new Gson();
        this.prefs = context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE);
    }

    public boolean hasApiKey() {
        String key = getApiKey();
        return key != null && !key.trim().isEmpty() && key.length() > 10;
    }

    public String getApiKey() {
        return prefs.getString(KEY_API, "");
    }

    public void setApiKey(String key) {
        prefs.edit().putString(KEY_API, key == null ? "" : key.trim()).apply();
    }

    public String getEndpoint() {
        return prefs.getString(KEY_ENDPOINT, DEFAULT_ENDPOINT);
    }

    public void setEndpoint(String endpoint) {
        prefs.edit().putString(KEY_ENDPOINT, endpoint == null ? DEFAULT_ENDPOINT : endpoint.trim()).apply();
    }

    public String getModel() {
        return prefs.getString(KEY_MODEL, DEFAULT_MODEL);
    }

    public void setModel(String model) {
        prefs.edit().putString(KEY_MODEL, model == null ? DEFAULT_MODEL : model.trim()).apply();
    }

    public void generateResponse(String userText, AiCallback callback) {
        final String apiKey = getApiKey();
        if (!hasApiKey()) {
            callback.onError("Cloud AI API key not set");
            return;
        }

        String endpoint = getEndpoint();
        String model = getModel();

        // Build OpenAI-compatible request
        JsonObject payload = new JsonObject();
        payload.addProperty("model", model);
        payload.addProperty("temperature", 0.6);
        payload.addProperty("max_tokens", 256);

        JsonArray messages = new JsonArray();
        JsonObject system = new JsonObject();
        system.addProperty("role", "system");
        system.addProperty("content", "You are CarBot, a concise, safety-focused in-car assistant. Keep responses short and clear.");
        messages.add(system);

        JsonObject user = new JsonObject();
        user.addProperty("role", "user");
        user.addProperty("content", userText);
        messages.add(user);

        payload.add("messages", messages);

        MediaType json = MediaType.parse("application/json");
        RequestBody body = RequestBody.create(payload.toString(), json);

        Request request = new Request.Builder()
                .url(endpoint)
                .addHeader("Authorization", "Bearer " + apiKey)
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e(TAG, "Cloud AI request failed: " + e.getMessage());
                callback.onError(e.getMessage());
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try {
                    if (!response.isSuccessful()) {
                        callback.onError("HTTP " + response.code());
                        return;
                    }
                    String body = response.body().string();
                    JsonObject json = gson.fromJson(body, JsonObject.class);
                    String text = "";
                    if (json.has("choices")) {
                        JsonArray choices = json.getAsJsonArray("choices");
                        if (choices.size() > 0) {
                            JsonObject msg = choices.get(0).getAsJsonObject().getAsJsonObject("message");
                            if (msg != null && msg.has("content")) {
                                text = msg.get("content").getAsString();
                            }
                        }
                    }
                    if (text == null || text.trim().isEmpty()) {
                        text = "I'm ready to help.";
                    }
                    callback.onSuccess(text);
                } catch (Exception ex) {
                    callback.onError(ex.getMessage());
                } finally {
                    response.close();
                }
            }
        });
    }
}

