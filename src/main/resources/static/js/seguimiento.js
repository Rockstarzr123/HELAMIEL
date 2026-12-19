const message = document.querySelector('#mensaje');
const result = document.querySelector('#resultado');
const states = {
  PENDIENTE:['Recibido','Recibimos tu pedido y está en espera de preparación.'],
  PREPARANDO:['En preparación','Estamos preparando tu pedido.'],
  LISTO:['Listo','Tu pedido está listo para la recogida o el despacho.'],
  ENTREGADO:['Entregado','Tu pedido se marcó como entregado. ¡Gracias por elegir Helamiel!'],
  CANCELADO:['Cancelado','El pedido se canceló y las unidades volvieron al inventario.']
};
const number = document.querySelector('#numero').value.trim().replace(/^#\s*/,'');
let timer, inFlight = false, finished = false;
async function update() {
  if (inFlight || finished || document.hidden) return;
  clearTimeout(timer);
  inFlight = true;
  try {
    const response = await fetch('/seguimiento/estado?numero='+encodeURIComponent(number),{cache:'no-store'});
    if (response.status === 404) {
      message.textContent='No encontramos ese pedido. Revisa el número del recibo.';
      result.hidden=true;
      finished=true;
      return;
    }
    if (!response.ok) throw new Error();
    const {numero,estado} = await response.json();
    const [label,description] = states[estado];
    finished = ['ENTREGADO','CANCELADO'].includes(estado);
    result.hidden=false;
    const title = 'Pedido #'+numero+' · '+label;
    if (result.querySelector('h2').textContent !== title) {
      message.textContent='Estado actual';
      result.querySelector('h2').textContent=title;
      result.querySelector('h2').setAttribute('aria-live','polite');
      result.querySelector('#detalle').textContent=description;
      result.querySelector('ol').hidden=estado==='CANCELADO';
      const index=Object.keys(states).indexOf(estado);
      result.querySelectorAll('li').forEach((li,i)=>{
        li.classList.toggle('hecho',i<=index);
        li.setAttribute('aria-current',i===index?'step':'false');
      });
    }
    message.textContent='Estado actual';
    document.querySelector('#actualizacion').textContent=finished?'Pedido finalizado':'Actualización automática cada 8 segundos';
  } catch {
    message.textContent='No pudimos actualizar el estado. Volveremos a intentarlo.';
  } finally {
    inFlight=false;
    if(!finished) timer=setTimeout(update,8000);
  }
}
if (number) {
  if (/^[0-9]{1,19}$/.test(number)) {
    message.textContent='Consultando tu pedido…';
    document.addEventListener('visibilitychange',update);
    update();
  } else message.textContent='Escribe el número del recibo, por ejemplo 123.';
}
