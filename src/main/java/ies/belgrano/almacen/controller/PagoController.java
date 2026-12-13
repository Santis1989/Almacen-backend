
package ies.belgrano.almacen.controller;

import ies.belgrano.almacen.dto.PagoRequest;
import ies.belgrano.almacen.model.Pago;
import ies.belgrano.almacen.service.PagoService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import jakarta.validation.Valid;
import ies.belgrano.almacen.dto.PagoResponse;
@RestController
@RequestMapping("/api/fiados")
public class PagoController {

    private final PagoService pagoService;

    public PagoController(PagoService pagoService) {
        this.pagoService = pagoService;
    }

    // POST - Registrar un pago de un fiado

    @PostMapping("/{idFiado}/pagos")
    public ResponseEntity<PagoResponse> registrarPago(
            @PathVariable Integer idFiado,
            @Valid @RequestBody PagoRequest request) {

        Pago pago = pagoService.registrarPago(
                idFiado,
                request.getImporte(),
                request.getMediosPago()
        );


        PagoResponse respuesta = new PagoResponse(
                pago.getIdPago(),
                idFiado,
                pago.getFecha(),
                pago.getImporte()
        );


        return ResponseEntity.status(201).body(respuesta);
    }


    // GET - Consultar historial de pagos

    @GetMapping("/{idFiado}/pagos")
    public ResponseEntity<List<PagoResponse>> obtenerPagos(
            @PathVariable Integer idFiado) {

        List<PagoResponse> respuestas = pagoService
                .obtenerPagosPorFiado(idFiado)
                .stream()

                .map(pago -> new PagoResponse(
                        pago.getIdPago(),
                        idFiado,
                        pago.getFecha(),
                        pago.getImporte()
                ))

                .toList();

        return ResponseEntity.ok(respuestas);
    }

}
