
package ies.belgrano.almacen.repository;

import ies.belgrano.almacen.model.DetalleMovimientoPago;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DetalleMovimientoPagoRepository
        extends JpaRepository<DetalleMovimientoPago, Integer> {

    // Obtener los medios de pago de un movimiento
    List<DetalleMovimientoPago> findByIdMovimiento(
            Integer idMovimiento
    );

    // Obtener los detalles de todos los movimientos
    // realizados con un determinado medio de pago
    List<DetalleMovimientoPago> findByIdMedioPago(
            Integer idMedioPago
    );

    // Buscar los detalles de varios movimientos
    List<DetalleMovimientoPago> findByIdMovimientoIn(
            List<Integer> idsMovimientos
    );
}
