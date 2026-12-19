const search = document.querySelector('#buscar');
const list = document.querySelector('.menu');
const cards = [...list.querySelectorAll('article')];
const tabs = document.querySelector('#categorias');
const modal = document.querySelector('dialog');
const clean = value => value.normalize('NFD').replace(/\p{M}/gu,'').toLowerCase().trim();
const category = card => card.querySelector('.category').textContent;
const priority = name => ({helados:1,paletas:2,bebidas:3,toppings:4}[clean(name)] || 5);
let selected = '';
function filter() {
  const query = clean(search.value);
  cards.forEach(card => {
    card.hidden = Boolean(selected && category(card) !== selected) || !clean(card.textContent).includes(query);
  });
  document.querySelector('#sin-resultados').hidden = cards.some(card => !card.hidden);
}
if (search) {
  cards.sort((a,b) => priority(category(a))-priority(category(b)));
  list.append(...cards);
  for (const name of ['', ...new Set(cards.map(category))]) {
    const button = document.createElement('button');
    button.textContent = name || 'Todos';
    button.setAttribute('aria-pressed',String(!name));
    button.addEventListener('click', () => {
      selected = name;
      for (const item of tabs.children) item.setAttribute('aria-pressed',String(item===button));
      filter();
    });
    tabs.append(button);
  }
  search.addEventListener('input',filter);
  filter();
}
for (const card of cards) {
  const button = card.querySelector('.zoom');
  button.addEventListener('click', () => {
    const photo = card.querySelector('img').cloneNode();
    photo.loading = 'eager';
    modal.querySelector('section').replaceChildren(photo,card.querySelector('.info').cloneNode(true));
    modal.setAttribute('aria-label',photo.alt);
    modal.showModal();
  });
}
modal.addEventListener('click', event => {
  if (event.target === modal || event.target.closest('button')) modal.close();
});
