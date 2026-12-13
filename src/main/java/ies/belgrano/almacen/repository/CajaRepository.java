package ies.belgrano.almacen.repository;

import ies.belgrano.almacen.model.Caja;
import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface CajaRepository
        extends JpaRepository<Caja, Integer> {

    Optional<Caja> findFirstByEstadoOrderByFechaAperturaDesc(
            String estado
    );

    List<Caja> findAllByOrderByFechaAperturaDesc();

    // Buscar y bloquear la caja durante una transacción
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Caja> findFirstByEstadoOrderByFechaAperturaDescIdCajaDesc(
            String estado
    );
}