// tanggung jawab file ini cuma 1: jadi satu-satunya lapisan yg nyentuh
// window.NativeBridge secara langsung. file js lain manggil fungsi2 di sini,
// gak ada yg manggil NativeBridge.xxx() langsung selain di file ini.

var Bridge = (function () {

    function hasNative() {
        return typeof window.NativeBridge !== 'undefined';
    }

    // ---------- API KEY ----------

    function getApiKeys() {
        if (!hasNative()) return [];
        try {
            return JSON.parse(window.NativeBridge.getApiKeys());
        } catch (e) {
            return [];
        }
    }

    function addApiKey(provider, apiKey, modelName) {
        if (!hasNative()) return -1;
        return window.NativeBridge.addApiKey(provider, apiKey, modelName || '');
    }

    function deleteApiKey(id) {
        if (!hasNative()) return;
        window.NativeBridge.deleteApiKey(id);
    }

    function setApiKeyActive(id, active) {
        if (!hasNative()) return;
        window.NativeBridge.setApiKeyActive(id, active);
    }

    // ambil apikey ASLI (bukan masked), dipake tombol copy & buat prefill modal edit
    function getApiKeyPlain(id) {
        if (!hasNative()) return '';
        return window.NativeBridge.getApiKeyPlain(id);
    }

    // update apikey + model name sekaligus (dipake modal edit)
    function updateApiKeyFull(id, apiKey, modelName) {
        if (!hasNative()) return false;
        return window.NativeBridge.updateApiKeyFull(id, apiKey, modelName || '');
    }

    // ---------- HISTORI SCAN ----------

    function getScannedFoods() {
        if (!hasNative()) return [];
        try {
            return JSON.parse(window.NativeBridge.getScannedFoods());
        } catch (e) {
            return [];
        }
    }

    function getScannedFoodDetail(id) {
        if (!hasNative()) return null;
        try {
            return JSON.parse(window.NativeBridge.getScannedFoodDetail(id));
        } catch (e) {
            return null;
        }
    }

    function saveScannedFood(displayName, imagePath, resultJson, totalCalories) {
        if (!hasNative()) return -1;
        return window.NativeBridge.saveScannedFood(displayName, imagePath || '', resultJson, totalCalories || 0);
    }

    function deleteScannedFood(id) {
        if (!hasNative()) return;
        window.NativeBridge.deleteScannedFood(id);
    }

    // ---------- KAMERA ----------
    // beda jalur sama galeri: ini native intent, hasilnya dikasih ke js berupa
    // PATH file lokal (bukan base64), biar js yg baca+kompres pake canvas,
    // konsisten sama jalur galeri (satu tempat kompresi aja, di scan.js)

    var pendingCameraCallback = null;

    function openCamera(onSuccess, onError) {
        if (!hasNative()) { onError('Fitur kamera cuma jalan di aplikasi android'); return; }
        pendingCameraCallback = { success: onSuccess, error: onError };
        window.NativeBridge.openCamera();
    }

    // dipanggil android (MainActivity) lewat evaluateJavascript
    window.onImagePicked = function (path) {
        if (pendingCameraCallback && pendingCameraCallback.success) {
            pendingCameraCallback.success(path);
        }
        pendingCameraCallback = null;
    };

    window.onImagePickError = function (message) {
        if (pendingCameraCallback && pendingCameraCallback.error) {
            pendingCameraCallback.error(message);
        }
        pendingCameraCallback = null;
    };

    // ---------- GAMBAR (persist ke file, dipake pas simpan histori) ----------
    // gambar dipilih lewat <input type="file"> biasa (ditangani WebView bawaan
    // lewat onShowFileChooser di MainActivity), file.js cuma perlu FileReader.
    // method ini cuma buat nyimpen base64 (yg udah dikompres di js) ke storage
    // internal app pas user beneran nyimpen hasil scan ke histori.

    function persistImage(base64Jpeg) {
        if (!hasNative()) return '';
        return window.NativeBridge.saveImageFile(base64Jpeg);
    }

    // ---------- ANALISA AI ----------

    var pendingAnalyzeCallback = null;

    function analyzeFood(base64Image, foodNameHint, onSuccess, onError) {
        if (!hasNative()) { onError('Fitur analisa cuma jalan di aplikasi android'); return; }
        // udah ada request yg masih nunggu jawaban -> jangan timpa callback-nya,
        // drpd request pertama jadi ke-orphan (gak pernah dipanggil balik)
        if (pendingAnalyzeCallback !== null) {
            onError('Masih ada analisa yang sedang berjalan, tunggu sebentar ya');
            return;
        }
        pendingAnalyzeCallback = { success: onSuccess, error: onError };
        window.NativeBridge.analyzeFood(base64Image, foodNameHint || '');
    }

    // dipanggil android (WebAppInterface) lewat evaluateJavascript setelah
    // AiProviderManager selesai muterin semua apikey aktif
    window.onAnalyzeSuccess = function (rawJson, usedProvider) {
        if (pendingAnalyzeCallback && pendingAnalyzeCallback.success) {
            pendingAnalyzeCallback.success(rawJson, usedProvider);
        }
        pendingAnalyzeCallback = null;
    };

    window.onAnalyzeError = function (message) {
        if (pendingAnalyzeCallback && pendingAnalyzeCallback.error) {
            pendingAnalyzeCallback.error(message);
        }
        pendingAnalyzeCallback = null;
    };

    return {
        hasNative: hasNative,
        getApiKeys: getApiKeys,
        addApiKey: addApiKey,
        deleteApiKey: deleteApiKey,
        setApiKeyActive: setApiKeyActive,
        getApiKeyPlain: getApiKeyPlain,
        updateApiKeyFull: updateApiKeyFull,
        getScannedFoods: getScannedFoods,
        getScannedFoodDetail: getScannedFoodDetail,
        saveScannedFood: saveScannedFood,
        deleteScannedFood: deleteScannedFood,
        openCamera: openCamera,
        persistImage: persistImage,
        analyzeFood: analyzeFood
    };
})();
