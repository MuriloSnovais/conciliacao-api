package com.projeto.conciliacao.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "logs_inconsistencias")
public class LogInconsistencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transacao_id", nullable = false)
    private Long transacaoId;

    @Column(name = "identificador_transacao", nullable = false)
    private String identificadorTransacao;

    @Column(name = "tipo_inconsistencia", nullable = false)
    private String tipoInconsistencia;

    @Column(nullable = false)
    private String descricao;

    @Column(name = "data_identificacao", nullable = false)
    private LocalDateTime dataIdentificacao;

    public LogInconsistencia() {
    }

    public Long getId() { return id; }
    public Long getTransacaoId() { return transacaoId; }
    public String getIdentificadorTransacao() { return identificadorTransacao; }
    public String getTipoInconsistencia() { return tipoInconsistencia; }
    public String getDescricao() { return descricao; }
    public LocalDateTime getDataIdentificacao() { return dataIdentificacao; }
}