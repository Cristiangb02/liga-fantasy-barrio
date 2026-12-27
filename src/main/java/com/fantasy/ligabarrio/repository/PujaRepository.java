package com.fantasy.ligabarrio.repository;

import com.fantasy.ligabarrio.model.Jugador;
import com.fantasy.ligabarrio.model.Puja;
import com.fantasy.ligabarrio.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PujaRepository extends JpaRepository<Puja, Long> {

    Optional<Puja> findByJugadorAndUsuario(Jugador jugador, Usuario usuario);
    List<Puja> findByJugador(Jugador jugador);
    List<Puja> findByUsuario(Usuario usuario);
    List<Puja> findByUsuarioId(Long usuarioId);
}