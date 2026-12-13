
package ies.belgrano.almacen.service;

import ies.belgrano.almacen.model.Caja;
import ies.belgrano.almacen.model.MedioPago;
import ies.belgrano.almacen.model.MovimientoCaja;
import ies.belgrano.almacen.model.Usuario;

import ies.belgrano.almacen.repository.DetalleMovimientoPagoRepository;
import ies.belgrano.almacen.repository.MedioPagoRepository;
import ies.belgrano.almacen.repository.MovimientoCajaRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import ies.belgrano.almacen.repository.VentaRepository;
import ies.belgrano.almacen.repository.PagoRepository;
import ies.belgrano.almacen.model.DetalleMovimientoPago;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;



@Service
public class MovimientoCajaService {

    private final MovimientoCajaRepository movimientoRepository;
    private final CajaService cajaService;
    private final DetalleMovimientoPagoRepository detallePagoRepository;
    private final MedioPagoRepository medioPagoRepository;
    private final UsuarioService usuarioService;
    private final VentaRepository ventaRepository;
    private final PagoRepository pagoRepository;



    public MovimientoCajaService(
            MovimientoCajaRepository movimientoRepository,
            CajaService cajaService,
            DetalleMovimientoPagoRepository detallePagoRepository,
            MedioPagoRepository medioPagoRepository,
            UsuarioService usuarioService,
            VentaRepository ventaRepository,
            PagoRepository pagoRepository) {

        this.movimientoRepository = movimientoRepository;
        this.cajaService = cajaService;
        this.detallePagoRepository = detallePagoRepository;
        this.medioPagoRepository = medioPagoRepository;
        this.usuarioService = usuarioService;
        this.ventaRepository = ventaRepository;
        this.pagoRepository = pagoRepository;
    }


    // Consultar movimientos de una caja
    @Transactional(readOnly = true)
    public List<MovimientoCaja> listarPorCaja(Integer idCaja) {
        return movimientoRepository
                .findByIdCajaOrderByFechaDesc(idCaja);
    }

    // Consultar la caja abierta, si existe
    @Transactional(readOnly = true)
    public Optional<Caja> obtenerCajaActual() {
        return cajaService.obtenerCajaAbierta();
    }

    @Transactional
    public MovimientoCaja registrarMovimiento(
            Integer idUsuario,
            String tipo,
            String origen,
            BigDecimal importe,
            Integer idVenta,
            Integer idPago,
            String descripcion,
            Map<Integer, BigDecimal> mediosPago) {


// 1. Obtener el usuario autenticado
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null ||
                !authentication.isAuthenticated() ||
                "anonymousUser".equals(authentication.getPrincipal())) {

            throw new IllegalStateException(
                    "Debe iniciar sesión para registrar movimientos");
        }


        String nombreUsuario = authentication.getName();

        Usuario usuario = usuarioService.buscarPorUsuario(nombreUsuario);

        if (usuario == null) {
            throw new IllegalStateException(
                    "No se encontró el usuario autenticado");
        }

// Obtener el ID real del usuario que inició sesión
        idUsuario = usuario.getIdUsuario();


        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            throw new IllegalStateException(
                    "El usuario autenticado está deshabilitado");
        }




        if (usuario == null) {
            throw new IllegalArgumentException(
                    "No existe el usuario: " + idUsuario);
        }

        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            throw new IllegalArgumentException(
                    "El usuario está deshabilitado");
        }

        // 2. Validar importe
        if (importe == null ||
                importe.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "El importe debe ser mayor a cero");
        }

        // Validar que el importe tenga como máximo dos decimales
        if (importe.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException(
                    "El importe no puede tener más de dos decimales");
        }

        // 3. Validar tipo
        if (!"INGRESO".equals(tipo) &&
                !"EGRESO".equals(tipo)) {
            throw new IllegalArgumentException(
                    "El tipo debe ser INGRESO o EGRESO");
        }

        // 4. Validar medios de pago
        if (mediosPago == null || mediosPago.isEmpty()) {
            throw new IllegalArgumentException(
                    "Debe indicar al menos un medio de pago");
        }

        BigDecimal totalMedios = BigDecimal.ZERO;


        for (BigDecimal monto : mediosPago.values()) {

            // Validar importe positivo
            if (monto == null ||
                    monto.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException(
                        "Cada medio de pago debe tener un importe positivo");
            }

            // Validar máximo dos decimales
            if (monto.stripTrailingZeros().scale() > 2) {
                throw new IllegalArgumentException(
                        "Los medios de pago no pueden tener más de dos decimales");
            }

            totalMedios = totalMedios.add(monto);
        }


        if (totalMedios.compareTo(importe) != 0) {
            throw new IllegalArgumentException(
                    "La suma de los medios de pago no coincide con el importe");
        }

        // 5. Validar origen
        if (!"VENTA".equals(origen) &&
                !"PAGO_FIADO".equals(origen) &&
                !"GASTO".equals(origen) &&
                !"RETIRO".equals(origen) &&
                !"INGRESO_MANUAL".equals(origen) &&
                !"AJUSTE".equals(origen)) {

            throw new IllegalArgumentException(
                    "El origen del movimiento no es válido");
        }

        // 6. Validar identificadores
        if ("VENTA".equals(origen) && idVenta == null) {
            throw new IllegalArgumentException(
                    "Debe indicar el ID de la venta");
        }

        if ("PAGO_FIADO".equals(origen) && idPago == null) {
            throw new IllegalArgumentException(
                    "Debe indicar el ID del pago de fiado");
        }

        if (idVenta != null && idPago != null) {
            throw new IllegalArgumentException(
                    "Un movimiento no puede tener venta y pago a la vez");
        }

        if (!"VENTA".equals(origen) && idVenta != null) {
            throw new IllegalArgumentException(
                    "El ID de venta no corresponde a este origen");
        }

        if (!"PAGO_FIADO".equals(origen) && idPago != null) {
            throw new IllegalArgumentException(
                    "El ID de pago no corresponde a este origen");
        }

        // 7. Evitar duplicaciones
        if (idVenta != null &&
                movimientoRepository.existsByIdVenta(idVenta)) {

            throw new IllegalStateException(
                    "Esta venta ya tiene un movimiento registrado");
        }

        if (idPago != null &&
                movimientoRepository.existsByIdPago(idPago)) {

            throw new IllegalStateException(
                    "Este pago de fiado ya tiene un movimiento registrado");
        }

        // 8. Validar medios de pago activos
        for (Integer idMedioPago : mediosPago.keySet()) {

            if (idMedioPago == null) {
                throw new IllegalArgumentException(
                        "El ID del medio de pago es obligatorio");
            }

            MedioPago medioPago = medioPagoRepository
                    .findById(idMedioPago)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "No existe el medio de pago: " + idMedioPago));

            if (!Boolean.TRUE.equals(medioPago.getActivo())) {
                throw new IllegalArgumentException(
                        "El medio de pago está deshabilitado: "
                                + medioPago.getNombre());
            }
        }

        // 9. Validar relación entre origen y tipo
        if (("VENTA".equals(origen) ||
                "PAGO_FIADO".equals(origen) ||
                "INGRESO_MANUAL".equals(origen))
                && !"INGRESO".equals(tipo)) {

            throw new IllegalArgumentException(
                    "Este origen debe registrarse como INGRESO");
        }

        if (("GASTO".equals(origen) ||
                "RETIRO".equals(origen))
                && !"EGRESO".equals(tipo)) {

            throw new IllegalArgumentException(
                    "Este origen debe registrarse como EGRESO");
        }


        // 10. Verificar que la venta exista
        if ("VENTA".equals(origen)) {

            if (!ventaRepository.existsById(idVenta)) {
                throw new IllegalArgumentException(
                        "No existe la venta con ID: " + idVenta);
            }
        }

        // 11. Verificar que el pago de fiado exista
        if ("PAGO_FIADO".equals(origen)) {

            if (!pagoRepository.existsById(idPago)) {
                throw new IllegalArgumentException(
                        "No existe el pago de fiado con ID: " + idPago);
            }
        }

// 12. Obtener la caja abierta con bloqueo, si existe
        Integer idCajaActual = cajaService.obtenerCajaAbiertaConBloqueo()
                .map(Caja::getIdCaja)
                .orElse(null);

        // 13. Crear el movimiento
        MovimientoCaja movimiento = new MovimientoCaja();

        movimiento.setIdCaja(idCajaActual);
        movimiento.setIdUsuario(idUsuario);
        movimiento.setTipo(tipo);
        movimiento.setOrigen(origen);
        movimiento.setImporte(importe);
        movimiento.setIdVenta(idVenta);
        movimiento.setIdPago(idPago);
        movimiento.setDescripcion(descripcion);

        // 14. Guardar el movimiento
        MovimientoCaja movimientoGuardado =
                movimientoRepository.saveAndFlush(movimiento);

        // 15. Guardar los medios de pago
        for (Map.Entry<Integer, BigDecimal> entrada
                : mediosPago.entrySet()) {

            DetalleMovimientoPago detalle =
                    new DetalleMovimientoPago();

            detalle.setIdMovimiento(
                    movimientoGuardado.getIdMovimiento());

            detalle.setIdMedioPago(entrada.getKey());
            detalle.setImporte(entrada.getValue());

            detallePagoRepository.save(detalle);
        }

        // 16. Devolver el movimiento registrado
        return movimientoGuardado;

    }
}
