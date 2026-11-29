package com.projeto.conciliacao.exception;

public class TransacaoDuplicadaException extends RuntimeException {

    public TransacaoDuplicadaException(String identificador) {
        super("Ja existe transacao com o identificador: " + identificador);
    }
}