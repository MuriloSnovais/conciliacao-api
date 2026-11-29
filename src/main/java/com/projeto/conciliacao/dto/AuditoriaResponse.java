package com.projeto.conciliacao.dto;

import java.util.Map;

public class AuditoriaResponse {

    private int transacoesProcessadas;
    private int inconsistenciasIdentificadas;
    private Map<String, Integer> porTipo;

    public AuditoriaResponse(int transacoesProcessadas,
                             int inconsistenciasIdentificadas,
                             Map<String, Integer> porTipo) {
        this.transacoesProcessadas = transacoesProcessadas;
        this.inconsistenciasIdentificadas = inconsistenciasIdentificadas;
        this.porTipo = porTipo;
    }

    public int getTransacoesProcessadas() { return transacoesProcessadas; }
    public int getInconsistenciasIdentificadas() { return inconsistenciasIdentificadas; }
    public Map<String, Integer> getPorTipo() { return porTipo; }
}