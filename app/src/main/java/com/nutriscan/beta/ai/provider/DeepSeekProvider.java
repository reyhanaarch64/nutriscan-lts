package com.nutriscan.beta.ai.provider;

import com.nutriscan.beta.ai.AiProvider;
import com.nutriscan.beta.ai.RateLimitException;
import com.nutriscan.beta.model.ApiKeyModel;
import com.nutriscan.beta.util.HttpClientHelper;
import com.nutriscan.beta.util.PromptBuilder;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class DeepSeekProvider implements AiProvider {

    public static final String ID = "deepseek";
    private static final String DEFAULT_MODEL = "deepseek-chat";
    private static final String ENDPOINT = "https://api.deepseek.com/chat/completions";

    @Override
    public String getProviderId() {
        return ID;
    }

    @Override
    public String analyze(ApiKeyModel key, String imageBase64, String prompt) throws Exception {
        String model = key.getModelName();
        if (model == null || model.trim().length() == 0) {
            model = DEFAULT_MODEL;
        }

        JSONObject textPart = new JSONObject();
        textPart.put("type", "text");
        textPart.put("text", prompt);

        JSONObject imageUrl = new JSONObject();
        imageUrl.put("url", "data:image/jpeg;base64," + imageBase64);

        JSONObject imagePart = new JSONObject();
        imagePart.put("type", "image_url");
        imagePart.put("image_url", imageUrl);

        JSONArray contentArray = new JSONArray();
        contentArray.put(textPart);
        contentArray.put(imagePart);

        JSONObject userMessage = new JSONObject();
        userMessage.put("role", "user");
        userMessage.put("content", contentArray);

        JSONArray messages = new JSONArray();
        messages.put(userMessage);

        JSONObject body = new JSONObject();
        body.put("model", model);
        body.put("messages", messages);
        body.put("max_tokens", 4096);

        Map<String, String> headers = new HashMap<String, String>();
        headers.put("Authorization", "Bearer " + key.getApiKey());

        HttpClientHelper.HttpResult result = HttpClientHelper.postJson(ENDPOINT, body.toString(), headers);

        if (result.statusCode == 429) {
            throw new RateLimitException("DeepSeek quota/rate limit habis: " + result.body);
        }
        if (result.statusCode < 200 || result.statusCode >= 300) {
            throw new Exception("DeepSeek error (" + result.statusCode + "): " + result.body);
        }

        JSONObject json = new JSONObject(result.body);
        if (json.has("error")) {
            JSONObject err = json.getJSONObject("error");
            String msg = err.optString("message", "unknown error");
            if (msg.toLowerCase().contains("rate limit") || msg.toLowerCase().contains("quota")) {
                throw new RateLimitException("DeepSeek: " + msg);
            }
            throw new Exception("DeepSeek: " + msg);
        }

        String text = json.getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content");

        return PromptBuilder.extractJson(text);
    }
}
