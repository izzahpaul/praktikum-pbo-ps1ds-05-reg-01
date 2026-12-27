(() => {
  const app = window.SakuraApp;
  const form = document.getElementById('guestEditForm');
  if (!app || !form) return;

  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    const errorEl = form.querySelector('[data-form-error]');
    errorEl.textContent = '';
    const payload = Object.fromEntries(new FormData(form).entries());
    try {
      await app.fetchJson(`/api/customers/${form.dataset.customerId}`, {
        method: 'PUT',
        body: JSON.stringify(payload)
      });
      window.location.reload();
    } catch (error) {
      errorEl.textContent = error.message;
    }
  });

  document.getElementById('deleteGuest')?.addEventListener('click', async (event) => {
    const button = event.currentTarget;
    if (button.disabled || !window.confirm('Hapus profil tamu ini? Data reservasi yang sudah tercatat tidak ikut dihapus.')) return;
    button.disabled = true;
    try {
      await app.fetchJson(`/api/customers/${button.dataset.customerId}`, { method: 'DELETE' });
      window.location.href = '/guests';
    } catch (error) {
      button.disabled = false;
      app.toast(error.message, 'error');
    }
  });
})();
