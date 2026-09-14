// pengganti alert()/confirm()/prompt() bawaan browser. semua popup di app ini
// wajib lewat sini atau lewat modal id="..." yg udah ada di index.html.

var AppModal = (function () {

    function open(modalId) {
        var el = document.getElementById(modalId);
        if (el) el.classList.add('active');
    }

    function close(modalId) {
        var el = document.getElementById(modalId);
        if (el) el.classList.remove('active');
    }

    // modal konfirmasi generik (dipakai buat ganti confirm())
    // options: { title, message, confirmText, cancelText, danger, onConfirm }
    function confirmModal(options) {
        var el = document.getElementById('confirmModal');
        document.getElementById('confirmModalTitle').textContent = options.title || 'Konfirmasi';
        document.getElementById('confirmModalMessage').textContent = options.message || '';

        var btnConfirm = document.getElementById('confirmModalBtn');
        btnConfirm.textContent = options.confirmText || 'Ya, lanjutkan';
        btnConfirm.className = options.danger ? 'btn-save' : 'btn-save';
        btnConfirm.style.background = options.danger ? '#ef4444' : '';

        var btnCancel = document.getElementById('confirmModalCancelBtn');
        btnCancel.textContent = options.cancelText || 'Batal';

        var newBtnConfirm = btnConfirm.cloneNode(true);
        btnConfirm.parentNode.replaceChild(newBtnConfirm, btnConfirm);
        newBtnConfirm.addEventListener('click', function () {
            close('confirmModal');
            if (typeof options.onConfirm === 'function') options.onConfirm();
        });

        var newBtnCancel = btnCancel.cloneNode(true);
        btnCancel.parentNode.replaceChild(newBtnCancel, btnCancel);
        newBtnCancel.addEventListener('click', function () {
            close('confirmModal');
        });

        open('confirmModal');
    }

    // toast singkat pengganti alert() buat notifikasi sekilas
    function toast(message, type) {
        var container = document.getElementById('toastContainer');
        if (!container) return;
        var toastEl = document.createElement('div');
        toastEl.textContent = message;
        toastEl.style.cssText = 'background:' + (type === 'error' ? '#ef4444' : '#10b981') +
            ';color:#fff;padding:12px 18px;border-radius:14px;margin-top:8px;font-size:14px;' +
            'box-shadow:0 4px 12px rgba(0,0,0,0.15);max-width:320px;';
        container.appendChild(toastEl);
        setTimeout(function () {
            toastEl.style.opacity = '0';
            setTimeout(function () { toastEl.remove(); }, 300);
        }, 2500);
    }

    return { open: open, close: close, confirm: confirmModal, toast: toast };
})();
