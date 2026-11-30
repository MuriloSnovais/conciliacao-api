package com.projeto.conciliacao.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.projeto.conciliacao.dto.TransacaoRequest;
import com.projeto.conciliacao.dto.TransacaoResponse;
import com.projeto.conciliacao.entity.Transacao;
import com.projeto.conciliacao.exception.TransacaoDuplicadaException;
import com.projeto.conciliacao.repository.TransacaoRepository;

import jakarta.persistence.EntityManager;

@ExtendWith(MockitoExtension.class)
class TransacaoServiceTest {

    @Mock
    private TransacaoRepository repository;

    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private TransacaoService service;

    private TransacaoRequest criarRequest(String identificador) {
        TransacaoRequest r = new TransacaoRequest();
        r.setIdentificadorTransacao(identificador);
        r.setTipoTransacao("PAGAMENTO");
        r.setValor(new BigDecimal("150.00"));
        r.setStatus("APROVADA");
        r.setDataTransacao(LocalDateTime.of(2026, 11, 30, 10, 0));
        return r;
    }

    @Test
    void deveCadastrarTransacaoComSucesso() {
        // Arrange
        TransacaoRequest request = criarRequest("TRX-1");
        when(repository.existsByIdentificadorTransacao("TRX-1")).thenReturn(false);
        when(repository.saveAndFlush(any(Transacao.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        // Act
        TransacaoResponse resposta = service.cadastrar(request);

        // Assert
        assertEquals("TRX-1", resposta.getIdentificadorTransacao());
        assertEquals(new BigDecimal("150.00"), resposta.getValor());
        verify(repository).saveAndFlush(any(Transacao.class));
    }

    @Test
    void deveLancarExcecaoQuandoIdentificadorDuplicado() {
        // Arrange
        TransacaoRequest request = criarRequest("TRX-1");
        when(repository.existsByIdentificadorTransacao("TRX-1")).thenReturn(true);

        // Act + Assert
        assertThrows(TransacaoDuplicadaException.class, () -> service.cadastrar(request));
        verify(repository, never()).saveAndFlush(any(Transacao.class));
    }
}