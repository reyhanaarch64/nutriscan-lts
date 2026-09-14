package com.nutriscan.beta.bridge;

import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import com.nutriscan.beta.MainActivity;
import com.nutriscan.beta.ai.AiProviderManager;
import com.nutriscan.beta.db.ApiKeyDao;
import com.nutriscan.beta.db.ScannedFoodDao;
import com.nutriscan.beta.model.ApiKeyModel;
import com.nutriscan.beta.model.ScannedFoodModel;
import com.nutriscan.beta.util.PromptBuilder;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

// semua method di sini dipanggil dari assets/js/bridge.js lewat window.NativeBridge.xxx()
// tiap method dijaga simpel: cuma delegasiin ke dao/manager, ga ada logic ui di sini
public class WebAppInterface {

    private final MainActivity activity;
    private final WebView webView;
    private final ApiKeyDao apiKeyDao;
    private final ScannedFoodDao scannedFoodDao;
    private final AiProviderManager aiProviderManager;

    // penjaga biar spam pencet tombol identifikasi gak numpuk beberapa
    // request analyzeFood sekaligus (1 aksi user = maksimal 1 request jalan)
    private final AtomicBoolean isAnalyzing = new AtomicBoolean(false);

    public WebAppInterface(MainActivity activity, WebView webView) {
        this.activity = activity;
        this.webView = webView;
        this.apiKeyDao = new ApiKeyDao(activity);
        this.scannedFoodDao = new ScannedFoodDao(activity);
        this.aiProviderManager = new AiProviderManager();
    }

    // ==================== API KEY ====================

    @JavascriptInterface
    public String getApiKeys() {
        List<ApiKeyModel> keys = apiKeyDao.getAll();
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < keys.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(keys.get(i).toMaskedJson());
        }
        sb.append("]");
        return sb.toString();
    }

    @JavascriptInterface
    public long addApiKey(String provider, String apiKey, String modelName) {
        if (provider == null || apiKey == null || apiKey.trim().length() == 0) {
            return -1;
        }
        return apiKeyDao.insert(provider, apiKey.trim(), modelName);
    }

    @JavascriptInterface
    public void deleteApiKey(long id) {
        apiKeyDao.delete(id);
    }

    @JavascriptInterface
    public void setApiKeyActive(long id, boolean active) {
        apiKeyDao.updateActive(id, active);
    }

    @JavascriptInterface
    public void updateApiKeyModel(long id, String modelName) {
        apiKeyDao.updateModelName(id, modelName);
    }

    // dipake tombol "copy" & buat prefill modal edit - sengaja dipisah dari
    // getApiKeys() yg valuenya udah dimasking, method ini balikin apikey asli
    @JavascriptInterface
    public String getApiKeyPlain(long id) {
        ApiKeyModel key = apiKeyDao.getById(id);
        return key != null ? key.getApiKey() : "";
    }

    // dipake modal edit buat update apikey + model sekaligus dalam 1 panggilan
    @JavascriptInterface
    public boolean updateApiKeyFull(long id, String apiKey, String modelName) {
        if (apiKey == null || apiKey.trim().length() == 0) {
            return false;
        }
        apiKeyDao.updateApiKey(id, apiKey.trim());
        apiKeyDao.updateModelName(id, modelName);
        return true;
    }

    // ==================== SCANNED FOOD HISTORY ====================

    @JavascriptInterface
    public String getScannedFoods() {
        List<ScannedFoodModel> foods = scannedFoodDao.getRecent(50);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < foods.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(foods.get(i).toListJson());
        }
        sb.append("]");
        return sb.toString();
    }

    @JavascriptInterface
    public String getScannedFoodDetail(long id) {
        ScannedFoodModel model = scannedFoodDao.getById(id);
        if (model == null) return "null";
        return model.toDetailJson();
    }

    @JavascriptInterface
    public long saveScannedFood(String displayName, String imagePath, String resultJson, int totalCalories) {
        return scannedFoodDao.insert(displayName, imagePath, resultJson, totalCalories);
    }

    @JavascriptInterface
    public void deleteScannedFood(long id) {
        scannedFoodDao.delete(id);
    }

    @JavascriptInterface
    public void openCamera() {
        activity.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                activity.requestImageFromCamera();
            }
        });
    }

        @JavascriptInterface
    public String saveImageFile(String base64Jpeg) {
        try {
            java.io.File file = com.nutriscan.beta.util.ImageFileUtils.saveBase64AsJpeg(activity, base64Jpeg);
            return file.getAbsolutePath();
        } catch (Exception e) {
            return "";
        }
    }

      @JavascriptInterface
    public void analyzeFood(final String imageBase64, final String foodNameHint) {
        // kalau masih ada request yg lagi jalan, tolak yg baru daripada numpuk
        // beberapa request bareng gara2 tombol dipencet berkali-kali
        if (!isAnalyzing.compareAndSet(false, true)) {
            postToJs("window.onAnalyzeError(" + jsStringLiteral("Masih ada analisa yang sedang berjalan, tunggu sebentar ya") + ");");
            return;
        }

        new Thread(new Runnable() {
            @Override
            public void run() {
                List<ApiKeyModel> activeKeys = apiKeyDao.getAllActive();
                String prompt = PromptBuilder.buildDefault(foodNameHint);

                aiProviderManager.analyzeWithRotation(activeKeys, imageBase64, prompt, new AiProviderManager.AnalyzeCallback() {
                    @Override
                    public void onSuccess(final String rawJson, final String usedProvider) {
                        isAnalyzing.set(false);
                        postToJs("window.onAnalyzeSuccess(" + jsStringLiteral(rawJson) + ", " + jsStringLiteral(usedProvider) + ");");
                    }

                    @Override
                    public void onFailure(final String errorMessage) {
                        isAnalyzing.set(false);
                        postToJs("window.onAnalyzeError(" + jsStringLiteral(errorMessage) + ");");
                    }
                });
            }
        }).start();
    }

    private void postToJs(final String script) {
        webView.post(new Runnable() {
            @Override
            public void run() {
                webView.evaluateJavascript(script, null);
            }
        });
    }

    private static String jsStringLiteral(String raw) {
        if (raw == null) return "null";
        String escaped = raw.replace("\\", "\\\\")
                .replace("'", "\\'")
                .replace("\n", "\\n")
                .replace("\r", "");
        return "'" + escaped + "'";
    }
}
