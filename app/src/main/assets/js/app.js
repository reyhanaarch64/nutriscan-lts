// tanggung jawab file ini: jadi entry point. urus perpindahan screen (scan/explore/result)
// dan hal2 global kayak dark mode. logic detail tiap screen ada di file masing2.

var App = (function () {

    var currentScreen = 'scan';

    function showScreen(name) {
        currentScreen = name;
        document.getElementById('scanScreen').classList.toggle('hidden', name !== 'scan');
        document.getElementById('exploreScreen').classList.toggle('hidden', name !== 'explore');
        document.getElementById('resultScreen').classList.toggle('active', name === 'result');

        document.getElementById('navScan').classList.toggle('active', name === 'scan');
        document.getElementById('navExplore').classList.toggle('active', name === 'explore');

        if (name === 'explore') {
            ExploreScreen.render();
        }
    }

    function backFromResult() {
        showScreen(currentScreen === 'result' ? 'scan' : currentScreen);
    }

    function toggleDarkMode(checked) {
        document.body.classList.toggle('dark-mode', checked);
        localStorage.setItem('dark_mode', checked ? '1' : '0');
    }

    function init() {
        ScanScreen.init();

        document.getElementById('navScan').addEventListener('click', function () { showScreen('scan'); });
        document.getElementById('navExplore').addEventListener('click', function () { showScreen('explore'); });
        document.getElementById('resultBackBtn').addEventListener('click', backFromResult);
        document.getElementById('saveResultBtn').addEventListener('click', function () {
            ResultScreen.saveCurrentResult();
        });

        document.getElementById('settingsIcon').addEventListener('click', function () {
            AppModal.open('settingsModal');
        });
        document.getElementById('closeSettingsModal').addEventListener('click', function () {
            AppModal.close('settingsModal');
        });

        document.getElementById('darkModeSwitch').addEventListener('change', function (e) {
            toggleDarkMode(e.target.checked);
        });

        document.getElementById('manageApiKeyBtn').addEventListener('click', function () {
            AppModal.close('settingsModal');
            ApiKeysScreen.openManageModal();
        });
        document.getElementById('closeApiKeyManageModal').addEventListener('click', function () {
            AppModal.close('apiKeyManageModal');
        });
        document.getElementById('addApiKeyBtn').addEventListener('click', function () {
            ApiKeysScreen.openAddModal();
        });
        document.getElementById('closeApiKeyAddModal').addEventListener('click', function () {
            AppModal.close('apiKeyAddModal');
        });
        document.getElementById('saveApiKeyBtn').addEventListener('click', function () {
            ApiKeysScreen.saveNewKey();
        });

        var savedDarkMode = localStorage.getItem('dark_mode') === '1';
        document.getElementById('darkModeSwitch').checked = savedDarkMode;
        toggleDarkMode(savedDarkMode);

        showScreen('scan');
    }

    return { showScreen: showScreen, init: init };
})();

document.addEventListener('DOMContentLoaded', function () {
    App.init();
});
