package ies.belgrano.almacen.service;

import java.util.List;
import org.springframework.stereotype.Service;
import ies.belgrano.almacen.model.Usuario;
import ies.belgrano.almacen.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
@Service
public class UsuarioService {
	public Usuario buscarPorId(Integer id) {
	    return usuarioRepository.findByIdUsuario(id);
	}


    public Usuario buscarPorUsuario(String nombreUsuario) {

        return usuarioRepository.findByUsuario(nombreUsuario)
                .orElse(null);
    }

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder) {

        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<Usuario> listarTodos() {
        return usuarioRepository.findAll();
    }


    public Usuario guardar(Usuario usuario) {

        if (usuario.getIdUsuario() != null) {
            throw new IllegalArgumentException(
                    "Este método solamente permite crear usuarios nuevos");
        }

        String contrasena = usuario.getContrasena();

        if (contrasena == null || contrasena.isBlank()) {
            throw new IllegalArgumentException(
                    "La contraseña es obligatoria");
        }

        usuario.setContrasena(
                passwordEncoder.encode(contrasena)
        );

        return usuarioRepository.save(usuario);
    }

}
