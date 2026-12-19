const estado = document.querySelector('#estado');
const consulta = document.querySelector('#consulta');
function filtrar() {
  const pedidos = [...document.querySelectorAll('.pedido')];
  for (const p of pedidos) {
    p.hidden = Boolean(estado.value && p.dataset.estado !== estado.value) ||
      !p.textContent.toLowerCase().includes(consulta.value.trim().toLowerCase());
  }
  document.querySelector('#sin-pedidos').hidden = pedidos.some(p => !p.hidden);
}
estado.addEventListener('change', filtrar);
consulta.addEventListener('input', filtrar);
filtrar();
document.addEventListener('pedidos:actualizados',filtrar);
document.addEventListener('submit', e => {
  if (!e.target.closest('.pedido') || !e.submitter) return;
  if (e.submitter.value === 'CANCELADO' && !confirm('¿Cancelar el pedido y devolver las unidades al inventario?')) e.preventDefault();
});
