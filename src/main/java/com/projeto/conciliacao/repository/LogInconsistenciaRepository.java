package com.projeto.conciliacao.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.projeto.conciliacao.entity.LogInconsistencia;

public interface LogInconsistenciaRepository extends JpaRepository<LogInconsistencia, Long> {

    List<LogInconsistencia> findByTipoInconsistenciaOrderByIdDesc(String tipoInconsistencia);

    List<LogInconsistencia> findAllByOrderByIdDesc();
}