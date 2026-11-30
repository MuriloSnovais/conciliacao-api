package com.projeto.conciliacao.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.projeto.conciliacao.dto.InconsistenciaResponse;
import com.projeto.conciliacao.entity.LogInconsistencia;
import com.projeto.conciliacao.repository.LogInconsistenciaRepository;

@ExtendWith(MockitoExtension.class)
class InconsistenciaServiceTest {

    @Mock
    private LogInconsistenciaRepository repository;

    @InjectMocks
    private InconsistenciaService service;

    // A entity nao tem setters (so leitura), entao preenchemos por reflexao
    private LogInconsistencia criarLog(Long id, String tipo) throws Exception {
        LogInconsistencia log = new LogInconsistencia();
        definir(log, "id", id);
        definir(log, "transacaoId", 10L);
        definir(log, "identificadorTransacao", "TRX-1");
        definir(log, "tipoInconsistencia", tipo);
        definir(log, "descricao", "descricao de teste");
        definir(log, "dataIdentificacao", LocalDateTime.of(2026, 11, 30, 10, 0));
        return log;
    }

    private void definir(Object alvo, String campo, Object valor) throws Exception {
        Field f = alvo.getClass().getDeclaredField(campo);
        f.setAccessible(true);
        f.set(alvo, valor);
    }

    @Test
    void deveListarTodasQuandoNaoHaFiltro() throws Exception {
        when(repository.findAllByOrderByIdDesc())
                .thenReturn(List.of(criarLog(2L, "VALOR_ZERO"), criarLog(1L, "SINAL_INVALIDO")));

        List<InconsistenciaResponse> resultado = service.listar(null);

        assertEquals(2, resultado.size());
        assertEquals("VALOR_ZERO", resultado.get(0).getTipoInconsistencia());
        verify(repository, never()).findByTipoInconsistenciaOrderByIdDesc("VALOR_ZERO");
    }

    @Test
    void deveFiltrarPorTipoEmMaiusculas() throws Exception {
        when(repository.findByTipoInconsistenciaOrderByIdDesc("SINAL_INVALIDO"))
                .thenReturn(List.of(criarLog(1L, "SINAL_INVALIDO")));

        List<InconsistenciaResponse> resultado = service.listar("sinal_invalido");

        assertEquals(1, resultado.size());
        verify(repository).findByTipoInconsistenciaOrderByIdDesc("SINAL_INVALIDO");
    }
}