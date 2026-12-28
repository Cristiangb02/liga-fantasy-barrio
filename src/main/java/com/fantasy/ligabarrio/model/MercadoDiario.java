package com.fantasy.ligabarrio.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "mercado_diario")
public class MercadoDiario {

    @Id
    private Long id;

    private LocalDate fecha;

    private long desplazamiento;

    @Column(name = "ids_jugadores", length = 2000)
    private String idsJugadores;

    public MercadoDiario() {
    }

    public MercadoDiario(Long id, LocalDate fecha, long desplazamiento, String idsJugadores) {
        this.id = id;
        this.fecha = fecha;
        this.desplazamiento = desplazamiento;
        this.idsJugadores = idsJugadores;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public long getDesplazamiento() {
        return desplazamiento;
    }

    public void setDesplazamiento(long desplazamiento) {
        this.desplazamiento = desplazamiento;
    }

    public String getIdsJugadores() {
        return idsJugadores;
    }

    public void setIdsJugadores(String idsJugadores) {
        this.idsJugadores = idsJugadores;
    }
}