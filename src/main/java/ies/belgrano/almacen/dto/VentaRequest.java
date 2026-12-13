
package ies.belgrano.almacen.dto;

import ies.belgrano.almacen.model.Venta;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.math.BigDecimal;
import java.util.Map;
import jakarta.validation.constraints.NotBlank;
public class VentaRequest {

    @NotNull(message = "Los datos de la venta son obligatorios.")
    private Venta venta;

    @NotEmpty(message = "La venta debe contener al menos un detalle.")
    @Valid
    private List<@NotNull DetalleVentaRequest> detalles;

    private Map<Integer, BigDecimal> mediosPago;


    @NotBlank(message = "Debe indicar el tipo de venta.")
    private String tipoVenta;


    public VentaRequest() {
    }

    public Venta getVenta() {
        return venta;
    }

    public void setVenta(Venta venta) {
        this.venta = venta;
    }

    public List<DetalleVentaRequest> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<DetalleVentaRequest> detalles) {
        this.detalles = detalles;
    }

    public Map<Integer, BigDecimal> getMediosPago() {
        return mediosPago;
    }

    public void setMediosPago(Map<Integer, BigDecimal> mediosPago) {
        this.mediosPago = mediosPago;
    }

    // NUEVO: getter
    public String getTipoVenta() {
        return tipoVenta;
    }

    // NUEVO: setter
    public void setTipoVenta(String tipoVenta) {
        this.tipoVenta = tipoVenta;
    }
}
