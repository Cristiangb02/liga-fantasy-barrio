package com.fantasy.ligabarrio.repository;


import com.fantasy.ligabarrio.model.SuscripcionPush;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface SuscripcionPushRepository extends JpaRepository<SuscripcionPush, Long> {

    Optional<SuscripcionPush> findByEndpoint(String endpoint);

    List<SuscripcionPush> findByUsuarioId(Long usuarioId);

    @Transactional
    void deleteByEndpoint(String endpoint);
}