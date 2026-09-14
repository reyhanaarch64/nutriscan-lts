// tanggung jawab file ini: nge-render screen hasil dari data json (baik yg baru
// datang dari ai maupun yg dibuka ulang dari histori tersimpan)

var ResultScreen = (function () {

    var currentRawResult = null;
    var currentImageSrc = null;
    var currentIsSaved = false;

    // dipanggil setelah scan.js dapet hasil baru dari ai (belum tersimpan ke db)
    function showFromScan(parsedResult, imageSrc) {
        currentRawResult = parsedResult;
        currentImageSrc = imageSrc;
        currentIsSaved = false;
        render();
        document.getElementById('saveResultBtn').style.display = 'flex';
    }

    // dipanggil dari explore.js, buka ulang hasil yg udah ada di sqlite
    function showFromSaved(resultJson, imageSrc) {
        currentRawResult = typeof resultJson === 'string' ? JSON.parse(resultJson) : resultJson;
        currentImageSrc = imageSrc;
        currentIsSaved = true;
        render();
        document.getElementById('saveResultBtn').style.display = 'none';
    }

    function saveCurrentResult() {
        if (!currentRawResult || currentIsSaved) return;
        var items = currentRawResult.items || [];
        var mainName = items.length > 0 ? items[0].food.name : 'Makanan';
        if (items.length > 1) mainName += ' + ' + (items.length - 1) + ' lainnya';

        var totalCal = 0;
        for (var i = 0; i < items.length; i++) {
            totalCal += (items[i].nutrition && items[i].nutrition.per_serving ? items[i].nutrition.per_serving.calories : 0) || 0;
        }

        // currentImageSrc bisa berupa dataURL (hasil scan baru) atau file:// (kalau
        // lagi buka ulang dari histori, harusnya udah tersimpan & gak masuk sini)
        var localImagePath = '';
        if (currentImageSrc) {
            if (currentImageSrc.indexOf('file://') === 0) {
                localImagePath = currentImageSrc.replace('file://', '');
            } else if (currentImageSrc.indexOf('data:') === 0) {
                var base64 = currentImageSrc.split(',')[1];
                localImagePath = Bridge.persistImage(base64) || '';
            }
        }

        Bridge.saveScannedFood(mainName, localImagePath, JSON.stringify(currentRawResult), totalCal);
        currentIsSaved = true;
        document.getElementById('saveResultBtn').style.display = 'none';
        AppModal.toast('Tersimpan ke histori');
    }

    function render() {
        var container = document.getElementById('resultContent');
        container.innerHTML = '';

        if (currentImageSrc) {
            var preview = document.createElement('div');
            preview.className = 'food-preview';
            preview.innerHTML = '<img src="' + currentImageSrc + '" />' +
                '<div class="food-info"><h2>Hasil Identifikasi</h2><p>' +
                ((currentRawResult.items || []).length) + ' item makanan terdeteksi</p></div>';
            container.appendChild(preview);
        }

        var items = currentRawResult.items || [];
        for (var i = 0; i < items.length; i++) {
            if (items.length > 1) {
                var divider = document.createElement('div');
                divider.className = 'item-divider';
                divider.innerHTML = '<span class="num">' + (i + 1) + '</span><span>' + escapeHtml(items[i].food.name || 'Item') + '</span><span class="line"></span>';
                container.appendChild(divider);
            }
            container.appendChild(buildItemBlock(items[i], i));
        }

        var toggleRaw = document.createElement('div');
        toggleRaw.className = 'toggle-raw';
        toggleRaw.textContent = 'Lihat data JSON mentah';
        toggleRaw.addEventListener('click', function () {
            var rawEl = document.getElementById('rawJsonBlock');
            rawEl.classList.toggle('show');
        });
        container.appendChild(toggleRaw);

        var rawBlock = document.createElement('div');
        rawBlock.className = 'raw-json';
        rawBlock.id = 'rawJsonBlock';
        rawBlock.textContent = JSON.stringify(currentRawResult, null, 2);
        container.appendChild(rawBlock);
    }

    function buildItemBlock(item, index) {
        var wrap = document.createElement('div');

        var food = item.food || {};
        var nutrition = item.nutrition || {};
        var perServing = nutrition.per_serving || {};
        var perHundred = nutrition.per_100g || {};

        wrap.innerHTML =
            infoCardHtml(food) +
            servingToggleHtml(index) +
            summaryHtml(index, perServing, perHundred) +
            nutritionTableHtml(index, perServing, perHundred) +
            vitaminsHtml(item.vitamins) +
            mineralsHtml(item.minerals) +
            compositionHtml(item.composition) +
            healthScoreHtml(item) +
            dietaryHtml(item.dietary) +
            allergensHtml(item.allergens) +
            recommendationsHtml(item.recommendations);

        return wrap;
    }

    function infoCardHtml(food) {
        return '<div class="section-card">' +
            '<div class="section-title"><i class="fas fa-utensils"></i>' + escapeHtml(food.name || '-') + '</div>' +
            '<p style="color:var(--text-secondary);font-size:14px;line-height:1.5;">' + escapeHtml(food.description || '') + '</p>' +
            '</div>';
    }

    function servingToggleHtml(index) {
        return '<div class="serving-toggle">' +
            '<div class="serving-btn active" onclick="ResultScreen.switchServing(' + index + ',\'serving\', this)">Per Saji</div>' +
            '<div class="serving-btn" onclick="ResultScreen.switchServing(' + index + ',\'100g\', this)">Per 100g</div>' +
            '</div>';
    }

    function summaryHtml(index, perServing, perHundred) {
        var d = perServing;
        return '<div class="nutrition-summary" id="summaryBlock-' + index + '" data-serving=\'' + escAttr(JSON.stringify(perServing)) + '\' data-hundred=\'' + escAttr(JSON.stringify(perHundred)) + '\'>' +
            '<div class="section-title" style="color:white;"><i class="fas fa-fire" style="color:white;"></i>Ringkasan Gizi</div>' +
            '<div class="summary-grid">' +
            summaryItemHtml('fa-fire', d.calories, 'kkal') +
            summaryItemHtml('fa-drumstick-bite', d.protein, 'g protein') +
            summaryItemHtml('fa-tint', d.fat, 'g lemak') +
            summaryItemHtml('fa-bread-slice', d.carbs, 'g karbo') +
            '</div></div>';
    }

    function summaryItemHtml(icon, value, label) {
        return '<div class="summary-item"><i class="fas ' + icon + '"></i><div class="value">' + (value != null ? value : 0) + '</div><div class="label">' + label + '</div></div>';
    }

    function nutritionTableHtml(index, perServing, perHundred) {
        var d = perServing;
        return '<div class="section-card">' +
            '<div class="section-title"><i class="fas fa-list"></i>Detail Nutrisi (' + escapeHtml(perServing.size || 'per saji') + ')</div>' +
            '<table class="nutrition-table" id="nutriTable-' + index + '">' +
            row('Kalori', (d.calories || 0) + ' kkal') +
            row('Protein', (d.protein || 0) + ' g') +
            row('Lemak', (d.fat || 0) + ' g') +
            row('Karbohidrat', (d.carbs || 0) + ' g') +
            row('Serat', (perHundred.fiber || 0) + ' g') +
            row('Gula', (perHundred.sugar || 0) + ' g') +
            row('Sodium', (perHundred.sodium || 0) + ' mg') +
            '</table></div>';
    }

    function row(label, value) {
        return '<tr><td>' + escapeHtml(label) + '</td><td>' + escapeHtml(String(value)) + '</td></tr>';
    }

    function vitaminsHtml(vitamins) {
        vitamins = vitamins || [];
        var html = '<div class="section-card"><div class="section-title"><i class="fas fa-capsules"></i>Vitamin</div>';
        for (var i = 0; i < vitamins.length; i++) {
            var v = vitamins[i];
            var pct = Math.min(100, v.percentage || 0);
            html += '<div class="vitamin-item">' +
                '<div class="vitamin-header"><span>' + escapeHtml(v.name) + '</span><span>' + v.amount + ' ' + escapeHtml(v.unit || '') + '</span></div>' +
                '<div class="progress-bar"><div class="progress-fill" style="width:' + pct + '%"></div></div>' +
                '</div>';
        }
        html += '</div>';
        return html;
    }

    function mineralsHtml(minerals) {
        minerals = minerals || [];
        var html = '<div class="section-card"><div class="section-title"><i class="fas fa-atom"></i>Mineral</div><div class="mineral-grid">';
        for (var i = 0; i < minerals.length; i++) {
            var m = minerals[i];
            html += '<div class="mineral-item"><div class="name">' + escapeHtml(m.name) + '</div><div class="amount">' + m.amount + ' ' + escapeHtml(m.unit || '') + '</div></div>';
        }
        html += '</div></div>';
        return html;
    }

    function compositionHtml(composition) {
        composition = composition || [];
        var html = '<div class="section-card"><div class="section-title"><i class="fas fa-mortar-pestle"></i>Komposisi Umum</div><div class="composition-chips">';
        for (var i = 0; i < composition.length; i++) {
            html += '<span class="chip">' + escapeHtml(composition[i]) + '</span>';
        }
        html += '</div></div>';
        return html;
    }

    function healthScoreHtml(item) {
        var score = item.health_score || 0;
        var color = score >= 70 ? '#10b981' : (score >= 40 ? '#f59e0b' : '#ef4444');
        return '<div class="section-card">' +
            '<div class="section-title"><i class="fas fa-heartbeat"></i>Skor Kesehatan</div>' +
            '<div class="health-score">' +
            '<div class="score-circle" style="background:' + color + '">' + score + '<span>/100</span></div>' +
            '<div class="score-info"><div class="category">' + escapeHtml(item.health_category || '-') + '</div>' +
            '<div class="notes">' + escapeHtml(item.suggestion || '') + '</div></div>' +
            '</div></div>';
    }

    function dietaryHtml(dietary) {
        dietary = dietary || {};
        var labels = { vegetarian: 'Vegetarian', vegan: 'Vegan', halal: 'Halal', gluten_free: 'Bebas Gluten' };
        var html = '<div class="section-card"><div class="section-title"><i class="fas fa-leaf"></i>Info Diet</div>';
        for (var key in labels) {
            if (!labels.hasOwnProperty(key)) continue;
            var val = !!dietary[key];
            html += '<span class="dietary-badge ' + val + '"><i class="fas fa-' + (val ? 'check' : 'times') + '"></i>' + labels[key] + '</span>';
        }
        html += '</div>';
        return html;
    }

    function allergensHtml(allergens) {
        allergens = allergens || [];
        if (allergens.length === 0) return '';
        var html = '<div class="section-card"><div class="section-title"><i class="fas fa-exclamation-triangle"></i>Alergen</div><div class="allergen-tags">';
        for (var i = 0; i < allergens.length; i++) {
            html += '<span class="allergen-tag">' + escapeHtml(allergens[i]) + '</span>';
        }
        html += '</div></div>';
        return html;
    }

    function recommendationsHtml(recommendations) {
        recommendations = recommendations || [];
        if (recommendations.length === 0) return '';
        var html = '<div class="section-card"><div class="section-title"><i class="fas fa-thumbs-up"></i>Rekomendasi Serupa</div>';
        for (var i = 0; i < recommendations.length; i++) {
            var r = recommendations[i];
            html += '<div class="recommend-item">' +
                '<div class="recommend-icon"><i class="fas fa-utensils"></i></div>' +
                '<div class="recommend-info"><div class="recommend-name">' + escapeHtml(r.name) + '</div>' +
                '<div class="recommend-reason">' + escapeHtml(r.reason || '') + '</div></div>' +
                '<div class="recommend-cal">' + (r.calories || 0) + ' kkal</div>' +
                '</div>';
        }
        html += '</div>';
        return html;
    }

    // toggle per-saji vs per-100g, dilakuin per index item (bukan global)
    function switchServing(index, mode, btnEl) {
        var siblings = btnEl.parentNode.children;
        for (var i = 0; i < siblings.length; i++) siblings[i].classList.remove('active');
        btnEl.classList.add('active');

        var summaryBlock = document.getElementById('summaryBlock-' + index);
        if (!summaryBlock) return;
        var perServing = JSON.parse(summaryBlock.getAttribute('data-serving'));
        var perHundred = JSON.parse(summaryBlock.getAttribute('data-hundred'));
        var active = mode === '100g' ? perHundred : perServing;

        var grid = summaryBlock.querySelector('.summary-grid');
        grid.innerHTML =
            summaryItemHtml('fa-fire', active.calories, 'kkal') +
            summaryItemHtml('fa-drumstick-bite', active.protein, 'g protein') +
            summaryItemHtml('fa-tint', active.fat, 'g lemak') +
            summaryItemHtml('fa-bread-slice', active.carbs, 'g karbo');
    }

    function escapeHtml(str) {
        if (str == null) return '';
        return String(str).replace(/[&<>"']/g, function (c) {
            return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
        });
    }

    function escAttr(str) {
        return String(str).replace(/'/g, '&#39;');
    }

    return {
        showFromScan: showFromScan,
        showFromSaved: showFromSaved,
        saveCurrentResult: saveCurrentResult,
        switchServing: switchServing
    };
})();
