package com.projeto.conciliacao.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.CallableStatementCallback;
import org.springframework.jdbc.core.JdbcTemplate;

import com.projeto.conciliacao.exception.AuditoriaException;

@ExtendWith(MockitoExtension.class)
class AuditoriaServiceTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @Test
    void deveLancarAuditoriaExceptionQuandoOBancoFalha() {
        when(jdbcTemplate.execute(anyString(), any(CallableStatementCallback.class)))
                .thenThrow(new DataAccessResourceFailureException("banco fora do ar"));

        AuditoriaService service = new AuditoriaService(jdbcTemplate, new BigDecimal("10000.00"));

        assertThrows(AuditoriaException.class, () -> service.executar());
    }
}