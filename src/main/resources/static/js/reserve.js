const dialog = document.getElementById('confirm');
const submit = document.getElementById('submit');
const error = document.getElementById('reserve-error');

async function reserve() {
  submit.disabled = true;
  error.hidden = true;
  try {
    const response = await fetch(dialog.dataset.api, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'X-CSRF-TOKEN': document.querySelector('meta[name="csrf-token"]').content
      },
      body: JSON.stringify({ bookId: Number(dialog.dataset.book) })
    });
    if (response.ok) {
      location.href = dialog.dataset.next;
      return;
    }
    const problem = await response.json().catch(() => ({}));
    error.textContent = problem.detail || 'The book was not reserved. Reload the page and try again.';
  } catch {
    error.textContent = 'No connection to the server. Check your network and try again.';
  }
  error.hidden = false;
  submit.disabled = false;
}

document.getElementById('reserve')?.addEventListener('click', () => dialog.showModal());
document.getElementById('cancel').addEventListener('click', () => dialog.close());
submit.addEventListener('click', reserve);
