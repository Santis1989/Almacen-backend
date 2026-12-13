package ies.belgrano.almacen.service;

import ies.belgrano.almacen.dto.ResumenCajaResponse;
import ies.belgrano.almacen.model.Caja;
import ies.belgrano.almacen.model.Usuario;
import ies.belgrano.almacen.model.MovimientoCaja;
import ies.belgrano.almacen.model.DetalleMovimientoPago;
import ies.belgrano.almacen.model.MedioPago;

import ies.belgrano.almacen.repository.CajaRepository;
import ies.belgrano.almacen.repository.MovimientoCajaRepository;
import ies.belgrano.almacen.repository.DetalleMovimientoPagoRepository;
import ies.belgrano.almacen.repository.MedioPagoRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.transaction.annotation.Propagation;
import ies.belgrano.almacen.dto.CierreCajaRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.LocalDateTime;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.dao.DataIntegrityViolationException;
@Service
public class CajaService {

    private final CajaRepository cajaRepository;
    private final UsuarioService usuarioService;
    private final MovimientoCajaRepository movimientoCajaRepository;
    private final DetalleMovimientoPagoRepository detalleMovimientoPagoRepository;
    private final MedioPagoRepository medioPagoRepository;

    public CajaService(
            CajaRepository cajaRepository,
            UsuarioService usuarioService,
            MovimientoCajaRepository movimientoCajaRepository,
            DetalleMovimientoPagoRepository detalleMovimientoPagoRepository,
            MedioPagoRepository medioPagoRepository
    ) {
        this.cajaRepository = cajaRepository;
        this.usuarioService = usuarioService;
        this.movimientoCajaRepository = movimientoCajaRepository;
        this.detalleMovimientoPagoRepository = detalleMovimientoPagoRepository;
        this.medioPagoRepository = medioPagoRepository;
    }

    // Obtener caja abierta
    public Optional<Caja> obtenerCajaAbierta() {
        return cajaRepository
                .findFirstByEstadoOrderByFechaAperturaDesc("ABIERTA");
    }
    // Obtener caja abierta con bloqueo transaccional
    @Transactional(
            propagation = Propagation.MANDATORY
    )
    public Optional<Caja> obtenerCajaAbiertaConBloqueo() {

        return cajaRepository
                .findFirstByEstadoOrderByFechaAperturaDescIdCajaDesc(
                        "ABIERTA"
                );
    }
    // Abrir caja
    @Transactional
    public Caja abrirCaja(BigDecimal saldoInicial) {

        // 1. Obtener el usuario autenticado
        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (authentication == null ||
                !authentication.isAuthenticated() ||
                "anonymousUser".equals(authentication.getPrincipal())) {

            throw new IllegalStateException(
                    "Debe iniciar sesión para abrir la caja"
            );
        }

        // 2. Buscar y validar el usuario
        Usuario usuario = usuarioService.buscarPorUsuario(
                authentication.getName()
        );

        if (usuario == null ||
                !Boolean.TRUE.equals(usuario.getActivo())) {

            throw new IllegalStateException(
                    "El usuario no existe o está deshabilitado"
            );
        }

        // 3. Validar el saldo inicial
        if (saldoInicial == null ||
                saldoInicial.compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                    "El saldo inicial no puede ser negativo"
            );
        }

        if (saldoInicial.stripTrailingZeros().scale() > 2) {

            throw new IllegalArgumentException(
                    "El saldo inicial no puede tener más de dos decimales"
            );
        }

        // 4. Verificar que no exista otra caja abierta
        if (obtenerCajaAbierta().isPresent()) {

            throw new IllegalStateException(
                    "Ya existe una caja abierta"
            );
        }

        // 5. Crear la caja
        Caja caja = new Caja();

        caja.setIdUsuarioApertura(usuario.getIdUsuario());
        caja.setSaldoInicial(saldoInicial);
        caja.setEstado("ABIERTA");

        // 6. Guardar y proteger contra aperturas simultáneas
        try {

            return cajaRepository.saveAndFlush(caja);

        } catch (DataIntegrityViolationException e) {

            if (e.getMostSpecificCause().getMessage() != null &&
                    e.getMostSpecificCause().getMessage()
                            .contains("uk_caja_abierta")) {

                throw new IllegalStateException(
                        "Ya existe una caja abierta", e
                );
            }

            throw e;
        }
    }

    @Transactional(readOnly = true)
    public ResumenCajaResponse obtenerResumenCaja() {

        Caja caja = obtenerCajaAbierta()
                .orElseThrow(() -> new IllegalStateException(
                        "No existe una caja abierta"
                ));

        return calcularResumenCaja(caja);
    }

    private ResumenCajaResponse calcularResumenCaja(Caja caja) {

        List<MovimientoCaja> movimientos =
                movimientoCajaRepository
                        .findByIdCajaOrderByFechaDesc(
                                caja.getIdCaja()
                        );

        BigDecimal totalIngresos = BigDecimal.ZERO;
        BigDecimal totalEgresos = BigDecimal.ZERO;

        Map<Integer, String> tiposMovimiento = new HashMap<>();
        Map<Integer, BigDecimal> importesMovimiento = new HashMap<>();

        List<Integer> idsMovimientos = new ArrayList<>();

        // Calcular ingresos y egresos generales
        for (MovimientoCaja movimiento : movimientos) {

            idsMovimientos.add(movimiento.getIdMovimiento());

            tiposMovimiento.put(
                    movimiento.getIdMovimiento(),
                    movimiento.getTipo()
            );

            importesMovimiento.put(
                    movimiento.getIdMovimiento(),
                    movimiento.getImporte()
            );

            if ("INGRESO".equals(movimiento.getTipo())) {

                totalIngresos = totalIngresos.add(
                        movimiento.getImporte()
                );

            } else if ("EGRESO".equals(movimiento.getTipo())) {

                totalEgresos = totalEgresos.add(
                        movimiento.getImporte()
                );

            } else {
                throw new IllegalStateException(
                        "Tipo de movimiento no válido"
                );
            }
        }

        // Obtener detalles de los medios de pago
        List<DetalleMovimientoPago> detalles =
                idsMovimientos.isEmpty()
                        ? List.of()
                        : detalleMovimientoPagoRepository
                        .findByIdMovimientoIn(idsMovimientos);

        Map<Integer, BigDecimal> ingresosPorMedio = new HashMap<>();
        Map<Integer, BigDecimal> egresosPorMedio = new HashMap<>();
        Map<Integer, BigDecimal> importesDetalle = new HashMap<>();

        // Agrupar importes por medio de pago
        for (DetalleMovimientoPago detalle : detalles) {

            String tipo = tiposMovimiento.get(
                    detalle.getIdMovimiento()
            );

            Integer idMedio = detalle.getIdMedioPago();

            importesDetalle.merge(
                    detalle.getIdMovimiento(),
                    detalle.getImporte(),
                    BigDecimal::add
            );

            if ("INGRESO".equals(tipo)) {

                ingresosPorMedio.merge(
                        idMedio,
                        detalle.getImporte(),
                        BigDecimal::add
                );

            } else if ("EGRESO".equals(tipo)) {

                egresosPorMedio.merge(
                        idMedio,
                        detalle.getImporte(),
                        BigDecimal::add
                );
            }
        }

        // Verificar que los detalles coincidan con cada movimiento
        for (Integer idMovimiento : idsMovimientos) {

            BigDecimal importe = importesMovimiento.get(idMovimiento);

            BigDecimal sumaDetalles = importesDetalle.getOrDefault(
                    idMovimiento,
                    BigDecimal.ZERO
            );

            if (importe.compareTo(sumaDetalles) != 0) {
                throw new IllegalStateException(
                        "Los medios de pago no coinciden con el movimiento N° "
                                + idMovimiento
                );
            }
        }

        List<MedioPago> mediosPago =
                medioPagoRepository.findAll();

        List<ResumenCajaResponse.ResumenMedioPago> resumenMedios =
                new ArrayList<>();

        BigDecimal ingresosEfectivo = BigDecimal.ZERO;
        BigDecimal egresosEfectivo = BigDecimal.ZERO;

        BigDecimal ingresosClasificados = BigDecimal.ZERO;
        BigDecimal egresosClasificados = BigDecimal.ZERO;

        // Construir resumen por cada medio de pago
        for (MedioPago medio : mediosPago) {

            BigDecimal ingresos = ingresosPorMedio.getOrDefault(
                    medio.getIdMedioPago(),
                    BigDecimal.ZERO
            );

            BigDecimal egresos = egresosPorMedio.getOrDefault(
                    medio.getIdMedioPago(),
                    BigDecimal.ZERO
            );

            BigDecimal total = ingresos.subtract(egresos);

            ingresosClasificados = ingresosClasificados.add(ingresos);
            egresosClasificados = egresosClasificados.add(egresos);

            if ("EFECTIVO".equals(medio.getTipo())) {

                ingresosEfectivo = ingresosEfectivo.add(ingresos);
                egresosEfectivo = egresosEfectivo.add(egresos);
            }

            resumenMedios.add(
                    new ResumenCajaResponse.ResumenMedioPago(
                            medio.getIdMedioPago(),
                            medio.getNombre(),
                            medio.getTipo(),
                            ingresos,
                            egresos,
                            total
                    )
            );
        }

        // Verificar que todos los medios estén identificados
        if (totalIngresos.compareTo(ingresosClasificados) != 0 ||
                totalEgresos.compareTo(egresosClasificados) != 0) {

            throw new IllegalStateException(
                    "Existen movimientos con medios de pago no identificados"
            );
        }

        // Calcular efectivo esperado
        BigDecimal saldoEsperado = caja.getSaldoInicial()
                .add(ingresosEfectivo)
                .subtract(egresosEfectivo);

        return new ResumenCajaResponse(
                caja.getIdCaja(),
                caja.getFechaApertura(),
                caja.getEstado(),
                caja.getSaldoInicial(),
                totalIngresos,
                totalEgresos,
                ingresosEfectivo,
                egresosEfectivo,
                saldoEsperado,
                resumenMedios
        );
    }
    // Realizar arqueo y cierre de caja
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Caja cerrarCaja(CierreCajaRequest request) {
        // 1. Obtener el usuario autenticado
        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (authentication == null ||
                !authentication.isAuthenticated() ||
                "anonymousUser".equals(authentication.getPrincipal())) {

            throw new IllegalStateException(
                    "Debe iniciar sesión para cerrar la caja"
            );
        }

        Usuario usuario = usuarioService.buscarPorUsuario(
                authentication.getName()
        );

        if (usuario == null ||
                !Boolean.TRUE.equals(usuario.getActivo())) {

            throw new IllegalStateException(
                    "El usuario no existe o está deshabilitado"
            );
        }

        // 2. Validar saldo real
        BigDecimal saldoReal = request.saldoReal();

        if (saldoReal == null ||
                saldoReal.compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                    "El saldo real no puede ser negativo"
            );
        }

        if (saldoReal.stripTrailingZeros().scale() > 2) {

            throw new IllegalArgumentException(
                    "El saldo real no puede tener más de dos decimales"
            );
        }
// 3. Obtener la caja abierta con bloqueo
        Caja caja = obtenerCajaAbiertaConBloqueo()
                .orElseThrow(() -> new IllegalStateException(
                        "No existe una caja abierta"
                ));

// Validar que corresponda a la caja solicitada
        if (!caja.getIdCaja().equals(request.idCaja())) {

            throw new IllegalStateException(
                    "La caja solicitada no coincide con la caja abierta"
            );
        }
        // 4. Calcular el resumen de la caja
        ResumenCajaResponse resumen = calcularResumenCaja(caja);

        BigDecimal saldoEsperado = resumen.saldoEsperado();

        // 5. Calcular la diferencia
        BigDecimal diferencia =
                saldoReal.subtract(saldoEsperado);

        String observaciones = request.observaciones();

        // 6. Solicitar observación si existe una diferencia
        if (diferencia.compareTo(BigDecimal.ZERO) != 0 &&
                (observaciones == null || observaciones.isBlank())) {

            throw new IllegalArgumentException(
                    "Debe ingresar una observación cuando exista "
                            + "una diferencia de caja"
            );
        }

        // 7. Registrar los datos del cierre
        caja.setSaldoEsperado(saldoEsperado);
        caja.setSaldoReal(saldoReal);
        caja.setDiferencia(diferencia);
        caja.setObservaciones(
                observaciones == null ? null : observaciones.trim()
        );

        caja.setIdUsuarioCierre(usuario.getIdUsuario());
        caja.setFechaCierre(LocalDateTime.now());
        caja.setEstado("CERRADA");

        // 8. Guardar el cierre
        return cajaRepository.save(caja);
    }


}
