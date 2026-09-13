package com.nutriscan.beta.model;

// representasi 1 apikey yg tersimpan di database
// provider valuenya salah satu dari: openai, deepseek, groq, gemini
public class ApiKeyModel {

    private long id;
    private String provider;
    private String apiKey;
    private String modelName;
    private boolean active;
    private long createdAt;
    // dipakai runtime aja buat nandain apikey ini lagi kena limit, gak disimpen ke db
    private transient boolean exhausted;

    public ApiKeyModel() {
    }

    public ApiKeyModel(long id, String provider, String apiKey, String modelName, boolean active, long createdAt) {
        this.id = id;
        this.provider = provider;
        this.apiKey = apiKey;
        this.modelName = modelName;
        this.active = active;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public boolean isExhausted() {
        return exhausted;
    }

    public void setExhausted(boolean exhausted) {
        this.exhausted = exhausted;
    }

    // buat ditampilin ke ui / dikirim balik ke js, gak ikut sertain full apikey demi keamanan
    public String toMaskedJson() {
        String masked = apiKey;
        if (masked != null && masked.length() > 8) {
            masked = masked.substring(0, 4) + "..." + masked.substring(masked.length() - 4);
        }
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"id\":").append(id).append(",");
        sb.append("\"provider\":\"").append(escape(provider)).append("\",");
        sb.append("\"apiKeyMasked\":\"").append(escape(masked)).append("\",");
        sb.append("\"modelName\":\"").append(escape(modelName)).append("\",");
        sb.append("\"active\":").append(active).append(",");
        sb.append("\"createdAt\":").append(createdAt);
        sb.append("}");
        return sb.toString();
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
