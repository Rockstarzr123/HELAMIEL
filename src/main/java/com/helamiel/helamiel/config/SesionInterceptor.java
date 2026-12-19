package com.helamiel.helamiel.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.lang.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Interceptor que exige una sesion HTTP activa (usuario logueado) para
 * poder acceder a las paginas del panel administrativo.
 *
 * <p>Si no hay sesion o el atributo "usuarioLogueado" no esta presente,
 * redirige a {@code /login} en vez de dejar continuar la peticion.</p>
 */
public class SesionInterceptor implements HandlerInterceptor {

    private static final String ATRIBUTO_SESION_USUARIO = "usuarioLogueado";

    @Override
    public boolean preHandle(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull Object handler)
            throws Exception {

        HttpSession session = request.getSession(false);
        boolean haySesionActiva = session != null && session.getAttribute(ATRIBUTO_SESION_USUARIO) != null;

        if (!haySesionActiva) {
            response.sendRedirect("/login");
            return false;
        }

        // Las consultas automáticas de avisos no deben prolongar la sesión indefinidamente.
        long ahora = System.currentTimeMillis();
        Long actividad = (Long) session.getAttribute("actividadPanel");
        if (actividad != null && ahora - actividad > 20 * 60_000L) {
            session.invalidate();
            SecurityContextHolder.clearContext();
            response.sendRedirect("/login");
            return false;
        }
        if (actividad == null || !request.getServletPath().equals("/pedidos/pendientes")) {
            session.setAttribute("actividadPanel", ahora);
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean esAdministrador = authentication != null
                && authentication.isAuthenticated()
                && authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN"));
        if (!esAdministrador) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return false;
        }

        return true;
    }
}
