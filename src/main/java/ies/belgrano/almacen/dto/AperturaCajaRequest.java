package ies.belgrano.almacen.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;

import java.math.BigDecimal;

public record AperturaCajaRequest(

        @NotNull(message = "Debe ingresar el saldo inicial")
        @DecimalMin(
                value = "0.00",
                message = "El saldo inicial no puede ser negativo"
        )
        @Digits(
                integer = 10,
                fraction = 2,
                message = "El saldo inicial debe tener como máximo 10 enteros y 2 decimales"
        )
        BigDecimal saldoInicial

) {
}