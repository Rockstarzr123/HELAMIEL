(() => {
  const $ = selector => document.querySelector(selector);
  const drawer = $('#carrito'), form = $('#compra'), rows = $('#lineas');
  const currency = new Intl.NumberFormat('es-CO',{style:'currency',currency:'COP',minimumFractionDigits:0,maximumFractionDigits:2});
  const products = new Map();
  const key = 'helamiel.carrito.v1';
  let cart = {}, reference = crypto.randomUUID(), busy = false, changed = false;
  try {
    const previous = JSON.parse(sessionStorage.getItem(key));
    if (previous) { cart = previous.cart; reference = previous.reference; }
  } catch { /* El carrito funciona también con almacenamiento deshabilitado. */ }
  for (const card of document.querySelectorAll('.menu article')) {
    const {id,precio,stock} = card.dataset;
    products.set(id,{id,price:Number(precio),limit:Math.min(99,Number(stock)),
      name:card.querySelector('h3').textContent,img:card.querySelector('img').src, button:card.querySelector('.add')});
  }
  for (const id of Object.keys(cart)) {
    const limit = products.get(id)?.limit || 0;
    if (!limit || !Number.isInteger(cart[id]) || cart[id]<1) {delete cart[id];changed=true;}
    else if (cart[id]>limit) {cart[id]=limit;changed=true;}
  }
  if (changed) reference=crypto.randomUUID();
  function element(tag,text,cls) {
    const node=document.createElement(tag);
    node.textContent=text;
    if (cls) node.className=cls;
    return node;
  }
  function setQty(id,n) {
    if (busy) return;
    if (n>products.get(id).limit) return;
    if (n>0) cart[id]=n;
    else delete cart[id];
    reference=crypto.randomUUID();
    $('#error').textContent='';
    render();
  }
  function render() {
    try {sessionStorage.setItem(key,JSON.stringify({cart,reference}));} catch {}
    rows.replaceChildren();
    let units=0,cents=0;
    for (const p of products.values()) {
      const n=cart[p.id] || 0;
      p.button.disabled=n>=p.limit;
      p.button.textContent=!p.limit?'Agotado':n>=p.limit?'Máximo en carrito':'+ Agregar';
      if (!n) continue;
      units+=n;
      const subtotal=Math.round(p.price*100)*n;
      cents+=subtotal;
      const row=element('div','','linea'), photo=document.createElement('img');
      photo.src=p.img; photo.alt='';
      const details=element('div',''), controls=element('div','','cantidad');
      details.append(element('strong',p.name),element('div',currency.format(subtotal/100)));
      for (const [label,action,qty] of [['−','Restar',n-1],['+','Sumar',n+1],['Quitar','Quitar',0]]) {
        const button=element('button',label);
        button.type='button';
        button.setAttribute('aria-label',action+' '+p.name);
        button.disabled=qty>p.limit;
        button.addEventListener('click',()=>setQty(p.id,qty));
        controls.append(button);
        if(label==='−') controls.append(element('span',String(n)));
      }
      details.append(controls);
      row.append(photo,details);
      rows.append(row);
    }
    $('#cuenta').textContent=units;
    $('#total').textContent=currency.format(cents/100);
    $('#vacio').hidden=units>0;
    form.hidden=!units;
  }
  function open() {
    if(!drawer.open) drawer.showModal();
  }
  $('#abrir').onclick=open;
  $('#cerrar').onclick=()=>drawer.close();
  drawer.addEventListener('close',()=>{if(!$('#recibo').hidden) location.reload();});
  document.addEventListener('click',event=>{
    const button=event.target.closest('.add');
    if (!button) return;
    const id=button.dataset.id;
    setQty(id,(cart[id]||0)+1);
    open();
  });
  const fields=form.elements;
  function delivery() {
    const home=fields.metodo.value==='domicilio';
    $('#destino').hidden=!home;
    $('#punto').hidden=home;
    fields.direccion.required=home;
    fields.direccion.disabled=!home;
  }
  fields.metodo.onchange=delivery;
  delivery();
  form.addEventListener('submit',async event=>{
    event.preventDefault();
    if (busy || !Object.keys(cart).length) return;
    busy=true;
    const send=form.querySelector('button');
    send.disabled=true;
    send.textContent='Registrando…';
    $('#error').textContent='';
    try {
      const items=Object.entries(cart).map(([id,cantidad])=>({id:Number(id),cantidad,precio:products.get(id).price}));
      const response=await fetch('/tienda/pedidos',{method:'POST',headers:{
        'Content-Type':'application/json','X-CSRF-TOKEN':$('meta[name="_csrf"]').content
      },body:JSON.stringify({referencia:reference,cliente:fields.cliente.value.trim(),
        telefono:fields.telefono.value,domicilio:fields.metodo.value==='domicilio',
        direccion:fields.direccion.disabled?null:fields.direccion.value.trim(),items})});
      if(response.status===403 || response.redirected) {
        $('#error').textContent='Tu sesión venció. Recarga la página para continuar.';return;
      }
      const data=await response.json();
      if(!response.ok || !data.numero) {
        $('#error').textContent=data.error || 'Revisa tus datos y vuelve a intentarlo.';return;
      }
      cart={}; reference=crypto.randomUUID(); render();
      form.reset(); $('#vacio').hidden=true;
      $('#recibo p').textContent='Pedido #'+data.numero+' · '+currency.format(data.total)+' · Pendiente de preparación. No se realizó ningún cobro.';
      $('#recibo').hidden=false;
      document.querySelector('#rastrear').href='/seguimiento?numero='+data.numero;
      open();
      drawer.scrollTop=0;
    } catch {$('#error').textContent='No pudimos confirmar la respuesta. Reintenta sin cambiar el carrito.';}
    finally {busy=false; send.disabled=false;send.textContent='Confirmar pedido';}
  });
  render();
  if(changed) {$('#error').textContent='Ajustamos las unidades al stock disponible. Revisa el total.';open();}
})();
