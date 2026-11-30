package com.projeto.conciliacao.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.projeto.conciliacao.dto.InconsistenciaResponse;
import com.projeto.conciliacao.entity.LogInconsistencia;
import com.projeto.conciliacao.repository.LogInconsistenciaRepository;

@Service
public class InconsistenciaService {

    private final LogInconsistenciaRepository repository;

    public InconsistenciaService(LogInconsistenciaRepository repository) {
        this.repository = repository;
    }

    public List<InconsistenciaResponse> listar(String tipo) {
        List<LogInconsistencia> logs = (tipo == null || tipo.isBlank())
                ? repository.findAllByOrderByIdDesc()
                : repository.findByTipoInconsistenciaOrderByIdDesc(tipo.toUpperCase());

        return logs.stream().map(this::paraResponse).toList();
    }

    private InconsistenciaResponse paraResponse(LogInconsistencia l) {
        return new InconsistenciaResponse(
                l.getId(),
                l.getTransacaoId(),
                l.getIdentificadorTransacao(),
                l.getTipoInconsistencia(),
                l.getDescricao(),
                l.getDataIdentificacao());
    }
}