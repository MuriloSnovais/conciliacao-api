package com.projeto.conciliacao.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


import com.projeto.conciliacao.dto.TransacaoRequest;
import com.projeto.conciliacao.dto.TransacaoResponse;
import com.projeto.conciliacao.service.TransacaoService;
import com.projeto.conciliacao.dto.LoteResponse;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

@RestController
@RequestMapping("/transacoes")
public class TransacaoController {

    private final TransacaoService service;

    public TransacaoController(TransacaoService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<TransacaoResponse> cadastrar(@Valid @RequestBody TransacaoRequest request) {
        TransacaoResponse criada = service.cadastrar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(criada);
    }

    @GetMapping
    public ResponseEntity<List<TransacaoResponse>> listar() {
        List<TransacaoResponse> transacoes = service.listar();
        return ResponseEntity.ok(transacoes);
    }

        @PostMapping("/lote")
    public ResponseEntity<LoteResponse> cadastrarLote(
            @RequestBody @NotEmpty List<@Valid TransacaoRequest> requests) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.cadastrarLote(requests));
    }

}