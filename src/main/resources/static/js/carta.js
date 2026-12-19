const input = document.querySelector('#buscar');
const cards = Array.from(document.querySelectorAll('.menu article'));
const category = document.querySelector('#categoria');
const normalize = value => value.normalize('NFD').replace(/\p{M}/gu,'').toLowerCase().trim();
if (input) {
  const names = cards.map(card => card.querySelector('.category').textContent);
  for (const name of new Set(names)) category.add(new Option(name,name));
  function filter() {
    const query = normalize(input.value);
    cards.forEach((card,i) => {
      card.hidden = (category.value && names[i] !== category.value) ||
          !normalize(card.textContent).includes(query);
    });
    document.querySelector('#sin-resultados').hidden = cards.some(card => !card.hidden);
  }
  input.addEventListener('input',filter);
  category.addEventListener('change',filter);
  filter();
}
