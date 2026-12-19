const estado = document.querySelector('#estado');
const consulta = document.querySelector('#consulta');
const pedidos = [...document.querySelectorAll('.pedido')];
function filtrar() {
  for (const p of pedidos) {
    p.hidden = Boolean(estado.value && p.dataset.estado !== estado.value) ||
      !p.textContent.toLowerCase().includes(consulta.value.trim().toLowerCase());
  }
  document.querySelector('#sin-pedidos').hidden = pedidos.some(p => !p.hidden);
}
estado.addEventListener('change', filtrar);
consulta.addEventListener('input', filtrar);
filtrar();
document.querySelectorAll('.pedido form').forEach(form => form.addEventListener('submit', e => {
  if (e.submitter.value === 'CANCELADO' && !confirm('¿Cancelar el pedido y devolver las unidades al inventario?')) e.preventDefault();
}));
