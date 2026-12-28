package com.fantasy.ligabarrio.model;

import jakarta.persistence.*;
import java.util.List;

@Entity
public class Equipo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private Usuario usuario;

    @ManyToOne
    private Jornada jornada;

    @ManyToMany
    private List<Jugador> jugadoresAlineados;

    @ManyToOne
    @JoinColumn(name = "capitan_id", nullable = true)
    private Jugador capitan;

    private int puntosTotalesJornada;
    private boolean reclamado;

    public Equipo() {
    }

    public Equipo(Usuario usuario, Jornada jornada) {
        this.usuario = usuario;
        this.jornada = jornada;
        this.reclamado = false;
    }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public Jornada getJornada() { return jornada; }
    public void setJornada(Jornada jornada) { this.jornada = jornada; }
    public List<Jugador> getJugadoresAlineados() { return jugadoresAlineados; }
    public void setJugadoresAlineados(List<Jugador> jugadoresAlineados) { this.jugadoresAlineados = jugadoresAlineados; }
    public Jugador getCapitan() { return capitan; }
    public void setCapitan(Jugador capitan) { this.capitan = capitan; }
    public int getPuntosTotalesJornada() { return puntosTotalesJornada; }
    public void setPuntosTotalesJornada(int puntosTotalesJornada) { this.puntosTotalesJornada = puntosTotalesJornada; }
    public boolean isReclamado() { return reclamado; }
    public void setReclamado(boolean reclamado) { this.reclamado = reclamado; }
}