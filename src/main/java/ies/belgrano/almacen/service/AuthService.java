
package ies.belgrano.almacen.service;

import ies.belgrano.almacen.model.Usuario;
import ies.belgrano.almacen.repository.UsuarioRepository;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder) {

        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public Optional<Usuario> verificarCredenciales(
            String nombreUsuario,
            String contrasena) {

        if (nombreUsuario == null || contrasena == null) {
            return Optional.empty();
        }

        Optional<Usuario> resultado =
                usuarioRepository.findByUsuario(nombreUsuario);

        if (resultado.isEmpty()) {
            return Optional.empty();
        }

        Usuario usuario = resultado.get();

        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            return Optional.empty();
        }

        if (!passwordEncoder.matches(
                contrasena, usuario.getContrasena())) {
            return Optional.empty();
        }

        return Optional.of(usuario);
    }

    public Authentication crearAutenticacion(Usuario usuario) {

        String rol = usuario.getRol().toUpperCase();

        Authentication authentication =
                new UsernamePasswordAuthenticationToken(
                        usuario.getUsuario(),
                        null,
                        List.of(
                                new SimpleGrantedAuthority(
                                        "ROLE_" + rol
                                )
                        )
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        return authentication;
    }

    public Optional<Usuario> buscarUsuarioAutenticado(
            String nombreUsuario) {

        if (nombreUsuario == null ||
                nombreUsuario.isBlank()) {
            return Optional.empty();
        }

        return usuarioRepository.findByUsuario(nombreUsuario)
                .filter(usuario ->
                        Boolean.TRUE.equals(usuario.getActivo())
                );
    }


}
