/* ==========================================================
   HELAMIEL · Interacciones compartidas del panel
   Navegación responsive y controles de contraseña.
   ========================================================== */
document.addEventListener('DOMContentLoaded', () => {
  'use strict';

  // Control accesible para mostrar u ocultar la contraseña en el login.
  document.querySelectorAll('[data-password-toggle]').forEach((button) => {
    const inputId = button.getAttribute('data-password-toggle');
    const input = inputId ? document.getElementById(inputId) : null;
    const icon = button.querySelector('i');
    if (!input) return;

    button.addEventListener('click', () => {
      const mostrar = input.type === 'password';
      input.type = mostrar ? 'text' : 'password';
      button.setAttribute('aria-pressed', String(mostrar));
      button.setAttribute('aria-label', mostrar ? 'Ocultar contraseña' : 'Mostrar contraseña');
      if (icon) {
        icon.classList.toggle('bi-eye', !mostrar);
        icon.classList.toggle('bi-eye-slash', mostrar);
      }
      input.focus();
    });
  });

  const sidebar = document.getElementById('adminSidebar');
  const backdrop = document.getElementById('sidebarBackdrop');
  const toggleBtn = document.getElementById('btnSidebarToggle');
  if (!sidebar || !backdrop || !toggleBtn) return;

  const primerEnlace = sidebar.querySelector('a');

  const abrirSidebar = () => {
    sidebar.classList.add('open');
    backdrop.classList.add('show');
    backdrop.removeAttribute('tabindex');
    toggleBtn.setAttribute('aria-expanded', 'true');
    if (primerEnlace && window.matchMedia('(max-width: 991.98px)').matches) {
      primerEnlace.focus();
    }
  };

  const cerrarSidebar = (devolverFoco = false) => {
    sidebar.classList.remove('open');
    backdrop.classList.remove('show');
    backdrop.setAttribute('tabindex', '-1');
    toggleBtn.setAttribute('aria-expanded', 'false');
    if (devolverFoco) toggleBtn.focus();
  };

  toggleBtn.addEventListener('click', () => {
    sidebar.classList.contains('open') ? cerrarSidebar() : abrirSidebar();
  });
  backdrop.addEventListener('click', () => cerrarSidebar(true));

  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape' && sidebar.classList.contains('open')) {
      cerrarSidebar(true);
    }
  });

  sidebar.querySelectorAll('a').forEach((link) => {
    link.addEventListener('click', () => cerrarSidebar());
  });

  window.addEventListener('resize', () => {
    if (window.matchMedia('(min-width: 992px)').matches) cerrarSidebar();
  });
});
