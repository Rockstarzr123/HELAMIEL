package com.helamiel.helamiel.config;

import com.helamiel.helamiel.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.util.matcher.RequestMatcher;

/**
 * Configuracion de seguridad para el modulo de autenticacion.
 *
 * <p>Expone el bean {@link PasswordEncoder} (implementado con BCrypt)
 * necesario para cifrar y verificar contrasenas de usuario.</p>
 *
 * <p>La cuenta administrativa se aprovisiona mediante variables de entorno.
 * Las cuentas creadas por el registro publico reciben solo el rol USER.</p>
 */
@Configuration
public class SecurityConfig {

    /**
     * Crea el codificador de contrasenas basado en BCrypt.
     *
     * <p>BCrypt agrega automaticamente un "salt" aleatorio a cada
     * contrasena antes de cifrarla, por lo que dos usuarios con la misma
     * contrasena en texto plano terminan con hashes distintos en la base
     * de datos.</p>
     *
     * @return instancia de {@link PasswordEncoder} lista para inyectar.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            @Value("${HELAMIEL_ADMIN_USER:}") String usuarioAdministrador,
            @Value("${HELAMIEL_ADMIN_PASSWORD:}") String contrasenaAdministrador) {
        String administradorConfigurado = usuarioAdministrador.trim();
        boolean administradorHabilitado = !administradorConfigurado.isEmpty()
                && !contrasenaAdministrador.isBlank();

        return username -> usuarioRepository.findByUsuario(username)
                .filter(usuario -> usuario.isEstado())
                .map(usuario -> User.withUsername(usuario.getUsuario())
                        .password(usuario.getPassword())
                        .roles(esAdministrador(usuario.getUsuario(), usuario.getPassword(),
                                administradorConfigurado, contrasenaAdministrador,
                                administradorHabilitado, passwordEncoder) ? "ADMIN" : "USER")
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado."));
    }

    private boolean esAdministrador(String usuario, String passwordHash, String usuarioAdministrador,
                                    String contrasenaAdministrador, boolean administradorHabilitado,
                                    PasswordEncoder passwordEncoder) {
        return administradorHabilitado
                && usuario.equals(usuarioAdministrador)
                && passwordEncoder.matches(contrasenaAdministrador, passwordHash);
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    /**
     * Define la cadena de filtros de seguridad HTTP.
     *
     * <p>Las operaciones administrativas requieren el rol ADMIN. El registro
     * y el login REST permanecen publicos; el resto de la API requiere
     * autenticacion. CSRF se ignora solo para los endpoints REST de autenticacion.</p>
     *
     * @param http configurador de seguridad HTTP proporcionado por Spring.
     * @return cadena de filtros lista para usar.
     * @throws Exception si ocurre un error al construir la configuracion.
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .headers(headers -> headers
                .contentSecurityPolicy(csp -> csp.policyDirectives(
                    "default-src 'self'; object-src 'none'; base-uri 'none'; frame-ancestors 'none'; form-action 'self'; "
                    + "script-src 'self' https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js; "
                    + "style-src 'self' https://cdn.jsdelivr.net https://fonts.googleapis.com; "
                    + "font-src 'self' https://cdn.jsdelivr.net https://fonts.gstatic.com; img-src 'self' data: blob:; "
                    + "connect-src 'self'; frame-src 'none'"))
                .addHeaderWriter(new org.springframework.security.web.header.writers.StaticHeadersWriter(
                    "Permissions-Policy", "camera=(), microphone=(), geolocation=(), payment=()"))
                .referrerPolicy(referrer -> referrer.policy(
                    org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER)))
            .csrf(csrf -> csrf.ignoringRequestMatchers("/api/auth/login", "/api/auth/register"))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/vitrina", "/tienda/factura/*", "/tienda/pago/iniciar", "/tienda/pago/confirmar", "/tienda/pedidos", "/seguimiento", "/seguimiento/estado").permitAll()
                .requestMatchers("/", "/panel", "/ventas", "/ventas/**", "/pedidos", "/pedidos/**", "/productos/**", "/guardar", "/logout").hasRole("ADMIN")
                .requestMatchers("/login", "/api/auth/login", "/api/auth/register", "/css/**", "/js/**", "/img/**",
                    "/error").permitAll()
                .anyRequest().hasRole("ADMIN"))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint(new LoginUrlAuthenticationEntryPoint("/login"))
                .defaultAuthenticationEntryPointFor(
                    new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                    (RequestMatcher) request -> request.getServletPath().startsWith("/api/")))
            .httpBasic(basic -> basic.disable())
            .formLogin(form -> form.disable());

        return http.build();
    }
}