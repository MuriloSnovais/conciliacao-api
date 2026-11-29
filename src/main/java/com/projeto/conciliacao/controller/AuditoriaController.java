package com.projeto.conciliacao.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.projeto.conciliacao.dto.AuditoriaResponse;
import com.projeto.conciliacao.service.AuditoriaService;

@RestController
@RequestMapping("/transacoes")
public class AuditoriaController {

    private final AuditoriaService service;

    public AuditoriaController(AuditoriaService service) {
        this.service = service;
    }

    @PostMapping("/auditar")
    public ResponseEntity<AuditoriaResponse> auditar() {
        return ResponseEntity.ok(service.executar());
    }
}