package ies.belgrano.almacen.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record CierreCajaRequest(

        @NotNull(message = "Debe indicar la caja que desea cerrar")
        @Positive(message = "El identificador de caja debe ser positivo")
        Integer idCaja,

        @NotNull(message = "Debe ingresar el saldo real")
        @DecimalMin(
                value = "0.00",
                message = "El saldo real no puede ser negativo"
        )
        @Digits(integer = 10, fraction = 2)
        BigDecimal saldoReal,

        String observaciones

) {
}