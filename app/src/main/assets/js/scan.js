// tanggung jawab file ini: screen utama (upload_screen) - ambil gambar, dari
// 2 jalur beda:
// - KAMERA: native intent (Bridge.openCamera), balikannya PATH file lokal
// - GALERI: <input type="file"> biasa, ditangani onShowFileChooser bawaan webview
// dua-duanya berujung ke kompresi gambar yg sama (canvas, resize+jpeg) biar
// hemat memori/kuota (device target spek rendah)

var ScanScreen = (function () {

    var MAX_DIMENSION = 1280;
    var JPEG_QUALITY = 0.8;

    var currentBase64 = null; // tanpa prefix data:...
    var currentImageSrc = null; // dataURL, buat ditampilin di <img>
    var isIdentifying = false; // guard tambahan biar spam-tap tombol identifikasi gak numpuk request

    function init() {
        document.getElementById('uploadArea').addEventListener('click', function (e) {
            if (e.target.closest('.upload-source-buttons')) return;
            document.getElementById('fileInputGallery').click();
        });

        document.getElementById('fileInputGallery').addEventListener('change', function (e) {
            if (e.target.files && e.target.files[0]) handleFileFromInput(e.target.files[0]);
        });

        document.getElementById('btnCamera').addEventListener('click', function (e) {
            e.stopPropagation();
            Bridge.openCamera(handleCameraPath, function (message) {
                AppModal.toast(message, 'error');
            });
        });

        document.getElementById('btnGallery').addEventListener('click', function (e) {
            e.stopPropagation();
            document.getElementById('fileInputGallery').click();
        });

        document.getElementById('removeImageBtn').addEventListener('click', function (e) {
            e.stopPropagation();
            clearImage();
        });

        document.getElementById('btnIdentify').addEventListener('click', identify);
    }

    // jalur galeri: dapet File object dari input, baca via FileReader dulu
    function handleFileFromInput(file) {
        var reader = new FileReader();
        reader.onload = function (e) {
            loadImageAndCompress(e.target.result);
        };
        reader.onerror = function () {
            AppModal.toast('Gagal membaca file', 'error');
        };
        reader.readAsDataURL(file);
    }

    // jalur kamera: dapet PATH file lokal dari native, load langsung lewat file://
    function handleCameraPath(path) {
        loadImageAndCompress('file://' + path);
    }

    function loadImageAndCompress(src) {
        var img = new Image();
        img.onload = function () {
            var compressed = compressImage(img);
            currentImageSrc = compressed;
            currentBase64 = compressed.split(',')[1];
            showPreview(compressed);
        };
        img.onerror = function () {
            AppModal.toast('Gagal membaca gambar', 'error');
        };
        img.src = src;
    }

    function compressImage(img) {
        var width = img.naturalWidth || img.width;
        var height = img.naturalHeight || img.height;

        if (width > MAX_DIMENSION || height > MAX_DIMENSION) {
            if (width >= height) {
                height = Math.round(height * (MAX_DIMENSION / width));
                width = MAX_DIMENSION;
            } else {
                width = Math.round(width * (MAX_DIMENSION / height));
                height = MAX_DIMENSION;
            }
        }

        var canvas = document.createElement('canvas');
        canvas.width = width;
        canvas.height = height;
        var ctx = canvas.getContext('2d');
        ctx.drawImage(img, 0, 0, width, height);
        return canvas.toDataURL('image/jpeg', JPEG_QUALITY);
    }

    function showPreview(src) {
        document.getElementById('previewImage').src = src;
        document.getElementById('previewContainer').style.display = 'inline-block';
        document.getElementById('uploadPrompt').style.display = 'none';
    }

    function clearImage() {
        currentBase64 = null;
        currentImageSrc = null;
        document.getElementById('previewContainer').style.display = 'none';
        document.getElementById('uploadPrompt').style.display = 'block';
        document.getElementById('fileInputGallery').value = '';
    }

    function identify() {
        // guard: kalau masih ada request yg lagi jalan, abaikan pencetan berikutnya
        if (isIdentifying) return;

        var hint = document.getElementById('manualFoodName').value.trim();

        if (!currentBase64 && hint.length === 0) {
            AppModal.toast('Upload foto atau isi nama makanan dulu ya', 'error');
            return;
        }
        if (!currentBase64) {
            AppModal.toast('Mode tanpa foto belum didukung, upload/ambil foto makanannya ya', 'error');
            return;
        }

        setLoading(true);
        // 1x panggilan ini yg didalemnya AiProviderManager (sisi native) otomatis
        // muter ke apikey aktif lain kalau salah satu kena limit - jadi cukup
        // sekali pencet, gak perlu diulang manual dari sini
        Bridge.analyzeFood(currentBase64, hint, function (rawJson, usedProvider) {
            setLoading(false);
            var parsed;
            try {
                parsed = JSON.parse(rawJson);
            } catch (e) {
                AppModal.toast('Respon AI (' + usedProvider + ') gagal dibaca sebagai JSON', 'error');
                return;
            }
            ResultScreen.showFromScan(parsed, currentImageSrc);
            App.showScreen('result');
        }, function (errorMessage) {
            setLoading(false);
            AppModal.toast(errorMessage, 'error');
        });
    }

    function setLoading(isLoading) {
        isIdentifying = isLoading;
        var btn = document.getElementById('btnIdentify');
        btn.disabled = isLoading;
        btn.innerHTML = isLoading
            ? '<i class="fas fa-spinner fa-spin"></i> Menganalisa...'
            : '<i class="fas fa-search"></i> Identifikasi Makanan';
    }

    return { init: init, clearImage: clearImage };
})();
