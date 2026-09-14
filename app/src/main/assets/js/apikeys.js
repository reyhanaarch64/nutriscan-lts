// tanggung jawab file ini: render & urus modal "kelola api key" beserta
// sub-modal "tambah/edit api key" (support 3 provider, tiap provider bisa >1
// key, tiap key bisa diedit ulang apikey+model-nya, & bisa dicopy)

var ApiKeysScreen = (function () {

    var PROVIDERS = [
        { id: 'gemini', label: 'Gemini', icon: 'fa-star', defaultModel: 'gemini-1.5-flash-latest', recommended: true },
        { id: 'openai', label: 'OpenAI', icon: 'fa-brain', defaultModel: 'gpt-4o-mini' },
        { id: 'groq', label: 'Groq', icon: 'fa-bolt', defaultModel: 'llama-3.2-90b-vision-preview' }
    ];

    var selectedProvider = null;
    var editingKeyId = null; // null = mode tambah baru, angka = mode edit key itu

    function providerLabel(id) {
        for (var i = 0; i < PROVIDERS.length; i++) {
            if (PROVIDERS[i].id === id) return PROVIDERS[i].label;
        }
        return id;
    }

    function providerDefaultModel(id) {
        for (var i = 0; i < PROVIDERS.length; i++) {
            if (PROVIDERS[i].id === id) return PROVIDERS[i].defaultModel;
        }
        return '';
    }

    function openManageModal() {
        renderKeyList();
        AppModal.open('apiKeyManageModal');
    }

    function renderKeyList() {
        var keys = Bridge.getApiKeys();
        var listEl = document.getElementById('apiKeyList');
        listEl.innerHTML = '';

        if (keys.length === 0) {
            listEl.innerHTML = '<div class="empty-state"><i class="fas fa-key"></i>Belum ada API key. Tambah minimal 1 biar fitur scan AI bisa jalan.</div>';
            return;
        }

        for (var i = 0; i < keys.length; i++) {
            listEl.appendChild(buildKeyItemEl(keys[i]));
        }
    }

    function buildKeyItemEl(key) {
        var item = document.createElement('div');
        item.className = 'apikey-item';

        var badge = document.createElement('span');
        badge.className = 'provider-badge';
        badge.textContent = key.provider;

        var info = document.createElement('div');
        info.className = 'info';
        var maskedEl = document.createElement('div');
        maskedEl.className = 'masked-key';
        maskedEl.textContent = key.apiKeyMasked;
        var modelEl = document.createElement('div');
        modelEl.className = 'model-name';
        modelEl.textContent = key.modelName && key.modelName.length > 0 ? key.modelName : providerDefaultModel(key.provider) + ' (default)';
        info.appendChild(maskedEl);
        info.appendChild(modelEl);

        var actions = document.createElement('div');
        actions.className = 'actions';

        var switchLabel = document.createElement('label');
        switchLabel.className = 'switch';
        switchLabel.style.width = '40px';
        switchLabel.style.height = '20px';
        var switchInput = document.createElement('input');
        switchInput.type = 'checkbox';
        switchInput.checked = key.active;
        switchInput.addEventListener('change', function () {
            Bridge.setApiKeyActive(key.id, switchInput.checked);
            AppModal.toast(switchInput.checked ? 'API key diaktifkan' : 'API key dinonaktifkan');
        });
        var slider = document.createElement('span');
        slider.className = 'slider';
        switchLabel.appendChild(switchInput);
        switchLabel.appendChild(slider);

        var copyIcon = document.createElement('i');
        copyIcon.className = 'fas fa-copy';
        copyIcon.title = 'Copy API key';
        copyIcon.addEventListener('click', function () {
            copyKeyToClipboard(key.id);
        });

        var editIcon = document.createElement('i');
        editIcon.className = 'fas fa-pen';
        editIcon.title = 'Edit API key';
        editIcon.addEventListener('click', function () {
            openEditModal(key);
        });

        var deleteIcon = document.createElement('i');
        deleteIcon.className = 'fas fa-trash';
        deleteIcon.addEventListener('click', function () {
            AppModal.confirm({
                title: 'Hapus API Key?',
                message: 'Key ' + key.apiKeyMasked + ' (' + key.provider + ') akan dihapus permanen.',
                danger: true,
                confirmText: 'Hapus',
                onConfirm: function () {
                    Bridge.deleteApiKey(key.id);
                    renderKeyList();
                    AppModal.toast('API key dihapus');
                }
            });
        });

        actions.appendChild(switchLabel);
        actions.appendChild(copyIcon);
        actions.appendChild(editIcon);
        actions.appendChild(deleteIcon);

        item.appendChild(badge);
        item.appendChild(info);
        item.appendChild(actions);
        return item;
    }

    function copyKeyToClipboard(id) {
        var fullKey = Bridge.getApiKeyPlain(id);
        if (!fullKey) {
            AppModal.toast('Gagal mengambil API key', 'error');
            return;
        }

        var done = false;
        if (navigator.clipboard && navigator.clipboard.writeText) {
            try {
                navigator.clipboard.writeText(fullKey);
                done = true;
            } catch (e) {
                done = false;
            }
        }

        if (!done) {
            // fallback buat webview lama yg belum support navigator.clipboard
            var tempArea = document.createElement('textarea');
            tempArea.value = fullKey;
            tempArea.style.position = 'fixed';
            tempArea.style.opacity = '0';
            document.body.appendChild(tempArea);
            tempArea.focus();
            tempArea.select();
            try {
                document.execCommand('copy');
                done = true;
            } catch (e) {
                done = false;
            }
            document.body.removeChild(tempArea);
        }

        AppModal.toast(done ? 'API key disalin' : 'Gagal menyalin API key', done ? null : 'error');
    }

    function openAddModal() {
        editingKeyId = null;
        selectedProvider = null;
        document.getElementById('apiKeyAddModalTitle').textContent = 'Tambah API Key';
        document.getElementById('saveApiKeyBtn').textContent = 'Simpan API Key';
        document.getElementById('providerGridWrap').style.display = 'block';
        document.getElementById('editProviderLabelWrap').style.display = 'none';
        document.getElementById('addApiKeyInput').value = '';
        document.getElementById('addApiKeyModelInput').value = '';
        document.getElementById('addApiKeyModelInput').placeholder = 'kosongkan buat pakai default';
        renderProviderGrid();
        AppModal.open('apiKeyAddModal');
    }

    function openEditModal(key) {
        editingKeyId = key.id;
        selectedProvider = key.provider;
        document.getElementById('apiKeyAddModalTitle').textContent = 'Edit API Key';
        document.getElementById('saveApiKeyBtn').textContent = 'Simpan Perubahan';
        document.getElementById('providerGridWrap').style.display = 'none';
        document.getElementById('editProviderLabelWrap').style.display = 'block';
        document.getElementById('editProviderLabel').textContent = key.provider;

        var fullKey = Bridge.getApiKeyPlain(key.id);
        document.getElementById('addApiKeyInput').value = fullKey || '';
        document.getElementById('addApiKeyModelInput').value = key.modelName || '';
        document.getElementById('addApiKeyModelInput').placeholder = 'default: ' + providerDefaultModel(key.provider);

        AppModal.open('apiKeyAddModal');
    }

    function renderProviderGrid() {
        var grid = document.getElementById('providerGrid');
        grid.innerHTML = '';
        for (var i = 0; i < PROVIDERS.length; i++) {
            (function (p) {
                var opt = document.createElement('div');
                opt.className = 'provider-option' + (selectedProvider === p.id ? ' selected' : '');
                opt.innerHTML = '<i class="fas ' + p.icon + '"></i>' + p.label
                    + (p.recommended ? '<span class="provider-recommended-badge">Direkomendasikan</span>' : '');
                opt.addEventListener('click', function () {
                    selectedProvider = p.id;
                    document.getElementById('addApiKeyModelInput').placeholder = 'default: ' + p.defaultModel;
                    renderProviderGrid();
                });
                grid.appendChild(opt);
            })(PROVIDERS[i]);
        }
    }

    function saveNewKey() {
        var apiKey = document.getElementById('addApiKeyInput').value.trim();
        var modelName = document.getElementById('addApiKeyModelInput').value.trim();

        if (apiKey.length === 0) {
            AppModal.toast('API key belum diisi', 'error');
            return;
        }

        if (editingKeyId !== null) {
            var ok = Bridge.updateApiKeyFull(editingKeyId, apiKey, modelName);
            if (ok) {
                AppModal.toast('API key diperbarui');
                AppModal.close('apiKeyAddModal');
                renderKeyList();
            } else {
                AppModal.toast('Gagal memperbarui API key', 'error');
            }
            return;
        }

        if (!selectedProvider) {
            AppModal.toast('Pilih provider dulu ya', 'error');
            return;
        }

        var newId = Bridge.addApiKey(selectedProvider, apiKey, modelName);
        if (newId >= 0) {
            AppModal.toast(providerLabel(selectedProvider) + ' berhasil ditambahkan');
            AppModal.close('apiKeyAddModal');
            renderKeyList();
        } else {
            AppModal.toast('Gagal menyimpan API key', 'error');
        }
    }

    return {
        openManageModal: openManageModal,
        openAddModal: openAddModal,
        saveNewKey: saveNewKey
    };
})();
