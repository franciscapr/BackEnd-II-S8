package com.petsalud.backendpetsalud.entity;


import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "expedientes_medicos")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpedienteMedico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime fecha;

    private String descripcion;

    private String diagnostico;

    private String tratamiento;

    private String vacunaAplicada;

    @Column(length = 2000)
    private String resultadoLaboratorio;

    private java.time.LocalDate proximoControl;
    private java.time.LocalDate proximaVacuna;
    private java.time.LocalDate proximaDesparasitacion;

    @com.fasterxml.jackson.annotation.JsonIgnore
    private Boolean avisoControl;
    @com.fasterxml.jackson.annotation.JsonIgnore
    private Boolean avisoVacuna;
    @com.fasterxml.jackson.annotation.JsonIgnore
    private Boolean avisoDesparasitacion;

    // Relaciones
    @ManyToOne
    @JoinColumn(name = "mascota_id")
    private Mascota mascota;

    @ManyToOne
    @JoinColumn(name = "veterinario_id")
    private Usuario veterinario;
}
