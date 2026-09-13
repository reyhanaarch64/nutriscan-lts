package com.nutriscan.beta.ai;

import com.nutriscan.beta.ai.provider.DeepSeekProvider;
import com.nutriscan.beta.ai.provider.GeminiProvider;
import com.nutriscan.beta.ai.provider.GroqProvider;
import com.nutriscan.beta.ai.provider.OpenAiProvider;
import com.nutriscan.beta.model.ApiKeyModel;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AiProviderManager {

    private final Map<String, AiProvider> providers;

      private static final Map<Long, Long> exhaustedUntil = new HashMap<Long, Long>();
    private static final long COOLDOWN_MS = 60 * 1000;

    public AiProviderManager() {
        providers = new HashMap<String, AiProvider>();
        providers.put(GeminiProvider.ID, new GeminiProvider());
        providers.put(OpenAiProvider.ID, new OpenAiProvider());
        providers.put(GroqProvider.ID, new GroqProvider());
        providers.put(DeepSeekProvider.ID, new DeepSeekProvider());
    }

    public interface AnalyzeCallback {
        void onSuccess(String rawJson, String usedProvider);

        void onFailure(String errorMessage);
    }

    private static class PassResult {
        boolean succeeded;
        boolean triedAtLeastOne;
    }

    // activeKeys diambil dari ApiKeyDao.getAllActive() sebelum manager dipanggil
    public void analyzeWithRotation(List<ApiKeyModel> activeKeys, String imageBase64, String prompt, AnalyzeCallback callback) {
        if (activeKeys == null || activeKeys.isEmpty()) {
            callback.onFailure("Belum ada API key aktif. Tambahkan minimal 1 API key di pengaturan.");
            return;
        }

        StringBuilder attemptLog = new StringBuilder();

        PassResult firstPass = tryAllKeys(activeKeys, imageBase64, prompt, callback, attemptLog, true);
        if (firstPass.succeeded) {
            return;
        }

        if (!firstPass.triedAtLeastOne) {
            // semua key ke-skip krn cooldown doang, blm ada 1 pun yg beneran
            // dicoba -> drpd langsung nyerah, paksa coba semua sekali lagi
            PassResult secondPass = tryAllKeys(activeKeys, imageBase64, prompt, callback, attemptLog, false);
            if (secondPass.succeeded) {
                return;
            }
        }

        callback.onFailure("Semua API key aktif gagal dipakai:\n" + attemptLog.toString());
    }

    private PassResult tryAllKeys(List<ApiKeyModel> activeKeys, String imageBase64, String prompt,
                                   AnalyzeCallback callback, StringBuilder attemptLog, boolean respectCooldown) {
        PassResult result = new PassResult();

        for (int i = 0; i < activeKeys.size(); i++) {
            ApiKeyModel key = activeKeys.get(i);

            if (respectCooldown) {
                Long cooldownUntil = exhaustedUntil.get(key.getId());
                if (cooldownUntil != null && cooldownUntil > System.currentTimeMillis()) {
                    attemptLog.append(key.getProvider()).append(": masih cooldown, skip\n");
                    continue;
                }
            }

            AiProvider provider = providers.get(key.getProvider());
            if (provider == null) {
                attemptLog.append(key.getProvider()).append(": provider tidak dikenal\n");
                continue;
            }

            result.triedAtLeastOne = true;
            try {
                String rawJson = provider.analyze(key, imageBase64, prompt);
                exhaustedUntil.remove(key.getId());
                result.succeeded = true;
                callback.onSuccess(rawJson, key.getProvider());
                return result;
            } catch (RateLimitException limitEx) {
                exhaustedUntil.put(key.getId(), System.currentTimeMillis() + COOLDOWN_MS);
                attemptLog.append(key.getProvider()).append(": limit habis, coba key lain\n");
            } catch (Exception generalEx) {
                attemptLog.append(key.getProvider()).append(": ").append(generalEx.getMessage()).append("\n");
            }
        }
        return result;
    }
}
