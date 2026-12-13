package ies.belgrano.almacen.repository;

import ies.belgrano.almacen.model.Fiado;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
public interface FiadoRepository extends JpaRepository<Fiado, Integer> {

    boolean existsByVenta_IdVenta(Integer idVenta);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM Fiado f WHERE f.idFiado = :idFiado")
    Optional<Fiado> buscarPorIdConBloqueo(
            @Param("idFiado") Integer idFiado);

}