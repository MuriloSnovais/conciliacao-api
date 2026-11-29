package com.projeto.conciliacao.service;

import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.ResultSet;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.projeto.conciliacao.dto.AuditoriaResponse;
import com.projeto.conciliacao.exception.AuditoriaException;

@Service
public class AuditoriaService {

    private static final Logger log = LoggerFactory.getLogger(AuditoriaService.class);

    private final JdbcTemplate jdbcTemplate;
    private final BigDecimal limiteValor;

    public AuditoriaService(JdbcTemplate jdbcTemplate,
                            @Value("${conciliacao.limite-valor}") BigDecimal limiteValor) {
        this.jdbcTemplate = jdbcTemplate;
        this.limiteValor = limiteValor;
    }

    public AuditoriaResponse executar() {
        try {
            return jdbcTemplate.execute(
                "{call dbo.sp_auditar_transacoes_pendentes(?)}",
                (CallableStatement cs) -> {
                    cs.setBigDecimal(1, limiteValor);
                    boolean temResultado = cs.execute();

                    int processadas = 0;
                    int inconsistencias = 0;
                    Map<String, Integer> porTipo = new LinkedHashMap<>();

                    // 1o result set: totais
                    if (temResultado) {
                        try (ResultSet rs = cs.getResultSet()) {
                            if (rs.next()) {
                                processadas = rs.getInt("transacoes_processadas");
                                inconsistencias = rs.getInt("inconsistencias_identificadas");
                            }
                        }
                    }

                    // 2o result set: contagem por tipo
                    if (cs.getMoreResults()) {
                        try (ResultSet rs = cs.getResultSet()) {
                            while (rs.next()) {
                                porTipo.put(rs.getString("tipo_inconsistencia"),
                                            rs.getInt("quantidade"));
                            }
                        }
                    }

                    log.info("Auditoria concluida: {} transacoes, {} inconsistencias",
                             processadas, inconsistencias);
                    return new AuditoriaResponse(processadas, inconsistencias, porTipo);
                });
        } catch (Exception e) {
            log.error("Falha ao executar a auditoria", e);
            throw new AuditoriaException("Falha ao executar a auditoria.", e);
        }
    }
}