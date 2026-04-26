package com.seubot.amazonbot.repository;

import com.seubot.amazonbot.model.Promocao;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PromocaoRepository extends JpaRepository<Promocao, Long> {

    boolean existsByHash(String hash);
    List<Promocao> findByEnviadoFalse();
}