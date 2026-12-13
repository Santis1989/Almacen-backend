
package ies.belgrano.almacen.service;

import ies.belgrano.almacen.model.Fiado;
import ies.belgrano.almacen.model.Pago;
import ies.belgrano.almacen.repository.FiadoRepository;
import ies.belgrano.almacen.repository.PagoRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
@Service
public class PagoService {

    private final PagoRepository pagoRepository;
    private final FiadoRepository fiadoRepository;
    private final MovimientoCajaService movimientoCajaService;

    public PagoService(
            PagoRepository pagoRepository,
            FiadoRepository fiadoRepository,
            MovimientoCajaService movimientoCajaService) {

        this.pagoRepository = pagoRepository;
        this.fiadoRepository = fiadoRepository;
        this.movimientoCajaService = movimientoCajaService;
    }


    // Registrar un pago de un fiado

    @Transactional
    public Pago registrarPago(
            Integer idFiado,
            BigDecimal importe,
            Map<Integer, BigDecimal> mediosPago) {


        // 1. Buscar el fiado

        Fiado fiado = fiadoRepository.buscarPorIdConBloqueo(idFiado)
                .orElseThrow(() ->
                        new IllegalArgumentException("El fiado no existe"));

        // 2. Validar el importe
        if (importe == null ||
                importe.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "El importe del pago debe ser mayor a cero");
        }

        if (importe.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException(
                    "El importe del pago no puede tener más de dos decimales");
        }


        // 3. Verificar que no supere la deuda
        if (importe.compareTo(fiado.getSaldo()) > 0) {
            throw new IllegalArgumentException(
                    "El pago no puede superar el saldo pendiente");
        }

        // 4. Descontar el pago del saldo
        BigDecimal nuevoSaldo = fiado.getSaldo().subtract(importe);
        fiado.setSaldo(nuevoSaldo);

        // 5. Actualizar el estado
        if (nuevoSaldo.compareTo(BigDecimal.ZERO) == 0) {
            fiado.setEstado("CANCELADO");
        } else {
            fiado.setEstado("PARCIAL");
        }

        // 6. Guardar el fiado actualizado
        fiadoRepository.save(fiado);


        // 7. Registrar el pago relacionado con el fiado
        Pago pago = new Pago();
        pago.setFiado(fiado);
        pago.setImporte(importe);

        Pago pagoGuardado = pagoRepository.saveAndFlush(pago);

// 8. Registrar el ingreso en Caja diaria
        movimientoCajaService.registrarMovimiento(
                null,
                "INGRESO",
                "PAGO_FIADO",
                importe,
                null,
                pagoGuardado.getIdPago(),
                "Cobro del fiado N° " + idFiado,
                mediosPago
        );

// 9. Devolver el pago registrado
        return pagoGuardado;

    }

    // Obtener el historial de pagos de un fiado
    @Transactional(readOnly = true)
    public List<Pago> obtenerPagosPorFiado(Integer idFiado) {
        return pagoRepository.findByFiado_IdFiadoOrderByFechaAsc(idFiado);
    }
}
