
IF DB_ID('conciliacao') IS NULL
    CREATE DATABASE conciliacao;
GO

USE conciliacao;
GO

-- Tabela principal de transacoes
CREATE TABLE dbo.transacoes (
    id                      BIGINT IDENTITY(1,1) NOT NULL,
    identificador_transacao VARCHAR(50)    NOT NULL,
    tipo_transacao          VARCHAR(20)    NOT NULL,
    valor                   DECIMAL(18,2)  NOT NULL,
    status                  VARCHAR(20)    NOT NULL,
    data_transacao          DATETIME2      NOT NULL,
    data_criacao            DATETIME2      NOT NULL CONSTRAINT DF_transacoes_data_criacao DEFAULT SYSDATETIME(),
    situacao_auditoria      VARCHAR(10)    NOT NULL CONSTRAINT DF_transacoes_situacao DEFAULT 'PENDENTE',
    data_auditoria          DATETIME2      NULL,
    CONSTRAINT PK_transacoes PRIMARY KEY (id)
);
GO

-- Indice comum (NAO unico) para buscar por identificador e achar duplicatas rapido
CREATE INDEX IX_transacoes_identificador ON dbo.transacoes (identificador_transacao);

-- Indice para a procedure achar rapido o que esta pendente
CREATE INDEX IX_transacoes_situacao ON dbo.transacoes (situacao_auditoria);
GO

-- Tabela de auditoria
CREATE TABLE dbo.logs_inconsistencias (
    id                      BIGINT IDENTITY(1,1) NOT NULL,
    transacao_id            BIGINT         NOT NULL,
    identificador_transacao VARCHAR(50)    NOT NULL,
    tipo_inconsistencia     VARCHAR(30)    NOT NULL,
    descricao               VARCHAR(255)   NOT NULL,
    data_identificacao      DATETIME2      NOT NULL CONSTRAINT DF_logs_data DEFAULT SYSDATETIME(),
    CONSTRAINT PK_logs_inconsistencias PRIMARY KEY (id),
    CONSTRAINT FK_logs_transacao FOREIGN KEY (transacao_id) REFERENCES dbo.transacoes (id)
);
GO

-- Impede o mesmo tipo de inconsistencia duas vezes para a mesma transacao
CREATE UNIQUE INDEX UX_logs_transacao_tipo
    ON dbo.logs_inconsistencias (transacao_id, tipo_inconsistencia);
GO