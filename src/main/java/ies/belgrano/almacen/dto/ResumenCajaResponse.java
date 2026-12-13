package ies.belgrano.almacen.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ResumenCajaResponse(

        Integer idCaja,
        LocalDateTime fechaApertura,
        String estado,

        BigDecimal saldoInicial,

        BigDecimal totalIngresos,
        BigDecimal totalEgresos,

        BigDecimal ingresosEfectivo,
        BigDecimal egresosEfectivo,

        BigDecimal saldoEsperado,

        List<ResumenMedioPago> mediosPago

) {

    public record ResumenMedioPago(

            Integer idMedioPago,
            String nombre,
            String tipo,
            BigDecimal ingresos,
            BigDecimal egresos,
            BigDecimal total

    ) {
    }
}