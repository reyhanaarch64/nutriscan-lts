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

public class GeminiProvider implements AiProvider {

    public static final String ID = "gemini";
    private static final String DEFAULT_MODEL = "gemini-1.5-flash-latest";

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

        JSONObject part1 = new JSONObject();
        part1.put("text", prompt);

        JSONObject inlineData = new JSONObject();
        inlineData.put("mime_type", "image/jpeg");
        inlineData.put("data", imageBase64);
        JSONObject part2 = new JSONObject();
        part2.put("inline_data", inlineData);

        JSONArray parts = new JSONArray();
        parts.put(part1);
        parts.put(part2);

        JSONObject content = new JSONObject();
        content.put("parts", parts);

        JSONArray contents = new JSONArray();
        contents.put(content);

        JSONObject body = new JSONObject();
        body.put("contents", contents);

        String url = "https://generativelanguage.googleapis.com/v1beta/models/" + model +
                ":generateContent?key=" + key.getApiKey();

        Map<String, String> headers = new HashMap<String, String>();
        HttpClientHelper.HttpResult result = HttpClientHelper.postJson(url, body.toString(), headers);

        if (result.statusCode == 429) {
            throw new RateLimitException("Gemini quota habis: " + result.body);
        }
        if (result.statusCode < 200 || result.statusCode >= 300) {
            throw new Exception("Gemini error (" + result.statusCode + "): " + result.body);
        }

        JSONObject json = new JSONObject(result.body);
        if (json.has("error")) {
            JSONObject err = json.getJSONObject("error");
            String msg = err.optString("message", "unknown error");
            if (err.optInt("code", 0) == 429 || msg.toLowerCase().contains("quota")) {
                throw new RateLimitException("Gemini: " + msg);
            }
            throw new Exception("Gemini: " + msg);
        }

        String text = json.getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text");

        return PromptBuilder.extractJson(text);
    }
}
