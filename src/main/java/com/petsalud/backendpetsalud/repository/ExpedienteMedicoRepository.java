package com.petsalud.backendpetsalud.repository;

import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExpedienteMedicoRepository extends JpaRepository<ExpedienteMedico, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("""
        select e from ExpedienteMedico e where
          (e.proximoControl between :desde and :hasta and coalesce(e.avisoControl, false) = false)
          or (e.proximaVacuna between :desde and :hasta and coalesce(e.avisoVacuna, false) = false)
          or (e.proximaDesparasitacion between :desde and :hasta and coalesce(e.avisoDesparasitacion, false) = false)
        order by e.id
        """)
    List<ExpedienteMedico> pendientes(
            @org.springframework.data.repository.query.Param("desde") java.time.LocalDate desde,
            @org.springframework.data.repository.query.Param("hasta") java.time.LocalDate hasta);

    List<ExpedienteMedico> findByMascotaId(Long mascotaId);
}
