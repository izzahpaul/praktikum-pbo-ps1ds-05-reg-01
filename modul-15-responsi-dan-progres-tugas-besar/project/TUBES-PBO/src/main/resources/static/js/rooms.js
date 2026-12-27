(() => {
  const app = window.SakuraApp;
  const roomForm = document.getElementById('roomForm');
  if (!app || !roomForm) return;

  const roomModal = document.getElementById('roomModal');
  const modeTitle = document.getElementById('roomModalTitle');
  const typeInput = roomForm.elements.roomType;
  const suiteFields = document.querySelector('.suite-fields');
  const pricingSettingsForm = document.getElementById('pricingSettingsForm');

  pricingSettingsForm?.addEventListener('submit', async (event) => {
    event.preventDefault();
    const values = new FormData(pricingSettingsForm);
    const errorEl = pricingSettingsForm.querySelector('[data-settings-error]');
    errorEl.textContent = '';
    try {
      await app.fetchJson('/api/pricing-settings', {
        method: 'PUT',
        body: JSON.stringify({
          standardBasePrice: Number(values.get('standardBasePrice')),
          deluxeBasePrice: Number(values.get('deluxeBasePrice')),
          suiteBasePrice: Number(values.get('suiteBasePrice')),
          weekendIncreasePercent: Number(values.get('weekendIncreasePercent'))
        })
      });
      app.toast('Pengaturan tarif berhasil diperbarui.');
      window.location.reload();
    } catch (error) {
      errorEl.textContent = error.message;
    }
  });

  function setMode(mode, room = null) {
    roomForm.reset();
    roomForm.elements.roomId.value = room?.id || '';
    modeTitle.textContent = mode === 'edit' ? 'Ubah kamar' : 'Tambah kamar';
    typeInput.disabled = mode === 'edit';
    if (room) {
      typeInput.value = room.type;
      roomForm.elements.roomNumber.value = room.number;
      roomForm.elements.basePrice.value = room.price;
      roomForm.elements.capacity.value = room.capacity;
      roomForm.elements.jumlahRuang.value = room.rooms || '';
      roomForm.elements.aksesLounge.checked = room.lounge === 'true';
    }
    suiteFields.hidden = typeInput.value !== 'Suite';
    roomModal.classList.add('is-open');
    roomForm.elements.roomNumber.focus();
  }

  typeInput.addEventListener('change', () => {
    suiteFields.hidden = typeInput.value !== 'Suite';
    if (!roomForm.elements.roomId.value && typeInput.value) {
      const priceField = roomForm.elements.basePrice;
      const priceSettingName = `${typeInput.value.toLowerCase()}BasePrice`;
      priceField.value = pricingSettingsForm?.elements[priceSettingName]?.value || '';
    }
  });

  document.querySelectorAll('[data-edit-room]').forEach((button) => {
    button.addEventListener('click', () => {
      setMode('edit', {
        id: button.dataset.roomId,
        number: button.dataset.roomNumber,
        type: button.dataset.roomType,
        price: button.dataset.basePrice,
        capacity: button.dataset.capacity,
        rooms: button.dataset.rooms,
        lounge: button.dataset.lounge
      });
    });
  });

  document.querySelectorAll('.room-status-select').forEach((select) => {
    select.addEventListener('change', async () => {
      const previous = select.dataset.currentStatus;
      try {
        await app.fetchJson(`/api/rooms/${select.dataset.roomId}/status`, {
          method: 'PUT',
          body: JSON.stringify({ status: select.value })
        });
        select.dataset.currentStatus = select.value;
        app.toast('Status kamar berhasil diperbarui.');
        window.setTimeout(() => window.location.reload(), 500);
      } catch (error) {
        select.value = previous;
        app.toast(error.message, 'error');
      }
    });
  });

  document.querySelectorAll('[data-delete-room]').forEach((button) => {
    button.addEventListener('click', async () => {
      if (!window.confirm(`Hapus kamar ${button.dataset.roomNumber}?`)) return;
      button.disabled = true;
      try {
        await app.fetchJson(`/api/rooms/${button.dataset.roomId}`, { method: 'DELETE' });
        app.toast('Kamar berhasil dihapus.');
        window.location.reload();
      } catch (error) {
        button.disabled = false;
        app.toast(error.message, 'error');
      }
    });
  });

  roomForm.addEventListener('submit', async (event) => {
    event.preventDefault();
    const data = new FormData(roomForm);
    const roomId = data.get('roomId');
    const roomType = typeInput.value;
    const payload = {
      roomType,
      roomNumber: data.get('roomNumber').trim(),
      basePrice: Number(data.get('basePrice')),
      capacity: Number(data.get('capacity')),
      jumlahRuang: roomType === 'Suite' ? Number(data.get('jumlahRuang')) : null,
      aksesLounge: roomType === 'Suite' ? roomForm.elements.aksesLounge.checked : null
    };
    const errorEl = roomForm.querySelector('[data-form-error]');
    errorEl.textContent = '';
    try {
      await app.fetchJson(roomId ? `/api/rooms/${roomId}` : '/api/rooms', {
        method: roomId ? 'PUT' : 'POST',
        body: JSON.stringify(payload)
      });
      app.toast(roomId ? 'Data kamar berhasil diperbarui.' : 'Kamar berhasil ditambahkan.');
      window.location.reload();
    } catch (error) {
      errorEl.textContent = error.message;
    }
  });

  document.querySelector('[data-room-mode="create"]')?.addEventListener('click', () => setMode('create'));
})();
