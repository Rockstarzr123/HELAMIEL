package com.helamiel.helamiel.controller;

import com.helamiel.helamiel.dto.LoginRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

/**
 * Controlador MVC de la pagina web de inicio de sesion.
 *
 * <p>Autentica mediante el {@link AuthenticationManager} de Spring Security,
 * conserva las autoridades asignadas al usuario y guarda el contexto en la
 * sesion HTTP.</p>
 */
@Controller
public class LoginController {

    private static final String ATRIBUTO_SESION_USUARIO = "usuarioLogueado";

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    public LoginController(AuthenticationManager authenticationManager) {
        this.authenticationManager = authenticationManager;
    }

    /**
     * Muestra el formulario de inicio de sesion.
     *
     * @param model modelo que alimenta la vista.
     * @return nombre de la vista de login.
     */
    @GetMapping("/login")
    public String mostrarLogin(Model model) {
        if (!model.containsAttribute("loginRequest")) {
            model.addAttribute("loginRequest", new LoginRequest());
        }
        return "login";
    }

    /**
     * Procesa el formulario de inicio de sesion.
     *
     * <p>Si las credenciales son correctas, guarda la autenticacion y el
     * nombre de usuario en la sesion HTTP y redirige al listado de productos. Si son
     * incorrectas, vuelve a mostrar el formulario con un mensaje de
     * error, sin revelar cual dato especifico fallo.</p>
     *
     * @param loginRequest credenciales capturadas en el formulario.
     * @param session sesion HTTP actual, usada para recordar al usuario.
     * @param model modelo que alimenta la vista en caso de error.
     * @return redireccion a /productos si el login es correcto, o la
     *         vista de login nuevamente si falla.
     */
    @PostMapping("/login")
    public String procesarLogin(@Valid @ModelAttribute("loginRequest") LoginRequest loginRequest,
                                BindingResult bindingResult, Model model,
                                HttpServletRequest request, HttpServletResponse response) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("mensajeError", "Ingresa el usuario y la contraseña para continuar.");
            model.addAttribute("loginRequest", loginRequest);
            return "login";
        }

        try {
            Authentication authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(
                            loginRequest.getUsuario().trim(), loginRequest.getPassword()));
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            session = request.getSession(true);
            session.setAttribute(ATRIBUTO_SESION_USUARIO, authentication.getName());
            SecurityContext securityContext = SecurityContextHolder.createEmptyContext();
            securityContext.setAuthentication(authentication);
            SecurityContextHolder.setContext(securityContext);
            securityContextRepository.saveContext(securityContext, request, response);
            return "redirect:/productos";
        } catch (AuthenticationException excepcion) {
            model.addAttribute("mensajeError", "Error en la autenticación.");
            model.addAttribute("loginRequest", loginRequest);
            return "login";
        }
    }

    /**
     * Cierra la sesion actual y redirige nuevamente al login.
     *
     * @param session sesion HTTP actual.
     * @return redireccion a la pagina de login.
     */
    @PostMapping("/logout")
    public String cerrarSesion(HttpSession session) {
        SecurityContextHolder.clearContext();
        session.invalidate();
        return "redirect:/login";
    }
}
