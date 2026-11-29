package com.projeto.conciliacao.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.projeto.conciliacao.entity.Transacao;

public interface TransacaoRepository extends JpaRepository<Transacao, Long> {
    boolean existsByIdentificadorTransacao(String identificadorTransacao);
}
