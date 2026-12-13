
package ies.belgrano.almacen.repository;

import ies.belgrano.almacen.model.MedioPago;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MedioPagoRepository
        extends JpaRepository<MedioPago, Integer> {

    // Buscar todos los medios de pago habilitados
    List<MedioPago> findByActivoTrue();

    // Buscar un medio de pago por su nombre
    Optional<MedioPago> findByNombre(String nombre);

    // Buscar medios de pago según su tipo
    List<MedioPago> findByTipo(String tipo);
}
