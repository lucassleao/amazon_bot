package com.seubot.amazonbot.model;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
public class Promocao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String titulo;
    private String asin;
    private BigDecimal precoAtual;
    private BigDecimal precoOriginal;
    private Integer percentualDesconto;
    private String linkAfiliado;
    private String imagemUrl;

    @Column(unique = true)
    private String hash;

    private boolean enviado = false;
    private LocalDateTime criadoEm = LocalDateTime.now();
}