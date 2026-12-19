package com.helamiel.helamiel.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.lang.NonNull;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Registra el {@link SesionInterceptor} para proteger las paginas del
 * panel administrativo, excluyendo las paginas publicas, la API REST y los
 * recursos estaticos (CSS/JS), que deben quedar siempre accesibles.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(@NonNull InterceptorRegistry registry) {
        registry.addInterceptor(new LimiteSolicitudes()).addPathPatterns(
                "/login", "/api/auth/**", "/tienda/**", "/seguimiento/estado");
        registry.addInterceptor(new SesionInterceptor())
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/login",
                        "/logout",
                        "/plantilla-demo.html",
                        "/vitrina", "/tienda/factura/*", "/tienda/pago/iniciar", "/tienda/pago/confirmar", "/tienda/pedidos", "/seguimiento", "/seguimiento/estado",
                        "/api/**",
                        "/img/**",
                        "/css/**",
                        "/js/**",
                        "/webjars/**"
                );
    }
}
