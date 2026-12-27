(() => {
  const app = window.SakuraApp;
  const form = document.getElementById('guestCreateForm');
  if (!app || !form) return;

  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    const fields = Object.fromEntries(new FormData(form).entries());
    const errorEl = form.querySelector('[data-form-error]');
    errorEl.textContent = '';
    try {
      const customer = await app.fetchJson('/api/customers', {
        method: 'POST',
        body: JSON.stringify(fields)
      });
      window.location.href = `/guests/${customer.customerId}`;
    } catch (error) {
      errorEl.textContent = error.message;
    }
  });

  const input = document.getElementById('guestQuery');
  const table = document.querySelector('.data-table tbody');
  const tableWrap = document.getElementById('guestTableWrap');
  const emptyState = document.getElementById('guestEmptyState');
  if (input && table && tableWrap) {
    let timer;
    input.addEventListener('input', () => {
      window.clearTimeout(timer);
      timer = window.setTimeout(async () => {
        try {
          const customers = await app.fetchJson(`/api/customers?q=${encodeURIComponent(input.value)}`);
          table.replaceChildren();
          customers.forEach((customer) => {
            const row = document.createElement('tr');
            const values = [
              customer.name,
              customer.identityNumber,
              customer.phone,
              customer.email || '—',
              String(customer.totalBookings)
            ];
            values.forEach((value, index) => {
              const cell = document.createElement('td');
              if (index === 0) {
                const link = document.createElement('a');
                link.href = `/guests/${customer.customerId}`;
                link.textContent = value;
                cell.append(link);
              } else {
                cell.textContent = value;
              }
              row.append(cell);
            });
            const action = document.createElement('td');
            const link = document.createElement('a');
            link.className = 'btn btn--ghost btn--sm';
            link.href = `/guests/${customer.customerId}`;
            link.textContent = 'Profil';
            action.append(link);
            row.append(action);
            table.append(row);
          });
          tableWrap.hidden = customers.length === 0;
          if (emptyState) emptyState.hidden = customers.length > 0;
        } catch (error) {
          app.toast(error.message, 'error');
        }
      }, 180);
    });
  }
})();
