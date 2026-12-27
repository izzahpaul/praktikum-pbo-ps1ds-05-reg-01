(() => {
  const csrfToken = document.querySelector('meta[name="_csrf"]')?.getAttribute('content') || '';
  const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.getAttribute('content') || 'X-CSRF-TOKEN';

  function formatRupiah(amount) {
    const num = Number(amount || 0);
    return 'Rp ' + num.toLocaleString('id-ID', { maximumFractionDigits: 0 });
  }

  function toast(message, type = 'success') {
    const host = document.getElementById('toastContainer');
    if (!host) return;
    const el = document.createElement('div');
    el.className = `toast toast--${type === 'error' ? 'error' : 'success'}`;
    el.setAttribute('role', 'status');
    el.textContent = message;
    host.appendChild(el);
    setTimeout(() => {
      el.remove();
    }, 4000);
  }

  async function fetchJson(url, options = {}) {
    const headers = new Headers(options.headers || {});
    if (!headers.has('Content-Type') && options.body && typeof options.body === 'string') {
      headers.set('Content-Type', 'application/json');
    }
    if (csrfToken && options.method && options.method.toUpperCase() !== 'GET') {
      headers.set(csrfHeader, csrfToken);
    }

    const res = await fetch(url, { ...options, headers });
    if (res.status === 204) {
      return null;
    }
    const text = await res.text();
    let data = null;
    try {
      data = text ? JSON.parse(text) : null;
    } catch {
      data = null;
    }
    if (!res.ok) {
      const msg = (data && data.message) ? data.message : `Permintaan gagal (${res.status})`;
      throw new Error(msg);
    }
    return data;
  }

  const storage = {
    get(key, fallback = null) {
      try {
        const raw = window.localStorage.getItem(key);
        return raw ? JSON.parse(raw) : fallback;
      } catch {
        return fallback;
      }
    },
    set(key, value) {
      try {
        window.localStorage.setItem(key, JSON.stringify(value));
      } catch {
        // Abaikan jika penyimpanan lokal dibatasi browser
      }
    },
    remove(key) {
      try {
        window.localStorage.removeItem(key);
      } catch {
        // Abaikan
      }
    }
  };

  function openModal(id) {
    const el = document.getElementById(id);
    if (el) {
      previousFocus = document.activeElement;
      el.classList.add('is-open');
    }
  }

  let previousFocus = null;

  function closeModal(id) {
    const el = document.getElementById(id);
    if (el) {
      el.classList.remove('is-open');
      if (previousFocus instanceof HTMLElement) previousFocus.focus();
      previousFocus = null;
    }
  }

  function closeAllModals() {
    document.querySelectorAll('.modal-backdrop.is-open').forEach((m) => m.classList.remove('is-open'));
    if (previousFocus instanceof HTMLElement) previousFocus.focus();
    previousFocus = null;
  }

  function updateClock() {
    const el = document.getElementById('topbarClock');
    if (!el) return;
    const now = new Date();
    const datePart = now.toLocaleDateString('id-ID', {
      weekday: 'short',
      day: '2-digit',
      month: 'short',
      year: 'numeric'
    });
    const timePart = now.toLocaleTimeString('id-ID', {
      hour: '2-digit',
      minute: '2-digit',
      hour12: false
    });
    el.textContent = `${datePart} · ${timePart}`;
  }

  document.addEventListener('keydown', (e) => {
    const tag = document.activeElement?.tagName;
    const typing = tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT' || document.activeElement?.isContentEditable;

    if (e.key === 'Escape') {
      closeAllModals();
      return;
    }
    const openDialog = document.querySelector('.modal-backdrop.is-open .modal');
    if (e.key === 'Tab' && openDialog) {
      const focusable = [...openDialog.querySelectorAll('a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])')]
        .filter((element) => element.offsetParent !== null);
      if (!focusable.length) return;
      const first = focusable[0];
      const last = focusable[focusable.length - 1];
      if (!openDialog.contains(document.activeElement)) {
        e.preventDefault();
        (e.shiftKey ? last : first).focus();
      } else if (e.shiftKey && document.activeElement === first) {
        e.preventDefault();
        last.focus();
      } else if (!e.shiftKey && document.activeElement === last) {
        e.preventDefault();
        first.focus();
      }
      return;
    }
    if (typing) return;

    if (e.key === '/') {
      const search = document.getElementById('globalSearchInput');
      if (search) {
        e.preventDefault();
        search.focus();
      }
    } else if (e.key === 'n' || e.key === 'N') {
      window.location.href = '/bookings/new';
    }
  });

  document.addEventListener('click', (e) => {
    const target = e.target instanceof Element ? e.target : null;
    if (!target) return;
    const openTarget = target.closest('[data-open-modal]');
    if (openTarget) {
      const modalId = openTarget.getAttribute('data-open-modal');
      openModal(modalId);
      const dialog = document.getElementById(modalId)?.querySelector('.modal');
      dialog?.querySelector('input:not([type="hidden"]), select, textarea, button:not([data-close-modal])')?.focus();
    }
    const closeTarget = target.closest('[data-close-modal]');
    if (closeTarget) {
      closeModal(closeTarget.getAttribute('data-close-modal'));
    }
    if (target.classList.contains('modal-backdrop')) {
      target.classList.remove('is-open');
    }
  });

  updateClock();
  setInterval(updateClock, 30000);

  window.SakuraApp = {
    formatRupiah,
    toast,
    fetchJson,
    storage,
    openModal,
    closeModal
  };
})();
