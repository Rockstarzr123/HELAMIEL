package com.helamiel.helamiel.config;

import com.helamiel.helamiel.model.Usuario;
import com.helamiel.helamiel.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SecurityConfigTest {

    @Test
    void configuredAdministratorNameWithDifferentPasswordRemainsRegularUser() {
        UsuarioRepository repository = mock(UsuarioRepository.class);
        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        Usuario usuario = new Usuario("helamiel-admin", passwordEncoder.encode("different-password"),
                LocalDateTime.now(), true);
        when(repository.findByUsuario("helamiel-admin")).thenReturn(Optional.of(usuario));

        UserDetails userDetails = new SecurityConfig()
                .userDetailsService(repository, passwordEncoder, "helamiel-admin", "configured-password")
                .loadUserByUsername("helamiel-admin");

        assertEquals("ROLE_USER", userDetails.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void configuredAdministratorWithMatchingPasswordReceivesAdminRole() {
        UsuarioRepository repository = mock(UsuarioRepository.class);
        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        Usuario usuario = new Usuario("helamiel-admin", passwordEncoder.encode("configured-password"),
                LocalDateTime.now(), true);
        when(repository.findByUsuario("helamiel-admin")).thenReturn(Optional.of(usuario));

        UserDetails userDetails = new SecurityConfig()
                .userDetailsService(repository, passwordEncoder, "helamiel-admin", "configured-password")
                .loadUserByUsername("helamiel-admin");

        assertEquals("ROLE_ADMIN", userDetails.getAuthorities().iterator().next().getAuthority());
    }
}
