
package ies.belgrano.almacen.dto;

import java.math.BigDecimal;
import java.util.Map;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;

public class PagoRequest {


    @NotNull(message = "El importe del pago es obligatorio")
    @DecimalMin(
            value = "0.01",
            message = "El importe del pago debe ser mayor a cero")

    @Digits(
            integer = 8,
            fraction = 2,
            message = "El importe debe tener como máximo 8 dígitos enteros y 2 decimales")

    private BigDecimal importe;


    // ID del medio de pago y monto correspondiente
    private Map<Integer, BigDecimal> mediosPago;

    public BigDecimal getImporte() {
        return importe;
    }

    public void setImporte(BigDecimal importe) {
        this.importe = importe;
    }

    public Map<Integer, BigDecimal> getMediosPago() {
        return mediosPago;
    }

    public void setMediosPago(
            Map<Integer, BigDecimal> mediosPago) {
        this.mediosPago = mediosPago;
    }
}
