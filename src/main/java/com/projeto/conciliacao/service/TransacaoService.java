package com.projeto.conciliacao.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.projeto.conciliacao.dto.TransacaoRequest;
import com.projeto.conciliacao.dto.TransacaoResponse;
import com.projeto.conciliacao.entity.Transacao;
import com.projeto.conciliacao.exception.TransacaoDuplicadaException;
import com.projeto.conciliacao.repository.TransacaoRepository;

@Service
public class TransacaoService {

    private final TransacaoRepository repository;

    public TransacaoService(TransacaoRepository repository) {
        this.repository = repository;
    }

    public TransacaoResponse cadastrar(TransacaoRequest request) {
        if (repository.existsByIdentificadorTransacao(request.getIdentificadorTransacao())) {
            throw new TransacaoDuplicadaException(request.getIdentificadorTransacao());
        }
        Transacao salva = repository.save(paraEntity(request));
        return paraResponse(salva);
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