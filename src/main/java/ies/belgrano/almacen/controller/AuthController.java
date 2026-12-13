
package ies.belgrano.almacen.controller;

import ies.belgrano.almacen.dto.LoginRequest;
import ies.belgrano.almacen.dto.LoginResponse;
import ies.belgrano.almacen.model.Usuario;
import ies.belgrano.almacen.service.AuthService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;



@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final SecurityContextRepository securityContextRepository;

    public AuthController(
            AuthService authService,
            SecurityContextRepository securityContextRepository) {

        this.authService = authService;
        this.securityContextRepository = securityContextRepository;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        Optional<Usuario> resultado =
                authService.verificarCredenciales(
                        request.getUsuario(),
                        request.getContrasena()
                );

        if (resultado.isEmpty()) {
            return ResponseEntity.status(401).build();
        }

        Usuario usuario = resultado.get();

        // Renovar la sesión para evitar reutilizar su identificador.
        httpRequest.getSession(true);
        httpRequest.changeSessionId();

        Authentication authentication =
                authService.crearAutenticacion(usuario);

        SecurityContext context =
                SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        // Guardar la autenticación en la sesión HTTP.
        securityContextRepository.saveContext(
                context,
                httpRequest,
                httpResponse
        );

// Renovar el token CSRF después del inicio de sesión.
        CsrfTokenRepository csrfRepository =
                CookieCsrfTokenRepository.withHttpOnlyFalse();

        csrfRepository.saveToken(null, httpRequest, httpResponse);

        CsrfToken nuevoToken =
                csrfRepository.generateToken(httpRequest);

        csrfRepository.saveToken(
                nuevoToken,
                httpRequest,
                httpResponse
        );


        LoginResponse respuesta = new LoginResponse(
                usuario.getIdUsuario(),
                usuario.getUsuario(),
                usuario.getNombreCompleto(),
                usuario.getRol()
        );

        return ResponseEntity.ok(respuesta);
    }

    @GetMapping("/me")
    public ResponseEntity<LoginResponse> usuarioActual(
            Authentication authentication) {

        if (authentication == null ||
                !authentication.isAuthenticated()) {
            return ResponseEntity.status(401).build();
        }

        return authService
                .buscarUsuarioAutenticado(authentication.getName())
                .map(usuario -> ResponseEntity.ok(
                        new LoginResponse(
                                usuario.getIdUsuario(),
                                usuario.getUsuario(),
                                usuario.getNombreCompleto(),
                                usuario.getRol()
                        )
                ))
                .orElseGet(() ->
                        ResponseEntity.status(401).build()
                );
    }


}
