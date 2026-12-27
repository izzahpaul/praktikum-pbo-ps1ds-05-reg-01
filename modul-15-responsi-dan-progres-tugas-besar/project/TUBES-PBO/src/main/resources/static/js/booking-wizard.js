(() => {
  const app = window.SakuraApp;
  const wizard = document.getElementById('bookingWizard');
  if (!app || !wizard) return;

  const draftKey = 'sakura.booking-draft.v1';
  const steps = [...wizard.querySelectorAll('.wizard-step')];
  const stepLabels = [...document.querySelectorAll('[data-step-label]')];
  const checkIn = document.getElementById('checkIn');
  const checkOut = document.getElementById('checkOut');
  const guestCount = document.getElementById('guestCount');
  const roomType = document.getElementById('roomType');
  const discountInput = document.getElementById('discountPercent');
  const availability = document.getElementById('availableRooms');
  const customerSearch = document.getElementById('customerSearch');
  const customerResults = document.getElementById('customerResults');
  const selectedCustomer = document.getElementById('selectedCustomer');
  const wizardError = document.getElementById('wizardError');
  let selectedRoom = null;
  let customer = null;
  let quote = null;
  let customerTimer;
  let quoteRequestId = 0;

  const today = new Date();
  const todayString = new Date(today.getTime() - today.getTimezoneOffset() * 60000).toISOString().slice(0, 10);
  checkIn.min = todayString;
  checkOut.min = checkIn.value || todayString;

  const draft = app.storage.get(draftKey, null);
  if (draft) {
    if (draft.checkIn) checkIn.value = draft.checkIn;
    if (draft.checkOut) checkOut.value = draft.checkOut;
    if (draft.guests) guestCount.value = draft.guests;
    if (draft.discountPercent !== undefined) discountInput.value = draft.discountPercent;
    if (draft.roomType) roomType.value = draft.roomType;
    if (draft.customerId) {
      customer = { customerId: draft.customerId, name: draft.customerName };
      renderSelectedCustomer();
    }
  }
  checkOut.min = checkIn.value;

  function saveDraft() {
    app.storage.set(draftKey, {
      checkIn: checkIn.value,
      checkOut: checkOut.value,
      guests: guestCount.value,
      roomType: roomType.value,
      discountPercent: discountInput.value,
      roomId: selectedRoom?.roomId || null,
      customerId: customer?.customerId || null,
      customerName: customer?.name || null
    });
  }

  function showStep(number) {
    steps.forEach((step) => {
      const active = Number(step.dataset.step) === number;
      step.hidden = !active;
      step.classList.toggle('is-visible', active);
    });
    stepLabels.forEach((label, index) => {
      label.classList.toggle('is-active', index + 1 === number);
      label.classList.toggle('is-complete', index + 1 < number);
    });
  }

  function stepError(message, stepNumber = 1) {
    const element = steps.find((step) => Number(step.dataset.step) === stepNumber)?.querySelector('.form-error');
    if (element) element.textContent = message;
    else wizardError.textContent = message;
  }

  function validateDates() {
    if (!checkIn.value || !checkOut.value) throw new Error('Tanggal check-in dan check-out wajib diisi.');
    if (checkIn.value < todayString) throw new Error('Tanggal check-in tidak boleh di masa lalu.');
    if (checkOut.value <= checkIn.value) throw new Error('Tanggal check-out harus setelah check-in.');
    if (!Number.isInteger(Number(guestCount.value)) || Number(guestCount.value) < 1) {
      throw new Error('Jumlah tamu minimal satu orang.');
    }
  }

  function renderSelectedCustomer() {
    selectedCustomer.hidden = !customer;
    selectedCustomer.textContent = customer ? `Tamu dipilih: ${customer.name}` : '';
    const next = steps[2].querySelector('[data-next]');
    next.disabled = !customer;
  }

  function renderPrice() {
    const title = document.getElementById('priceRoomTitle');
    const dates = document.getElementById('priceDates');
    const breakdown = document.getElementById('priceBreakdown');
    const total = document.getElementById('priceTotal');
    breakdown.replaceChildren();
    if (!quote) {
      title.textContent = selectedRoom ? `Kamar ${selectedRoom.roomNumber}` : 'Pilih kamar';
      dates.textContent = 'Rincian harga malam akan tampil di sini.';
      total.textContent = '—';
      return;
    }
    title.textContent = `Kamar ${quote.roomNumber} · ${quote.roomType}`;
    dates.textContent = `${quote.nights} malam · ${quote.strategyName}`;
    quote.breakdown.forEach((night) => {
      const row = document.createElement('div');
      row.className = 'price-night';
      const date = document.createElement('span');
      date.textContent = new Date(`${night.date}T00:00:00`).toLocaleDateString('id-ID', { weekday: 'short', day: '2-digit', month: 'short' });
      const amount = document.createElement('strong');
      amount.textContent = app.formatRupiah(night.finalPrice);
      row.append(date, amount);
      breakdown.append(row);
    });
    total.textContent = app.formatRupiah(quote.total);
  }

  async function getQuote() {
    if (!selectedRoom) return;
    const requestId = ++quoteRequestId;
    try {
      const discountPercent = Number(discountInput.value);
      if (!Number.isFinite(discountPercent) || discountPercent < 0 || discountPercent > 100) {
        throw new Error('Diskon harus antara 0% sampai 100%.');
      }
      quote = await app.fetchJson('/api/quote', {
        method: 'POST',
        body: JSON.stringify({
          roomId: selectedRoom.roomId,
          checkIn: checkIn.value,
          checkOut: checkOut.value,
          pricingStrategy: 'REGULAR',
          discountPercent
        })
      });
      if (requestId !== quoteRequestId) return;
      renderPrice();
    } catch (error) {
      if (requestId !== quoteRequestId) return;
      quote = null;
      renderPrice();
      stepError(error.message, 3);
    }
  }

  async function loadAvailability() {
    wizardError.textContent = '';
    try {
      validateDates();
      const params = new URLSearchParams({
        checkIn: checkIn.value,
        checkOut: checkOut.value,
        guests: guestCount.value
      });
      if (roomType.value) params.set('type', roomType.value);
      const rooms = await app.fetchJson(`/api/availability?${params}`);
      availability.replaceChildren();
      selectedRoom = null;
      quote = null;
      quoteRequestId += 1;
      renderPrice();
      document.getElementById('availabilitySummary').textContent =
        `${rooms.length} kamar tersedia · ${checkIn.value} sampai ${checkOut.value}`;
      if (!rooms.length) {
        const empty = document.createElement('p');
        empty.className = 'empty-note';
        empty.textContent = 'Tidak ada kamar yang sesuai. Coba tanggal atau tipe kamar lain.';
        availability.append(empty);
      }
      rooms.forEach((room) => {
        const button = document.createElement('button');
        button.type = 'button';
        button.className = 'room-option';
        button.dataset.roomId = room.roomId;
        const name = document.createElement('strong');
        name.textContent = `${room.roomNumber} · ${room.roomType}`;
        const details = document.createElement('span');
        details.textContent = `Maks. ${room.capacity} tamu`;
        const price = document.createElement('span');
        price.className = 'price';
        price.textContent = `${app.formatRupiah(room.basePrice)} harga dasar / malam`;
        button.append(name, details, price);
        button.addEventListener('click', () => {
          selectedRoom = room;
          availability.querySelectorAll('.room-option').forEach((option) => option.classList.remove('is-selected'));
          button.classList.add('is-selected');
          steps[1].querySelector('[data-next]').disabled = false;
          saveDraft();
          getQuote();
        });
        availability.append(button);
      });
      const preselected = wizard.dataset.roomId || app.storage.get(draftKey, null)?.roomId;
      if (preselected) {
        const preselectedRoom = [...availability.querySelectorAll('[data-room-id]')]
          .find((option) => option.dataset.roomId === String(preselected));
        preselectedRoom?.click();
      }
      steps[1].querySelector('[data-next]').disabled = !selectedRoom;
      saveDraft();
      showStep(2);
    } catch (error) {
      wizardError.textContent = error.message;
    }
  }

  function renderCustomerOptions(customers) {
    customerResults.replaceChildren();
    customers.forEach((item) => {
      const button = document.createElement('button');
      button.type = 'button';
      button.className = 'customer-result';
      button.setAttribute('role', 'option');
      const main = document.createElement('span');
      main.textContent = item.name;
      const details = document.createElement('small');
      details.textContent = `${item.phone} · ${item.identityNumber}`;
      button.append(main, details);
      button.addEventListener('click', () => {
        customer = item;
        renderSelectedCustomer();
        saveDraft();
        customerResults.replaceChildren();
        customerSearch.value = item.name;
      });
      customerResults.append(button);
    });
  }

  customerSearch.addEventListener('input', () => {
    window.clearTimeout(customerTimer);
    const query = customerSearch.value.trim();
    if (query.length < 2) {
      customerResults.replaceChildren();
      return;
    }
    customerTimer = window.setTimeout(async () => {
      try {
        renderCustomerOptions(await app.fetchJson(`/api/customers?q=${encodeURIComponent(query)}`));
      } catch (error) {
        stepError(error.message, 3);
      }
    }, 180);
  });

  document.getElementById('createInlineGuest').addEventListener('click', async () => {
    const payload = {
      name: document.getElementById('newGuestName').value.trim(),
      identityNumber: document.getElementById('newGuestIdentity').value.trim(),
      phone: document.getElementById('newGuestPhone').value.trim(),
      email: document.getElementById('newGuestEmail').value.trim(),
      notes: ''
    };
    try {
      customer = await app.fetchJson('/api/customers', { method: 'POST', body: JSON.stringify(payload) });
      renderSelectedCustomer();
      customerSearch.value = customer.name;
      saveDraft();
      app.toast('Tamu berhasil ditambahkan dan dipilih.');
    } catch (error) {
      stepError(error.message, 3);
    }
  });

  function renderReview() {
    const review = document.getElementById('bookingReview');
    review.replaceChildren();
    const rows = [
      ['Tamu', customer?.name],
      ['Kamar', selectedRoom ? `${selectedRoom.roomNumber} · ${selectedRoom.roomType}` : ''],
      ['Check-in', checkIn.value],
      ['Check-out', checkOut.value],
      ['Jumlah tamu', guestCount.value],
      ['Diskon', `${discountInput.value || 0}%`],
      ['Total harga', quote ? app.formatRupiah(quote.total) : '']
    ];
    rows.forEach(([label, value]) => {
      const wrapper = document.createElement('div');
      const term = document.createElement('dt');
      term.textContent = label;
      const detail = document.createElement('dd');
      detail.textContent = value || '—';
      wrapper.append(term, detail);
      review.append(wrapper);
    });
  }

  async function createBooking() {
    const button = steps[3].querySelector('[data-next]');
    button.disabled = true;
    stepError('', 4);
    try {
      validateDates();
      if (!selectedRoom || !customer) throw new Error('Tamu dan kamar wajib dipilih.');
      const created = await app.fetchJson('/api/bookings', {
        method: 'POST',
        body: JSON.stringify({
          customerId: customer.customerId,
          roomId: selectedRoom.roomId,
          checkIn: checkIn.value,
          checkOut: checkOut.value,
          guests: Number(guestCount.value),
          pricingStrategy: 'REGULAR',
          discountPercent: Number(discountInput.value)
        })
      });
      app.storage.remove(draftKey);
      document.getElementById('createdBookingCode').textContent = created.bookingCode;
      document.getElementById('createdBookingTotal').textContent = app.formatRupiah(created.total);
      document.getElementById('createdBookingLink').href = `/bookings/${encodeURIComponent(created.bookingCode)}`;
      showStep(5);
      app.toast('Reservasi berhasil dibuat.');
    } catch (error) {
      stepError(error.message, 4);
    } finally {
      button.disabled = false;
    }
  }

  wizard.addEventListener('click', async (event) => {
    const next = event.target.closest('[data-next]');
    const previous = event.target.closest('[data-prev]');
    if (next?.disabled) return;
    if (next) {
      const current = Number(next.closest('.wizard-step').dataset.step);
      if (current === 1) {
        await loadAvailability();
      } else if (current === 2) {
        showStep(3);
      } else if (current === 3) {
        if (!customer) return stepError('Pilih atau tambahkan data tamu terlebih dahulu.', 3);
        await getQuote();
        if (quote) {
          renderReview();
          showStep(4);
        }
      } else if (current === 4) {
        await createBooking();
      }
    }
    if (previous) showStep(Number(previous.closest('.wizard-step').dataset.step) - 1);
  });

  [checkIn, checkOut, guestCount, roomType].forEach((input) => input.addEventListener('change', () => {
    checkOut.min = checkIn.value;
    saveDraft();
    if (selectedRoom) {
      selectedRoom = null;
      quote = null;
      quoteRequestId += 1;
      renderPrice();
    }
  }));
  discountInput.addEventListener('input', () => {
    saveDraft();
    getQuote();
  });

  renderSelectedCustomer();
  renderPrice();
})();
