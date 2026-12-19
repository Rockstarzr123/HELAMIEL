package com.helamiel.helamiel.config;

import jakarta.servlet.http.*;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.web.servlet.HandlerInterceptor;

/** Ventana de un minuto por origen y operación. El estado es local a la instancia. */
public final class LimiteSolicitudes implements HandlerInterceptor {
    private final Map<String,Integer> contadores = new LinkedHashMap<>();
    private long minuto;

    private synchronized boolean permitido(String clave, int maximo) {
        long ahora = System.currentTimeMillis()/60000;
        if (ahora != minuto) {
            contadores.clear();
            minuto = ahora;
        }
        if (contadores.size() >= 20000 && !contadores.containsKey(clave)) return false;
        return contadores.merge(clave, 1, Integer::sum) <= maximo;
    }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
        String ruta = req.getServletPath();
        if (ruta.equals("/login") && !"POST".equals(req.getMethod())) return true;
        int maximo = switch (ruta) {
            case "/login", "/api/auth/login" -> 10;
            case "/api/auth/register" -> 5;
            case "/seguimiento/estado" -> 90;
            default -> 30;
        };
        if (permitido(req.getRemoteAddr()+"|"+ruta,maximo)) return true;
        res.setStatus(429);
        res.setHeader("Retry-After","60");
        return false;
    }
}
