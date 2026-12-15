package com.carlosalbertoxw.jwt.api.contracts;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Datos para crear un producto nuevo. */
public record CreateProductRequest(
        @NotBlank(message = "name es obligatorio")
        @Size(max = 100, message = "name no puede superar los 100 caracteres")
        String name,

        @Size(max = 500, message = "description no puede superar los 500 caracteres")
        String description,

        // Mismo rango que las APIs PHP y .NET (contrato comun): sin maximo, un 1e999
        // seria un BigDecimal valido aqui, pero los clientes que leen el precio como
        // double no lo podrian representar.
        @NotNull(message = "price es obligatorio")
        @DecimalMin(value = "0", message = "price debe ser un número entre 0 y 1 000 000 000")
        @DecimalMax(value = "1000000000", message = "price debe ser un número entre 0 y 1 000 000 000")
        BigDecimal price) {}
