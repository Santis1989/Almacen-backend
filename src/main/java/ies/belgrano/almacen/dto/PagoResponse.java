
package ies.belgrano.almacen.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PagoResponse {

    private Integer idPago;
    private Integer idFiado;
    private LocalDateTime fecha;
    private BigDecimal importe;

    public PagoResponse(
            Integer idPago,
            Integer idFiado,
            LocalDateTime fecha,
            BigDecimal importe) {

        this.idPago = idPago;
        this.idFiado = idFiado;
        this.fecha = fecha;
        this.importe = importe;
    }

    public Integer getIdPago() {
        return idPago;
    }

    public Integer getIdFiado() {
        return idFiado;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public BigDecimal getImporte() {
        return importe;
    }
}
