package com.projeto.conciliacao.dto;

import java.time.LocalDateTime;

public class InconsistenciaResponse {

    private final Long id;
    private final Long transacaoId;
    private final String identificadorTransacao;
    private final String tipoInconsistencia;
    private final String descricao;
    private final LocalDateTime dataIdentificacao;

    public InconsistenciaResponse(Long id, Long transacaoId, String identificadorTransacao,
                                  String tipoInconsistencia, String descricao,
                                  LocalDateTime dataIdentificacao) {
        this.id = id;
        this.transacaoId = transacaoId;
        this.identificadorTransacao = identificadorTransacao;
        this.tipoInconsistencia = tipoInconsistencia;
        this.descricao = descricao;
        this.dataIdentificacao = dataIdentificacao;
    }

    public Long getId() { return id; }
    public Long getTransacaoId() { return transacaoId; }
    public String getIdentificadorTransacao() { return identificadorTransacao; }
    public String getTipoInconsistencia() { return tipoInconsistencia; }
    public String getDescricao() { return descricao; }
    public LocalDateTime getDataIdentificacao() { return dataIdentificacao; }
}