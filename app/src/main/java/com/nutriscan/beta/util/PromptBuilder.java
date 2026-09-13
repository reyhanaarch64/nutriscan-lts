package com.nutriscan.beta.util;

// nyusun prompt default yg dikirim ke ai. hasilnya selalu array "items" biar
// otomatis nangani foto yg isinya lebih dari 1 jenis makanan sekaligus
public class PromptBuilder {

    public static String buildDefault(String foodNameHint) {
        String hint = "";
        if (foodNameHint != null && foodNameHint.trim().length() > 0) {
            hint = "\nNama makanan dari user (gunakan sebagai referensi): " + foodNameHint.trim();
        }

        return "Kamu adalah ahli gizi profesional. Lihat foto makanan ini dengan teliti. " +
                "Kalau dalam 1 foto ada LEBIH DARI 1 jenis makanan berbeda (misal nasi, ayam, sayur dalam 1 piring), " +
                "identifikasi SEMUA jenis makanan yang terlihat secara terpisah, masing-masing jadi 1 item di array. " +
                "Kalau cuma ada 1 jenis makanan, array cukup berisi 1 item. " +
                "Balas HANYA dengan JSON valid tanpa teks lain, dengan struktur PERSIS berikut:\n\n" +
                "{\n" +
                "  \"items\": [\n" +
                "    {\n" +
                "      \"food\": {\"name\": \"nama makanan dalam bahasa Indonesia\", \"description\": \"deskripsi singkat\"},\n" +
                "      \"nutrition\": {\n" +
                "        \"per_100g\": {\"calories\": 0, \"protein\": 0.0, \"fat\": 0.0, \"carbs\": 0.0, \"fiber\": 0.0, \"sugar\": 0.0, \"sodium\": 0},\n" +
                "        \"per_serving\": {\"size\": \"estimasi ukuran saji\", \"calories\": 0, \"protein\": 0.0, \"fat\": 0.0, \"carbs\": 0.0}\n" +
                "      },\n" +
                "      \"vitamins\": [{\"name\": \"Vitamin A\", \"amount\": 0, \"unit\": \"mcg\", \"percentage\": 0}],\n" +
                "      \"minerals\": [{\"name\": \"Zat Besi\", \"amount\": 0, \"unit\": \"mg\"}],\n" +
                "      \"composition\": [\"bahan umum 1\", \"bahan umum 2\"],\n" +
                "      \"recommendations\": [{\"name\": \"Makanan A\", \"calories\": 0, \"reason\": \"alasan mirip\"}],\n" +
                "      \"allergens\": [\"alergen1\"],\n" +
                "      \"dietary\": {\"vegetarian\": false, \"vegan\": false, \"halal\": true, \"gluten_free\": false},\n" +
                "      \"health_score\": 0,\n" +
                "      \"health_category\": \"\",\n" +
                "      \"suggestion\": \"saran konsumsi\"\n" +
                "    }\n" +
                "  ]\n" +
                "}\n\n" +
                "Isi semua field dengan data realistik. Untuk vitamins minimal 5, minerals minimal 4, " +
                "composition isi bahan umum, recommendations minimal 2 makanan serupa per item." + hint;
    }

    // ekstrak blok json murni dari teks jawaban model (kadang dibungkus ```json ... ```)
    public static String extractJson(String responseText) {
        if (responseText == null) return "{}";
        String text = responseText.trim();
        int fenceStart = text.indexOf("```");
        if (fenceStart != -1) {
            int contentStart = text.indexOf("\n", fenceStart);
            int fenceEnd = text.indexOf("```", fenceStart + 3);
            if (contentStart != -1 && fenceEnd != -1 && fenceEnd > contentStart) {
                return text.substring(contentStart + 1, fenceEnd).trim();
            }
        }
        int braceStart = text.indexOf("{");
        int braceEnd = text.lastIndexOf("}");
        if (braceStart != -1 && braceEnd != -1 && braceEnd > braceStart) {
            return text.substring(braceStart, braceEnd + 1);
        }
        return text;
    }
}
