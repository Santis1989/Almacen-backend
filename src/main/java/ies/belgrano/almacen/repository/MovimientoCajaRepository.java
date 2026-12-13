
package ies.belgrano.almacen.repository;

import ies.belgrano.almacen.model.MovimientoCaja;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MovimientoCajaRepository
        extends JpaRepository<MovimientoCaja, Integer> {

    // Buscar todos los movimientos de una caja
    List<MovimientoCaja> findByIdCajaOrderByFechaDesc(
            Integer idCaja
    );

    // Buscar movimientos según su origen
    List<MovimientoCaja> findByIdCajaAndOrigen(
            Integer idCaja,
            String origen
    );

    // Buscar movimientos según su tipo
    List<MovimientoCaja> findByIdCajaAndTipo(
            Integer idCaja,
            String tipo
    );

    // Verificar si una venta ya tiene movimiento de caja
    boolean existsByIdVenta(Integer idVenta);

    // Verificar si un pago de fiado ya tiene movimiento de caja
    boolean existsByIdPago(Integer idPago);

}
