(() => {
  const bell=document.querySelector('#avisos');
  if(!bell) return;
  const banner=document.querySelector('#nuevo-pedido');
  const link=banner.querySelector('a');
  const counter=bell.querySelector('span');
  const title=document.title;
  let previous=null, busy=false, timer, expired=false;
  const board=document.querySelector('#tablero');
  const key='helamiel.pendientes';
  try {previous=JSON.parse(sessionStorage.getItem(key));} catch {}
  banner.querySelector('button').onclick=()=>{banner.hidden=true;document.title=title;};
  link.onclick=()=>{
    if(board){
      document.querySelector('#estado').value='';
      document.querySelector('#consulta').value='';
      document.dispatchEvent(new Event('pedidos:actualizados'));
    }
    banner.hidden=true;
    document.title=title;
  };
  const display = (ids) => {
    counter.textContent=ids.length;
    bell.title=ids.length+' pedidos pendientes';
    bell.setAttribute('aria-label',bell.title);
    const unseen=ids.filter(id=>!previous?.includes(id));
    if (unseen.length) {
      const label=unseen.length===1?'Nuevo pedido #'+unseen[0]:unseen.length+' pedidos nuevos';
      link.textContent=label+' · Ver pedido'+(unseen.length>1?'s':'');
      link.href=(board?'':'/pedidos')+'#pedido-'+unseen[0];
      document.title='('+ids.length+') '+title;
      banner.hidden=false;
    } else if (!ids.length || !ids.some(id=>link.hash==='#pedido-'+id)) {
      banner.hidden=true;
      document.title=title;
    }
    previous=ids;
    try {sessionStorage.setItem(key,JSON.stringify(ids));} catch {}
  };
  async function read(url) {
    const response=await fetch(url,{cache:'no-store'});
    if(response.redirected || [401,403].includes(response.status)) {
      expired=true;
      throw new Error();
    }
    if(!response.ok) throw new Error();
    return response;
  }
  async function refresh() {
    if(busy || expired || document.hidden) return;
    clearTimeout(timer);
    busy=true;
    try {
      const ids=await (await read('/pedidos/pendientes')).json();
      if (board) {
        const visible=[...board.querySelectorAll('[data-estado="PENDIENTE"]')].map(el=>Number(el.dataset.numero));
        if (visible.join()!==ids.join()) {
          const html=await (await read('/pedidos')).text();
          const updated=new DOMParser().parseFromString(html,'text/html').querySelector('#tablero');
          if(!updated) throw new Error();
          board.replaceChildren(...updated.children);
          document.dispatchEvent(new Event('pedidos:actualizados'));
        }
      }
      display(ids);
    } catch {
      counter.textContent='!';
      bell.title=expired?'Sesión vencida. Vuelve a ingresar.':'Sin conexión. Reintentando…';
      bell.setAttribute('aria-label',bell.title);
    } finally {
      busy=false;
      if(!expired) timer=setTimeout(refresh,8000);
    }
  }
  document.addEventListener('visibilitychange',refresh);
  window.addEventListener('pageshow',refresh);
  refresh();
})();
