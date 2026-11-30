package com.projeto.conciliacao.dto;

public class LoteResponse {

    private int quantidadeRecebida;

    public LoteResponse(int quantidadeRecebida) {
        this.quantidadeRecebida = quantidadeRecebida;
    }

    public int getQuantidadeRecebida() { return quantidadeRecebida; }
}