package ies.belgrano.almacen.controller;

import ies.belgrano.almacen.model.Caja;
import ies.belgrano.almacen.service.CajaService;
import ies.belgrano.almacen.dto.ResumenCajaResponse;
import ies.belgrano.almacen.dto.CierreCajaRequest;
import ies.belgrano.almacen.dto.AperturaCajaRequest;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/cajas")
public class CajaController {

    private final CajaService cajaService;

    public CajaController(CajaService cajaService) {
        this.cajaService = cajaService;
    }

    // Obtener caja abierta
    @GetMapping("/abierta")
    public ResponseEntity<Caja> obtenerCajaAbierta() {

        return cajaService.obtenerCajaAbierta()
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    // Abrir caja
    @PostMapping("/abrir")
    public ResponseEntity<?> abrirCaja(
            @Valid @RequestBody AperturaCajaRequest request) {

        try {

            Caja caja = cajaService.abrirCaja(
                    request.saldoInicial()
            );

            return ResponseEntity.ok(caja);

        } catch (IllegalArgumentException e) {

            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));

        } catch (IllegalStateException e) {

            return ResponseEntity.status(409)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    // Obtener resumen de la caja abierta
    @GetMapping("/resumen")
    public ResponseEntity<?> obtenerResumenCaja() {

        try {

            ResumenCajaResponse resumen =
                    cajaService.obtenerResumenCaja();

            return ResponseEntity.ok(resumen);

        } catch (IllegalStateException e) {

            return ResponseEntity.status(409)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    // Realizar cierre de caja
    @PostMapping("/cerrar")
    public ResponseEntity<?> cerrarCaja(
            @Valid @RequestBody CierreCajaRequest request) {

        try {

            Caja caja = cajaService.cerrarCaja(request);

            return ResponseEntity.ok(caja);

        } catch (IllegalArgumentException e) {

            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));

        } catch (IllegalStateException e) {

            return ResponseEntity.status(409)
                    .body(Map.of("error", e.getMessage()));
        }
    }
}