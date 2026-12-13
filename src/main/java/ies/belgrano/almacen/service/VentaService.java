
package ies.belgrano.almacen.service;

import ies.belgrano.almacen.dto.DetalleVentaRequest;
import ies.belgrano.almacen.dto.DetalleVentaResponse;
import ies.belgrano.almacen.exception.ResourceNotFoundException;
import ies.belgrano.almacen.model.Cliente;
import ies.belgrano.almacen.model.DetalleVenta;
import ies.belgrano.almacen.model.Producto;
import ies.belgrano.almacen.model.Venta;
import ies.belgrano.almacen.repository.ClienteRepository;
import ies.belgrano.almacen.repository.DetalleVentaRepository;
import ies.belgrano.almacen.repository.ProductoRepository;
import ies.belgrano.almacen.repository.VentaRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;



@Service
public class VentaService {

    private final VentaRepository ventaRepository;
    private final DetalleVentaRepository detalleVentaRepository;
    private final ProductoRepository productoRepository;
    private final ClienteRepository clienteRepository;

    private final MovimientoCajaService movimientoCajaService;
    private final FiadoService fiadoService;


    public VentaService(
            VentaRepository ventaRepository,
            DetalleVentaRepository detalleVentaRepository,
            ProductoRepository productoRepository,
            ClienteRepository clienteRepository,
            MovimientoCajaService movimientoCajaService,
            FiadoService fiadoService) {

        this.ventaRepository = ventaRepository;
        this.detalleVentaRepository = detalleVentaRepository;
        this.productoRepository = productoRepository;
        this.clienteRepository = clienteRepository;
        this.movimientoCajaService = movimientoCajaService;
        this.fiadoService = fiadoService;
    }


    // LISTAR TODAS LAS VENTAS
    @Transactional(readOnly = true)
    public List<Venta> listarTodas() {
        return ventaRepository.findAll();
    }

    // BUSCAR VENTA POR ID
    @Transactional(readOnly = true)
    public Optional<Venta> buscarPorId(Integer idVenta) {
        return ventaRepository.findById(idVenta);
    }

    // LISTAR DETALLES DE UNA VENTA
    @Transactional(readOnly = true)
    public List<DetalleVentaResponse> listarDetalles(Integer idVenta) {

        if (!ventaRepository.existsById(idVenta)) {
            throw new ResourceNotFoundException(
                    "Venta no encontrada: " + idVenta);
        }

        List<DetalleVenta> detalles = detalleVentaRepository.findByVenta_IdVenta(idVenta);

        List<DetalleVentaResponse> respuesta = new ArrayList<>();

        for (DetalleVenta detalle : detalles) {

            Producto producto = detalle.getProducto();

            DetalleVentaResponse dto = new DetalleVentaResponse(
                    detalle.getIdDetalle(),
                    producto.getIdProducto(),
                    producto.getNombre(),
                    detalle.getCantidad(),
                    detalle.getPrecio(),
                    detalle.getSubtotal());

            respuesta.add(dto);
        }

        return respuesta;
    }

    // REGISTRAR VENTA


    @Transactional
    public Venta registrarVenta(
            Venta venta,
            List<DetalleVentaRequest> detalles,
            Map<Integer, BigDecimal> mediosPago,
            String tipoVenta) {


        // Validar los datos generales

        if (tipoVenta == null || tipoVenta.isBlank()) {
            throw new IllegalArgumentException(
                    "Debe indicar el tipo de venta: CONTADO, FIADO o MIXTA.");
        }

        tipoVenta = tipoVenta.trim().toUpperCase();

        if (!tipoVenta.equals("CONTADO")
                && !tipoVenta.equals("FIADO")
                && !tipoVenta.equals("MIXTA")) {

            throw new IllegalArgumentException(
                    "Tipo de venta inválido. Debe ser CONTADO, FIADO o MIXTA.");
        }


        if (venta == null) {
            throw new IllegalArgumentException(
                    "Los datos de la venta son obligatorios.");
        }

        if (detalles == null || detalles.isEmpty()) {
            throw new IllegalArgumentException(
                    "La venta debe contener al menos un detalle.");
        }

        if (venta.getIdVenta() != null) {
            throw new IllegalArgumentException(
                    "No debe enviarse un identificador al registrar una venta nueva.");
        }

        // Buscar cliente, si fue indicado
        if (venta.getCliente() != null) {

            Integer idCliente = venta.getCliente().getIdCliente();

            if (idCliente == null) {
                throw new IllegalArgumentException(
                        "El identificador del cliente es obligatorio.");
            }

            Cliente cliente = clienteRepository.findById(idCliente)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Cliente no encontrado: " + idCliente));

            venta.setCliente(cliente);
        }

        // Porcentaje de descuento: 0% por defecto
        BigDecimal porcentajeDescuento = venta.getPorcentajeDescuento();

        if (porcentajeDescuento == null) {
            porcentajeDescuento = BigDecimal.ZERO;
        }

        if (porcentajeDescuento.compareTo(BigDecimal.ZERO) < 0
                || porcentajeDescuento.compareTo(
                new BigDecimal("100")) > 0) {

            throw new IllegalArgumentException(
                    "El porcentaje de descuento debe estar entre 0 y 100.");
        }

        porcentajeDescuento = porcentajeDescuento.setScale(2, RoundingMode.HALF_UP);

        // Preparar detalles y calcular subtotal
        List<DetalleVenta> detallesPreparados = new ArrayList<>();

        BigDecimal subtotalVenta = BigDecimal.ZERO;

        for (DetalleVentaRequest entrada : detalles) {

            // Validar producto y cantidad
            if (entrada == null
                    || entrada.getIdProducto() == null
                    || entrada.getIdProducto() <= 0
                    || entrada.getCantidad() == null
                    || entrada.getCantidad().signum() <= 0) {

                throw new IllegalArgumentException(
                        "Cada detalle debe tener un producto válido "
                                + "y una cantidad positiva.");
            }

            Producto producto = productoRepository
                    .findById(entrada.getIdProducto())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Producto no encontrado: "
                                    + entrada.getIdProducto()));

            // Validar precio
            if (producto.getPrecioVenta() == null
                    || producto.getPrecioVenta().signum() < 0) {

                throw new IllegalArgumentException(
                        "El producto no tiene un precio de venta válido.");
            }

            // Validar stock
            if (producto.getStock() == null
                    || !Double.isFinite(producto.getStock())) {

                throw new IllegalArgumentException(
                        "El producto no tiene un stock válido.");
            }

            // Validar cantidad: máximo 3 decimales
            BigDecimal cantidad;

            try {
                cantidad = entrada.getCantidad()
                        .setScale(3, RoundingMode.UNNECESSARY);
            } catch (ArithmeticException ex) {
                throw new IllegalArgumentException(
                        "La cantidad no puede tener más de 3 decimales significativos.");
            }

            if (cantidad.precision() > 12) {
                throw new IllegalArgumentException(
                        "La cantidad admite hasta 9 dígitos enteros.");
            }

            // Validar precio: máximo 2 decimales
            BigDecimal precio;

            try {
                precio = producto.getPrecioVenta()
                        .setScale(2, RoundingMode.UNNECESSARY);
            } catch (ArithmeticException ex) {
                throw new IllegalArgumentException(
                        "El precio del producto debe admitir como máximo 2 decimales.");
            }

            if (precio.precision() > 12) {
                throw new IllegalArgumentException(
                        "El precio del producto excede el rango admitido.");
            }

            // Calcular subtotal del detalle
            BigDecimal subtotalDetalle = cantidad.multiply(precio)
                    .setScale(2, RoundingMode.HALF_UP);

            if (subtotalDetalle.precision() > 12) {
                throw new IllegalArgumentException(
                        "El subtotal del detalle excede el rango admitido.");
            }

            subtotalVenta = subtotalVenta.add(subtotalDetalle);

            if (subtotalVenta.precision() > 12) {
                throw new IllegalArgumentException(
                        "El subtotal de la venta excede el rango admitido.");
            }

            // Actualizar stock
            double cantidadVendida = cantidad.doubleValue();
            double nuevoStock = producto.getStock() - cantidadVendida;

            if (!Double.isFinite(nuevoStock)) {
                throw new IllegalArgumentException(
                        "La cantidad excede el rango admitido para el stock.");
            }

            producto.setStock(nuevoStock);
            productoRepository.save(producto);

            // Preparar detalle
            DetalleVenta detalle = new DetalleVenta();

            detalle.setProducto(producto);
            detalle.setCantidad(cantidad);
            detalle.setPrecio(precio);
            detalle.setSubtotal(subtotalDetalle);

            detallesPreparados.add(detalle);
        }

        // Calcular descuento y total
        BigDecimal montoDescuento = subtotalVenta
                .multiply(porcentajeDescuento)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);

        BigDecimal total = subtotalVenta
                .subtract(montoDescuento)
                .setScale(2, RoundingMode.HALF_UP);

// Calcular el importe recibido
        BigDecimal importeRecibido = BigDecimal.ZERO;

        if (mediosPago != null) {
            for (Map.Entry<Integer, BigDecimal> medio : mediosPago.entrySet()) {

                if (medio.getKey() == null || medio.getKey() <= 0) {
                    throw new IllegalArgumentException(
                            "El medio de pago debe tener un ID válido.");
                }

                BigDecimal importe = medio.getValue();

                if (importe == null || importe.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new IllegalArgumentException(
                            "Los importes de los medios de pago deben ser positivos.");
                }

                if (importe.scale() > 2) {
                    throw new IllegalArgumentException(
                            "Los importes no pueden tener más de dos decimales.");
                }

                importeRecibido = importeRecibido.add(importe);
            }
        }

        switch (tipoVenta) {

            case "CONTADO":
                if (importeRecibido.compareTo(total) != 0) {
                    throw new IllegalArgumentException(
                            "En una venta al contado, el importe recibido debe coincidir con el total.");
                }
                break;

            case "FIADO":
                if (importeRecibido.compareTo(BigDecimal.ZERO) != 0) {
                    throw new IllegalArgumentException(
                            "Una venta fiada no debe registrar pagos iniciales.");
                }

                if (venta.getCliente() == null) {
                    throw new IllegalArgumentException(
                            "Una venta fiada debe tener un cliente registrado.");
                }
                break;

            case "MIXTA":
                if (venta.getCliente() == null) {
                    throw new IllegalArgumentException(
                            "Una venta mixta debe tener un cliente registrado.");
                }

                if (importeRecibido.compareTo(BigDecimal.ZERO) <= 0
                        || importeRecibido.compareTo(total) >= 0) {
                    throw new IllegalArgumentException(
                            "En una venta mixta, el importe recibido debe ser mayor que cero y menor que el total.");
                }
                break;
        }


        // Establecer importes calculados
        venta.setSubtotal(subtotalVenta.setScale(2, RoundingMode.HALF_UP));
        venta.setPorcentajeDescuento(porcentajeDescuento);
        venta.setMontoDescuento(montoDescuento);
        venta.setTotal(total);

        // Guardar venta con importes completos

        venta.setTipoVenta(tipoVenta);

        Venta ventaGuardada = ventaRepository.saveAndFlush(venta);



        // Guardar los detalles asociados
        for (DetalleVenta detalle : detallesPreparados) {
            detalle.setVenta(ventaGuardada);
            detalleVentaRepository.save(detalle);
        }


        BigDecimal importePendiente =
                total.subtract(importeRecibido);

        // Registrar en Caja el dinero recibido
        if (importeRecibido.compareTo(BigDecimal.ZERO) > 0) {

            movimientoCajaService.registrarMovimiento(
                    null,
                    "INGRESO",
                    "VENTA",
                    importeRecibido,
                    ventaGuardada.getIdVenta(),
                    null,
                    "Cobro de venta N° " + ventaGuardada.getIdVenta(),
                    mediosPago
            );
        }

        // Generar la deuda si corresponde
        if (importePendiente.compareTo(BigDecimal.ZERO) > 0) {

            fiadoService.crearDesdeVenta(
                    ventaGuardada,
                    importePendiente
            );
        }

        return ventaGuardada;
    }
}