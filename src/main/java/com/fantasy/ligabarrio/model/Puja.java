package com.fantasy.ligabarrio.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Entity
@Table(uniqueConstraints = {
        @UniqueConstraint(columnNames = {"jugador_id", "usuario_id"})
})
public class Puja {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "jugador_id", nullable = false)
    private Jugador jugador;

    @ManyToOne
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    private int cantidad;
    private LocalDateTime fecha;

    public Puja() {
    }

    public Puja(Jugador jugador, Usuario usuario, int cantidad) {
        this.jugador = jugador;
        this.usuario = usuario;
        this.cantidad = cantidad;
        this.fecha = LocalDateTime.now(ZoneId.of("Europe/Madrid"));
    }

    public Long getId() { return id; }
    public Jugador getJugador() { return jugador; }
    public void setJugador(Jugador jugador) { this.jugador = jugador; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
}