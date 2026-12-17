const filters = document.getElementById('filters');
const grid = document.getElementById('books');
let timer;
let lastRequest = 0;

function element(tag, className, text) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (text) node.textContent = text;
  return node;
}

function createCard(book) {
  const card = element('a', 'book');
  card.href = grid.dataset.url + book.id;

  const cover = element('div', `cover c${book.id % 8}`);
  if (book.coverUrl) {
    const image = element('img');
    image.src = book.coverUrl;
    image.alt = book.title;
    cover.append(image);
  } else {
    cover.append(element('span', '', book.title));
  }

  const copies = book.availableCopies;
  const color = copies === 0 ? 'out' : copies === 1 ? 'warn' : 'ok';
  const meta = element('div', 'meta');
  meta.append(
    element('strong', '', book.title),
    element('small', '', book.author),
    element('span', `badge ${color}`, copies === 0 ? 'Not available' : `${copies} available`)
  );

  card.append(cover, meta);
  return card;
}

async function search() {
  const request = ++lastRequest;
  const params = new URLSearchParams(new FormData(filters));
  const response = await fetch(`${grid.dataset.api}?${params}`);
  if (response.status === 401) {
    location.reload();
    return;
  }
  if (!response.ok || request !== lastRequest) return;

  const books = await response.json();
  grid.replaceChildren(...books.map(createCard));
  document.getElementById('count').textContent = `Books found: ${books.length}`;
  document.getElementById('empty').hidden = books.length > 0;
  history.replaceState(null, '', `?${params}`);
}

filters.addEventListener('input', () => {
  clearTimeout(timer);
  timer = setTimeout(search, 250);
});
filters.addEventListener('submit', event => {
  event.preventDefault();
  clearTimeout(timer);
  search();
});
