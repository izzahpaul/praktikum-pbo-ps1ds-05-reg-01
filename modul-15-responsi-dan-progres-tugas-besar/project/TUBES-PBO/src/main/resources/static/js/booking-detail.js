(() => {
  const app = window.SakuraApp;
  if (!app) return;

  document.querySelectorAll('[data-booking-action]').forEach((button) => {
    button.addEventListener('click', async () => {
      const action = button.dataset.bookingAction;
      const code = document.getElementById('paymentForm')?.dataset.bookingCode
        || document.getElementById('cancelForm')?.dataset.bookingCode;
      if (!code) return;
      let url = `/api/bookings/${encodeURIComponent(code)}/${action}`;
      if (action === 'check-out') {
        const remaining = Number(document.getElementById('paymentForm')?.dataset.remaining || 0);
        const message = remaining > 0
          ? `Masih ada sisa tagihan ${app.formatRupiah(remaining)}. Lanjut check-out dengan tagihan belum lunas?`
          : 'Proses check-out dan ubah status kamar menjadi perlu dibersihkan?';
        if (!window.confirm(message)) return;
        url += `?confirmUnpaid=${remaining > 0}`;
      } else if (action === 'check-in' && !window.confirm('Proses check-in untuk tamu ini?')) {
        return;
      }
      button.disabled = true;
      try {
        await app.fetchJson(url, { method: 'POST' });
        app.toast(action === 'check-in' ? 'Check-in berhasil.' : 'Check-out berhasil.');
        window.location.reload();
      } catch (error) {
        button.disabled = false;
        app.toast(error.message, 'error');
      }
    });
  });

  const cancelForm = document.getElementById('cancelForm');
  cancelForm?.addEventListener('submit', async (event) => {
    event.preventDefault();
    const errorEl = cancelForm.querySelector('[data-form-error]');
    errorEl.textContent = '';
    try {
      await app.fetchJson(`/api/bookings/${encodeURIComponent(cancelForm.dataset.bookingCode)}/cancel`, {
        method: 'POST',
        body: JSON.stringify({ reason: new FormData(cancelForm).get('reason') })
      });
      window.location.reload();
    } catch (error) {
      errorEl.textContent = error.message;
    }
  });

  const editForm = document.getElementById('editBookingForm');
  editForm?.addEventListener('submit', async (event) => {
    event.preventDefault();
    const values = new FormData(editForm);
    const errorEl = editForm.querySelector('[data-form-error]');
    errorEl.textContent = '';
    try {
      await app.fetchJson(`/api/bookings/${encodeURIComponent(editForm.dataset.bookingCode)}`, {
        method: 'PUT',
        body: JSON.stringify({
          roomId: Number(values.get('roomId')),
          customerId: Number(editForm.dataset.customerId),
          checkIn: values.get('checkIn'),
          checkOut: values.get('checkOut'),
          guests: Number(values.get('guests')),
          pricingStrategy: 'REGULAR',
          discountPercent: Number(values.get('discountPercent'))
        })
      });
      window.location.reload();
    } catch (error) {
      errorEl.textContent = error.message;
    }
  });

  if (editForm) {
    const preview = document.getElementById('editQuotePreview');
    let quoteRequestId = 0;
    async function updateEditQuote() {
      const requestId = ++quoteRequestId;
      const values = new FormData(editForm);
      const discountPercent = Number(values.get('discountPercent'));
      if (!values.get('roomId') || !values.get('checkIn') || !values.get('checkOut')
          || !Number.isFinite(discountPercent) || discountPercent < 0 || discountPercent > 100) {
        preview.textContent = 'Isi tanggal dan diskon 0–100% untuk melihat total.';
        return;
      }
      try {
        const quote = await app.fetchJson('/api/quote', {
          method: 'POST',
          body: JSON.stringify({
            roomId: Number(values.get('roomId')),
            checkIn: values.get('checkIn'),
            checkOut: values.get('checkOut'),
            pricingStrategy: 'REGULAR',
            discountPercent
          })
        });
        if (requestId === quoteRequestId) {
          preview.textContent = `Total terbaru (${quote.nights} malam): ${app.formatRupiah(quote.total)}`;
        }
      } catch (error) {
        if (requestId === quoteRequestId) preview.textContent = error.message;
      }
    }
    ['roomId', 'checkIn', 'checkOut', 'discountPercent'].forEach((name) => {
      editForm.elements[name].addEventListener('input', updateEditQuote);
      editForm.elements[name].addEventListener('change', updateEditQuote);
    });
    document.querySelector('[data-open-modal="editBookingModal"]')?.addEventListener('click', updateEditQuote);
  }

  const paymentForm = document.getElementById('paymentForm');
  if (paymentForm) {
    const methodSelect = paymentForm.elements.method;
    const cashGroup = paymentForm.querySelector('.cash-tendered');
    const changePreview = document.getElementById('cashChangePreview');
    const amountInput = paymentForm.elements.amount;
    const tenderedInput = paymentForm.elements.tenderedAmount;
    function updateCashField() {
      const isCash = methodSelect.value.toUpperCase() === 'CASH';
      cashGroup.hidden = !isCash;
      tenderedInput.required = isCash;
      if (!isCash) {
        tenderedInput.value = '';
        changePreview.textContent = '';
      } else {
        updateChangePreview();
      }
    }
    function updateChangePreview() {
      if (!tenderedInput.value || !amountInput.value) {
        changePreview.textContent = '';
        return;
      }
      const change = Number(tenderedInput.value) - Number(amountInput.value);
      changePreview.textContent = change >= 0 ? `Kembalian: ${app.formatRupiah(change)}` : 'Uang diterima kurang dari nominal pembayaran.';
    }
    methodSelect.addEventListener('change', updateCashField);
    amountInput.addEventListener('input', updateChangePreview);
    tenderedInput.addEventListener('input', updateChangePreview);
    updateCashField();
    paymentForm.addEventListener('submit', async (event) => {
      event.preventDefault();
      const values = new FormData(paymentForm);
      const errorEl = paymentForm.querySelector('[data-form-error]');
      errorEl.textContent = '';
      try {
        await app.fetchJson(`/api/bookings/${encodeURIComponent(paymentForm.dataset.bookingCode)}/payments`, {
          method: 'POST',
          body: JSON.stringify({
            amount: Number(values.get('amount')),
            tenderedAmount: values.get('tenderedAmount') ? Number(values.get('tenderedAmount')) : null,
            method: values.get('method')
          })
        });
        window.location.href = `/invoices/${encodeURIComponent(paymentForm.dataset.bookingCode)}`;
      } catch (error) {
        errorEl.textContent = error.message;
      }
    });
  }
})();
