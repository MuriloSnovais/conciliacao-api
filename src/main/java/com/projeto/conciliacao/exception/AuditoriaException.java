package com.projeto.conciliacao.exception;

public class AuditoriaException extends RuntimeException {

    public AuditoriaException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}