USE conciliacao;
GO

CREATE OR ALTER PROCEDURE dbo.sp_auditar_transacoes_pendentes
    @limite_valor DECIMAL(18,2)
AS
BEGIN
    SET NOCOUNT ON;
    SET XACT_ABORT ON;

    DECLARE @transacoes_processadas INT = 0;
    DECLARE @inconsistencias_novas  INT = 0;

    BEGIN TRY
        BEGIN TRANSACTION;

        -- 1) Congela o lote: so estas transacoes serao auditadas nesta execucao
        CREATE TABLE #lote (id BIGINT NOT NULL PRIMARY KEY);

        INSERT INTO #lote (id)
        SELECT id
        FROM dbo.transacoes WITH (UPDLOCK, HOLDLOCK)
        WHERE situacao_auditoria = 'PENDENTE';

        SET @transacoes_processadas = @@ROWCOUNT;

        -- 2) Detecta todas as inconsistencias do lote em uma tabela temporaria
        CREATE TABLE #achados (
            transacao_id            BIGINT       NOT NULL,
            identificador_transacao VARCHAR(50)  NOT NULL,
            tipo_inconsistencia     VARCHAR(30)  NOT NULL,
            descricao               VARCHAR(255) NOT NULL
        );

        -- VALOR_ZERO
        INSERT INTO #achados
        SELECT t.id, t.identificador_transacao, 'VALOR_ZERO',
               'Valor da transacao e zero.'
        FROM dbo.transacoes t
        JOIN #lote l ON l.id = t.id
        WHERE t.valor = 0;

        -- TIPO_INVALIDO
        INSERT INTO #achados
        SELECT t.id, t.identificador_transacao, 'TIPO_INVALIDO',
               CONCAT('Tipo de transacao nao permitido: ', t.tipo_transacao)
        FROM dbo.transacoes t
        JOIN #lote l ON l.id = t.id
        WHERE t.tipo_transacao NOT IN ('PAGAMENTO', 'ESTORNO', 'TAXA');

        -- STATUS_INVALIDO
        INSERT INTO #achados
        SELECT t.id, t.identificador_transacao, 'STATUS_INVALIDO',
               CONCAT('Status nao permitido: ', t.status)
        FROM dbo.transacoes t
        JOIN #lote l ON l.id = t.id
        WHERE t.status NOT IN ('PENDENTE', 'APROVADA', 'RECUSADA', 'ESTORNADA');

        -- SINAL_INVALIDO (so para tipos validos e valor diferente de zero)
        INSERT INTO #achados
        SELECT t.id, t.identificador_transacao, 'SINAL_INVALIDO',
               CONCAT('Sinal do valor incompativel com o tipo ', t.tipo_transacao, '.')
        FROM dbo.transacoes t
        JOIN #lote l ON l.id = t.id
        WHERE t.valor <> 0
          AND (   (t.tipo_transacao IN ('PAGAMENTO', 'TAXA') AND t.valor < 0)
               OR (t.tipo_transacao = 'ESTORNO'              AND t.valor > 0));

        -- VALOR_ACIMA_LIMITE
        INSERT INTO #achados
        SELECT t.id, t.identificador_transacao, 'VALOR_ACIMA_LIMITE',
               CONCAT('Valor absoluto acima do limite de ', @limite_valor, '.')
        FROM dbo.transacoes t
        JOIN #lote l ON l.id = t.id
        WHERE ABS(t.valor) > @limite_valor;

        -- ID_DUPLICADO: compara com TODAS as transacoes inclusive ja auditadas
        INSERT INTO #achados
        SELECT t.id, t.identificador_transacao, 'ID_DUPLICADO',
               'Identificador de transacao repetido na base.'
        FROM dbo.transacoes t
        JOIN #lote l ON l.id = t.id
        WHERE EXISTS (
            SELECT 1
            FROM dbo.transacoes o
            WHERE o.identificador_transacao = t.identificador_transacao
              AND o.id <> t.id
        );

        -- 3) Grava no log apenas o que ainda nao existe
        INSERT INTO dbo.logs_inconsistencias
            (transacao_id, identificador_transacao, tipo_inconsistencia, descricao)
        SELECT a.transacao_id, a.identificador_transacao, a.tipo_inconsistencia, a.descricao
        FROM #achados a
        WHERE NOT EXISTS (
            SELECT 1
            FROM dbo.logs_inconsistencias lg
            WHERE lg.transacao_id = a.transacao_id
              AND lg.tipo_inconsistencia = a.tipo_inconsistencia
        );

        SET @inconsistencias_novas = @@ROWCOUNT;

        -- 4) Marca o lote como auditado
        UPDATE t
        SET t.situacao_auditoria = 'AUDITADA',
            t.data_auditoria     = SYSDATETIME()
        FROM dbo.transacoes t
        JOIN #lote l ON l.id = t.id;

        COMMIT TRANSACTION;

        -- 5) Resultado 1: totais
        SELECT @transacoes_processadas AS transacoes_processadas,
               @inconsistencias_novas  AS inconsistencias_identificadas;

        -- 6) Resultado 2: contagem por tipo 
        SELECT tipo_inconsistencia, COUNT(*) AS quantidade
        FROM #achados
        GROUP BY tipo_inconsistencia
        ORDER BY tipo_inconsistencia;
    END TRY
    BEGIN CATCH
        IF @@TRANCOUNT > 0
            ROLLBACK TRANSACTION;

        THROW;  -- repassa o erro original para a aplicacao Java
    END CATCH
END;
GO