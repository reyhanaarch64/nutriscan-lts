// tanggung jawab file ini: render tab "explore" (daftar histori dari
// scanned_foods di sqlite) dan buka detail salah satu item pake ResultScreen

var ExploreScreen = (function () {

    function render() {
        var foods = Bridge.getScannedFoods();
        var listEl = document.getElementById('exploreList');
        listEl.innerHTML = '';

        if (foods.length === 0) {
            listEl.innerHTML = '<div class="empty-state"><i class="fas fa-box-open"></i>Belum ada makanan yang discan & disimpan.</div>';
            return;
        }

        for (var i = 0; i < foods.length; i++) {
            listEl.appendChild(buildItemEl(foods[i]));
        }
    }

    function buildItemEl(food) {
        var item = document.createElement('div');
        item.className = 'food-list-item';

        var icon = document.createElement('div');
        icon.className = 'food-list-icon';
        if (food.imagePath) {
            var img = document.createElement('img');
            img.src = 'file://' + food.imagePath;
            icon.appendChild(img);
        } else {
            icon.innerHTML = '<i class="fas fa-utensils"></i>';
        }

        var info = document.createElement('div');
        info.className = 'food-list-info';
        var nameEl = document.createElement('div');
        nameEl.className = 'food-list-name';
        nameEl.textContent = food.displayName || 'Makanan';
        var metaEl = document.createElement('div');
        metaEl.className = 'food-list-meta';
        metaEl.textContent = food.totalCalories + ' kkal · ' + formatDate(food.timestamp);
        info.appendChild(nameEl);
        info.appendChild(metaEl);

        var deleteIcon = document.createElement('i');
        deleteIcon.className = 'fas fa-trash food-list-delete';
        deleteIcon.addEventListener('click', function (e) {
            e.stopPropagation();
            AppModal.confirm({
                title: 'Hapus histori?',
                message: '"' + (food.displayName || 'Makanan') + '" akan dihapus dari penyimpanan.',
                danger: true,
                confirmText: 'Hapus',
                onConfirm: function () {
                    Bridge.deleteScannedFood(food.id);
                    render();
                    AppModal.toast('Histori dihapus');
                }
            });
        });

        item.appendChild(icon);
        item.appendChild(info);
        item.appendChild(deleteIcon);

        item.addEventListener('click', function () {
            openDetail(food.id);
        });

        return item;
    }

    function openDetail(id) {
        var detail = Bridge.getScannedFoodDetail(id);
        if (!detail || !detail.resultJson) {
            AppModal.toast('Data tidak ditemukan', 'error');
            return;
        }
        var imageSrc = detail.imagePath ? ('file://' + detail.imagePath) : null;
        ResultScreen.showFromSaved(detail.resultJson, imageSrc);
        App.showScreen('result');
    }

    function formatDate(timestampMs) {
        var d = new Date(timestampMs);
        var pad = function (n) { return n < 10 ? '0' + n : n; };
        return pad(d.getDate()) + '/' + pad(d.getMonth() + 1) + '/' + d.getFullYear() + ' ' + pad(d.getHours()) + ':' + pad(d.getMinutes());
    }

    return { render: render };
})();
