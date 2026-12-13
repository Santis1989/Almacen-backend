
package ies.belgrano.almacen.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ies.belgrano.almacen.model.Usuario;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

	// Buscar usuario por ID
	Usuario findByIdUsuario(Integer idUsuario);

	// Buscar usuario por nombre de inicio de sesión
	Optional<Usuario> findByUsuario(String usuario);
}
