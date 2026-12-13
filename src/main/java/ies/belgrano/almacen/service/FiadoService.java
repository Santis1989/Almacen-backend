
package ies.belgrano.almacen.service;

import ies.belgrano.almacen.model.Cliente;
import ies.belgrano.almacen.model.Fiado;
import ies.belgrano.almacen.repository.ClienteRepository;
import ies.belgrano.almacen.repository.FiadoRepository;
import ies.belgrano.almacen.repository.PagoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import ies.belgrano.almacen.model.Venta;


@Service
public class FiadoService {

    private final FiadoRepository fiadoRepository;
    private final ClienteRepository clienteRepository;
    private final PagoRepository pagoRepository;

    public FiadoService(
            FiadoRepository fiadoRepository,
            ClienteRepository clienteRepository,
            PagoRepository pagoRepository) {

        this.fiadoRepository = fiadoRepository;
        this.clienteRepository = clienteRepository;
        this.pagoRepository = pagoRepository;
    }

    // Listar todos los fiados
    @Transactional(readOnly = true)
    public List<Fiado> listarTodos() {
        return fiadoRepository.findAll();
    }

    // Buscar fiado por ID
    @Transactional(readOnly = true)
    public Optional<Fiado> buscarPorId(Integer id) {
        return fiadoRepository.findById(id);
    }

    // Crear un nuevo fiado
    @Transactional
    public Fiado guardar(Fiado fiado) {

        validarImportes(fiado);
        validarCliente(fiado);
        actualizarEstado(fiado);

        return fiadoRepository.save(fiado);
    }

    @Transactional
    public Fiado crearDesdeVenta(
            Venta venta,
            BigDecimal importePendiente) {


        if (venta == null || venta.getIdVenta() == null) {
            throw new IllegalArgumentException(
                    "La venta debe estar registrada.");
        }

        if (fiadoRepository.existsByVenta_IdVenta(
                venta.getIdVenta())) {

            throw new IllegalArgumentException(
                    "La venta N° " + venta.getIdVenta()
                            + " ya tiene un fiado registrado.");
        }

        if (venta.getCliente() == null) {
            throw new IllegalArgumentException(
                    "La venta debe tener un cliente.");
        }

        if (importePendiente == null
                || importePendiente.compareTo(BigDecimal.ZERO) <= 0
                || venta.getTotal() == null
                || importePendiente.compareTo(venta.getTotal()) > 0) {

            throw new IllegalArgumentException(
                    "El importe pendiente debe ser mayor a cero "
                            + "y no superar el total de la venta.");
        }

        Fiado fiado = new Fiado();

        fiado.setVenta(venta);
        fiado.setCliente(venta.getCliente());
        fiado.setMontoTotal(importePendiente);
        fiado.setSaldo(importePendiente);

        return guardar(fiado);
    }
    // Actualizar un fiado existente
    @Transactional
    public Fiado actualizar(Integer id, Fiado fiado) {

        validarImportes(fiado);
        validarCliente(fiado);

        Fiado existente = fiadoRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Fiado no encontrado"));


        if (existente.getVenta() != null) {
            throw new IllegalStateException(
                    "No se puede modificar directamente un fiado asociado a una venta. " +
                            "Utilice el módulo de pagos para actualizar su saldo.");
        }

        if (pagoRepository.existsByFiado_IdFiado(id)) {
            throw new IllegalStateException(
                    "No se puede modificar directamente un fiado con pagos registrados. " +
                            "Utilice el módulo de pagos para actualizar su saldo.");
        }


        // Asignar el cliente validado
        existente.setCliente(fiado.getCliente());

        // Actualizar fecha si corresponde
        if (fiado.getFecha() != null) {
            existente.setFecha(fiado.getFecha());
        }

        existente.setMontoTotal(fiado.getMontoTotal());
        existente.setSaldo(fiado.getSaldo());

        actualizarEstado(existente);

        return fiadoRepository.save(existente);
    }

    // Validar los importes
    private void validarImportes(Fiado fiado) {

        if (fiado == null) {
            throw new IllegalArgumentException(
                    "Los datos del fiado son obligatorios");
        }

        if (fiado.getMontoTotal() == null ||
                fiado.getMontoTotal().compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "El monto total debe ser mayor a cero");
        }

        if (fiado.getSaldo() == null ||
                fiado.getSaldo().compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                    "El saldo no puede ser negativo");
        }

        if (fiado.getSaldo().compareTo(fiado.getMontoTotal()) > 0) {

            throw new IllegalArgumentException(
                    "El saldo no puede superar el monto total");
        }
    }

    // Validar que el cliente exista
    private void validarCliente(Fiado fiado) {

        if (fiado.getCliente() == null ||
                fiado.getCliente().getIdCliente() == null) {

            throw new IllegalArgumentException(
                    "Debe seleccionar un cliente");
        }

        Integer idCliente = fiado.getCliente().getIdCliente();

        Cliente cliente = clienteRepository.findById(idCliente)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "El cliente indicado no existe"));

        fiado.setCliente(cliente);
    }

    // Eliminar un fiado


    @Transactional
    public void eliminar(Integer id) {

        Fiado fiado = fiadoRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "El fiado no existe"));

        // Proteger fiados asociados a ventas
        if (fiado.getVenta() != null) {
            throw new IllegalStateException(
                    "No se puede eliminar un fiado asociado a una venta.");
        }

        // Proteger fiados con pagos registrados
        if (pagoRepository.existsByFiado_IdFiado(id)) {
            throw new IllegalStateException(
                    "No se puede eliminar un fiado que tiene pagos registrados.");
        }

        fiadoRepository.delete(fiado);
    }


    // Calcular el estado del fiado
    private void actualizarEstado(Fiado fiado) {

        if (fiado.getSaldo().compareTo(BigDecimal.ZERO) == 0) {

            fiado.setEstado("CANCELADO");

        } else if (fiado.getSaldo().compareTo(
                fiado.getMontoTotal()) < 0) {

            fiado.setEstado("PARCIAL");

        } else {

            fiado.setEstado("PENDIENTE");
        }
    }
}
