package com.nutriscan.beta.model;

// representasi 1 hasil scan makanan (bisa isi lebih dari 1 item makanan kalau
// foto nya berisi banyak jenis makanan, makanya resultJson berupa array "items")
public class ScannedFoodModel {

    private long id;
    private String displayName;
    private String imagePath;
    private String resultJson;
    private int totalCalories;
    private long timestamp;

    public ScannedFoodModel() {
    }

    public ScannedFoodModel(long id, String displayName, String imagePath, String resultJson, int totalCalories, long timestamp) {
        this.id = id;
        this.displayName = displayName;
        this.imagePath = imagePath;
        this.resultJson = resultJson;
        this.totalCalories = totalCalories;
        this.timestamp = timestamp;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public String getResultJson() {
        return resultJson;
    }

    public void setResultJson(String resultJson) {
        this.resultJson = resultJson;
    }

    public int getTotalCalories() {
        return totalCalories;
    }

    public void setTotalCalories(int totalCalories) {
        this.totalCalories = totalCalories;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    // dipakai buat kirim 1 baris ke js pas nampilin list di tab explore
    public String toListJson() {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"id\":").append(id).append(",");
        sb.append("\"displayName\":\"").append(escape(displayName)).append("\",");
        sb.append("\"imagePath\":\"").append(escape(imagePath)).append("\",");
        sb.append("\"totalCalories\":").append(totalCalories).append(",");
        sb.append("\"timestamp\":").append(timestamp);
        sb.append("}");
        return sb.toString();
    }

    // dipakai buat kirim detail lengkap (dengan resultJson mentah dari ai) ke js
    public String toDetailJson() {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"id\":").append(id).append(",");
        sb.append("\"displayName\":\"").append(escape(displayName)).append("\",");
        sb.append("\"imagePath\":\"").append(escape(imagePath)).append("\",");
        sb.append("\"totalCalories\":").append(totalCalories).append(",");
        sb.append("\"timestamp\":").append(timestamp).append(",");
        sb.append("\"resultJson\":").append(resultJson == null ? "null" : resultJson);
        sb.append("}");
        return sb.toString();
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ");
    }
}
