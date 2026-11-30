package com.projeto.conciliacao.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.projeto.conciliacao.dto.InconsistenciaResponse;
import com.projeto.conciliacao.service.InconsistenciaService;

@RestController
@RequestMapping("/transacoes/inconsistencias")
public class InconsistenciaController {

    private final InconsistenciaService service;

    public InconsistenciaController(InconsistenciaService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<InconsistenciaResponse>> listar(
            @RequestParam(required = false) String tipo) {
        return ResponseEntity.ok(service.listar(tipo));
    }
}