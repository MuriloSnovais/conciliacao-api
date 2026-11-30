package com.projeto.conciliacao.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.projeto.conciliacao.dto.TransacaoRequest;
import com.projeto.conciliacao.dto.TransacaoResponse;
import com.projeto.conciliacao.entity.Transacao;
import com.projeto.conciliacao.exception.TransacaoDuplicadaException;
import com.projeto.conciliacao.repository.TransacaoRepository;
import com.projeto.conciliacao.dto.LoteResponse;

import jakarta.persistence.EntityManager;


@Service
public class TransacaoService {
private final TransacaoRepository repository;
private final EntityManager entityManager;

public TransacaoService(TransacaoRepository repository, EntityManager entityManager) {
    this.repository = repository;
    this.entityManager = entityManager;
}

    @Transactional
    public TransacaoResponse cadastrar(TransacaoRequest request) {
        if (repository.existsByIdentificadorTransacao(request.getIdentificadorTransacao())) {
            throw new TransacaoDuplicadaException(request.getIdentificadorTransacao());
        }
        Transacao salva = repository.saveAndFlush(paraEntity(request));
        entityManager.refresh(salva);
        return paraResponse(salva);
    }

    @Transactional
    public LoteResponse cadastrarLote(List<TransacaoRequest> requests) {
        List<Transacao> entidades = requests.stream().map(this::paraEntity).toList();
        repository.saveAll(entidades);
        return new LoteResponse(entidades.size());
    }

    public List<TransacaoResponse> listar() {
        return repository.findAll().stream().map(this::paraResponse).toList();
    }

    private Transacao paraEntity(TransacaoRequest request) {
        Transacao t = new Transacao();
        t.setIdentificadorTransacao(request.getIdentificadorTransacao());
        t.setTipoTransacao(request.getTipoTransacao());
        t.setValor(request.getValor());
        t.setStatus(request.getStatus());
        t.setDataTransacao(request.getDataTransacao());
        return t;
    }

    private TransacaoResponse paraResponse(Transacao t) {
        TransacaoResponse r = new TransacaoResponse();
        r.setId(t.getId());
        r.setIdentificadorTransacao(t.getIdentificadorTransacao());
        r.setTipoTransacao(t.getTipoTransacao());
        r.setValor(t.getValor());
        r.setStatus(t.getStatus());
        r.setDataTransacao(t.getDataTransacao());
        r.setDataCriacao(t.getDataCriacao());
        r.setSituacaoAuditoria(t.getSituacaoAuditoria());
        return r;
    }
    
}