# API de Conciliação Financeira

API REST que recebe lotes de transações financeiras (pagamentos, estornos e taxas), identifica inconsistências por meio de uma **Stored Procedure no SQL Server** e registra tudo em uma tabela de auditoria.

## Problema que resolve

Em sistemas financeiros, dados chegam com erros: valores com sinal trocado, identificadores repetidos, status inexistentes. Este projeto separa duas responsabilidades:

- **A API aceita o dado** e valida apenas a *forma* (campos obrigatórios, tamanhos).
- **A auditoria julga o significado** (regras de negócio) e registra cada problema para investigação posterior.

Assim, dados problemáticos não são escondidos: são recebidos, processados e rastreados.

## Tecnologias

Java 25 · Spring Boot 4.2 · Spring Data JPA · JdbcTemplate · Bean Validation · SQL Server 2022 (Docker) · T-SQL (Stored Procedure) · Maven · JUnit 5 · Mockito · springdoc-openapi 3.2.1 (Swagger UI)

## Arquitetura

```
Cliente → Controller → Service → Repository / JdbcTemplate → SQL Server
                                                              ├─ transacoes
                                                              ├─ logs_inconsistencias
                                                              └─ sp_auditar_transacoes_pendentes
```

| Pacote | Responsabilidade |
|---|---|
| `controller` | Recebe HTTP e devolve o status adequado, sem regra de negócio |
| `service` | Regras de negócio e orquestração |
| `repository` | Acesso ao banco (Spring Data JPA) |
| `entity` | Classes mapeadas para as tabelas |
| `dto` | Contratos de entrada e saída da API |
| `exception` | Exceções customizadas e tratamento global de erros |
| `config` | Configuração da documentação OpenAPI |

### Estrutura de pastas

```
conciliacao-api/
├── docker-compose.yml
├── .env.example
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/projeto/conciliacao/
    │   │   ├── ConciliacaoApplication.java
    │   │   ├── config/
    │   │   ├── controller/
    │   │   ├── service/
    │   │   ├── repository/
    │   │   ├── entity/
    │   │   ├── dto/
    │   │   └── exception/
    │   └── resources/
    │       ├── application.properties
    │       └── db/
    │           ├── scripts/        (01_criar_tabelas.sql, 02_dados_teste.sql)
    │           └── procedures/     (sp_auditar_transacoes_pendentes.sql)
    └── test/java/com/projeto/conciliacao/
        └── service/
```

## Banco de dados

**transacoes**: `id`, `identificador_transacao`, `tipo_transacao`, `valor` (DECIMAL 18,2), `status`, `data_transacao`, `data_criacao`, `situacao_auditoria` (`PENDENTE` / `AUDITADA`), `data_auditoria`.

**logs_inconsistencias**: `id`, `transacao_id` (FK), `identificador_transacao`, `tipo_inconsistencia`, `descricao`, `data_identificacao`. Índice único em (`transacao_id`, `tipo_inconsistencia`).

Decisões de modelagem:

- Sem `UNIQUE` em `identificador_transacao` e sem `CHECK` de regra de negócio, para que a auditoria possa detectar o que o banco rejeitaria.
- `DECIMAL` e `BigDecimal` para valores monetários, nunca ponto flutuante.
- O log guarda uma cópia do identificador para preservar o histórico de auditoria.
- A entity do log não tem setters: a aplicação só lê essa tabela, quem escreve é a procedure.

## Regras de negócio

| Regra | Código |
|---|---|
| Tipos permitidos: PAGAMENTO, ESTORNO, TAXA | `TIPO_INVALIDO` |
| Status permitidos: PENDENTE, APROVADA, RECUSADA, ESTORNADA | `STATUS_INVALIDO` |
| Pagamento e taxa: valor positivo. Estorno: valor negativo | `SINAL_INVALIDO` |
| Valor zero | `VALOR_ZERO` |
| Valor absoluto acima do limite configurável (padrão 10.000,00) | `VALOR_ACIMA_LIMITE` |
| Identificador repetido (todas as ocorrências são marcadas) | `ID_DUPLICADO` |

Cada transação pode gerar um log por tipo de falha. Um valor zero gera apenas `VALOR_ZERO` (não gera `SINAL_INVALIDO` junto), e um tipo inválido não passa pela checagem de sinal.

O limite é configurado em `application.properties` (`conciliacao.limite-valor`) e enviado como parâmetro para a procedure.

## Stored Procedure `sp_auditar_transacoes_pendentes`

1. Congela o lote de transações `PENDENTE` em uma tabela temporária (com `UPDLOCK, HOLDLOCK` para evitar processamento concorrente).
2. Aplica cada regra e acumula os achados.
3. Grava no log apenas o que ainda não existe (`NOT EXISTS` + índice único), garantindo idempotência.
4. Marca o lote como `AUDITADA`.
5. Tudo dentro de uma transação, com `TRY/CATCH` e `ROLLBACK` em caso de erro.
6. Devolve dois result sets: totais e contagem por tipo.

Limitação conhecida: a duplicidade é avaliada contra toda a base, mas só as transações do lote atual recebem log. Uma transação antiga já auditada não ganha log retroativo quando uma nova cópia aparece.

## Como executar

Pré-requisitos: Java 17+ (desenvolvido com Java 25), Docker e Docker Compose. Verifique com `java -version`, `docker --version` e `docker compose version`. O Maven não precisa estar instalado (o projeto usa o Maven Wrapper `./mvnw`).

```bash
git clone https://github.com/MuriloSnovais/conciliacao-api.git
cd conciliacao-api

# 1) Senha do banco (arquivo .env, fora do Git)
cp .env.example .env
# edite o .env e defina uma senha forte para MSSQL_SA_PASSWORD
# (minimo 8 caracteres, com 3 entre: maiuscula, minuscula, numero, simbolo; evite o caractere $)

# 2) Subir o SQL Server
docker compose up -d
docker compose ps        # aguarde o status "healthy" (pode levar ate 1 minuto)

# 3) Criar tabelas, dados de teste e procedure (nesta ordem)
for f in src/main/resources/db/scripts/01_criar_tabelas.sql \
         src/main/resources/db/scripts/02_dados_teste.sql \
         src/main/resources/db/procedures/sp_auditar_transacoes_pendentes.sql; do
  docker cp "$f" conciliacao-sqlserver:/tmp/
  docker exec conciliacao-sqlserver /opt/mssql-tools18/bin/sqlcmd -C -b -S localhost -U sa \
    -P "$(grep MSSQL_SA_PASSWORD .env | cut -d= -f2)" -i /tmp/$(basename "$f")
done

# 4) Iniciar a aplicação
export MSSQL_SA_PASSWORD="$(grep MSSQL_SA_PASSWORD .env | cut -d= -f2)"
./mvnw spring-boot:run
```

A aplicação sobe em `http://localhost:8080`. Se a porta 8080 estiver ocupada, descubra quem a usa com `ss -ltnp | grep 8080`.

> Execute o script `02_dados_teste.sql` **uma única vez**: a tabela não tem `UNIQUE` no identificador, então rodá-lo de novo duplica os dados.

## Documentação interativa (Swagger)

Com a aplicação rodando, abra no navegador:

**http://localhost:8080/swagger-ui.html**

Lá é possível ver todos os endpoints e testá-los clicando em **Try it out**, sem precisar do terminal. O JSON bruto da especificação OpenAPI fica em `http://localhost:8080/v3/api-docs`.

## Endpoints

| Método | Rota | Descrição | Respostas |
|---|---|---|---|
| POST | `/transacoes` | Cadastra uma transação (rejeita identificador duplicado) | 201, 400, 409 |
| POST | `/transacoes/lote` | Cadastra várias, sem julgar o conteúdo | 201 |
| GET | `/transacoes` | Lista as transações | 200 |
| POST | `/transacoes/auditar` | Executa a auditoria e devolve o resumo | 200, 500 |
| GET | `/transacoes/inconsistencias?tipo=` | Consulta os logs (filtro opcional por tipo) | 200 |

Diferença entre os dois cadastros: `POST /transacoes` é **estrito** (identificador repetido retorna `409`), enquanto `POST /transacoes/lote` é **permissivo** (grava tudo e deixa a auditoria sinalizar os problemas).

## Experimente você mesmo

Os exemplos abaixo usam `curl`. Se preferir, faça o mesmo pelo Swagger.

### 1. Cadastrar uma transação

```bash
curl -i -X POST http://localhost:8080/transacoes \
  -H "Content-Type: application/json" \
  -d '{"identificadorTransacao":"TRX-1001","tipoTransacao":"PAGAMENTO","valor":150.00,"status":"APROVADA","dataTransacao":"2026-11-30T10:00:00"}'
```

Resposta `201`:

```json
{
  "id": 1,
  "identificadorTransacao": "TRX-1001",
  "tipoTransacao": "PAGAMENTO",
  "valor": 150.00,
  "status": "APROVADA",
  "dataTransacao": "2026-11-30T10:00:00",
  "dataCriacao": "2026-11-30T10:05:12.123",
  "situacaoAuditoria": "PENDENTE"
}
```

### 2. Provar a proteção contra duplicidade (409)

Repita o comando acima. Resposta `409`:

```json
{ "erro": "Ja existe transacao com o identificador: TRX-1001" }
```

### 3. Provar a validação de entrada (400)

Envie sem o campo `valor`:

```bash
curl -i -X POST http://localhost:8080/transacoes \
  -H "Content-Type: application/json" \
  -d '{"identificadorTransacao":"TRX-1002","tipoTransacao":"PAGAMENTO","status":"APROVADA","dataTransacao":"2026-11-30T10:00:00"}'
```

Resposta `400`:

```json
{ "valor": "não deve ser nulo" }
```

### 4. Enviar um lote com todos os tipos de problema

Este lote usa identificadores novos e dispara todas as regras de uma vez:

```bash
curl -i -X POST http://localhost:8080/transacoes/lote \
  -H "Content-Type: application/json" \
  -d '[
    {"identificadorTransacao":"TRX-D01","tipoTransacao":"PAGAMENTO","valor":100.00,"status":"APROVADA","dataTransacao":"2026-11-30T10:00:00"},
    {"identificadorTransacao":"TRX-D02","tipoTransacao":"PAGAMENTO","valor":-50.00,"status":"APROVADA","dataTransacao":"2026-11-30T10:01:00"},
    {"identificadorTransacao":"TRX-D03","tipoTransacao":"ESTORNO","valor":80.00,"status":"ESTORNADA","dataTransacao":"2026-11-30T10:02:00"},
    {"identificadorTransacao":"TRX-D04","tipoTransacao":"TAXA","valor":-2.50,"status":"APROVADA","dataTransacao":"2026-11-30T10:03:00"},
    {"identificadorTransacao":"TRX-D05","tipoTransacao":"PAGAMENTO","valor":0.00,"status":"APROVADA","dataTransacao":"2026-11-30T10:04:00"},
    {"identificadorTransacao":"TRX-D06","tipoTransacao":"PAGAMENTO","valor":25000.00,"status":"APROVADA","dataTransacao":"2026-11-30T10:05:00"},
    {"identificadorTransacao":"TRX-D07","tipoTransacao":"PAGAMENTO","valor":90.00,"status":"CANCELADA","dataTransacao":"2026-11-30T10:06:00"},
    {"identificadorTransacao":"TRX-D08","tipoTransacao":"DEPOSITO","valor":100.00,"status":"APROVADA","dataTransacao":"2026-11-30T10:07:00"},
    {"identificadorTransacao":"TRX-D09","tipoTransacao":"PAGAMENTO","valor":300.00,"status":"APROVADA","dataTransacao":"2026-11-30T10:08:00"},
    {"identificadorTransacao":"TRX-D09","tipoTransacao":"PAGAMENTO","valor":300.00,"status":"APROVADA","dataTransacao":"2026-11-30T10:09:00"},
    {"identificadorTransacao":"TRX-D10","tipoTransacao":"PAGAMENTO","valor":-30000.00,"status":"CANCELADA","dataTransacao":"2026-11-30T10:10:00"}
  ]'
```

Resposta `201`:

```json
{ "quantidadeRecebida": 11 }
```

### 5. Executar a auditoria

```bash
curl -i -X POST http://localhost:8080/transacoes/auditar
```

Com o banco recém-criado (sem transações pendentes além do lote acima), o resultado esperado é:

```json
{
  "transacoesProcessadas": 11,
  "inconsistenciasIdentificadas": 12,
  "porTipo": {
    "ID_DUPLICADO": 2,
    "SINAL_INVALIDO": 4,
    "STATUS_INVALIDO": 2,
    "TIPO_INVALIDO": 1,
    "VALOR_ACIMA_LIMITE": 2,
    "VALOR_ZERO": 1
  }
}
```

Se houver outras transações pendentes (por exemplo, as 13 dos dados de teste ainda não auditadas), os números serão maiores. Rode a auditoria uma segunda vez: o resultado será `0` e `0`, porque nada está pendente (idempotência).

A transação `TRX-D10` gera três logs ao mesmo tempo (`SINAL_INVALIDO`, `VALOR_ACIMA_LIMITE` e `STATUS_INVALIDO`).

### 6. Consultar as inconsistências

```bash
# todas (as mais recentes primeiro)
curl -i http://localhost:8080/transacoes/inconsistencias

# filtradas por tipo
curl -i "http://localhost:8080/transacoes/inconsistencias?tipo=SINAL_INVALIDO"
```

Exemplo de item retornado:

```json
{
  "id": 5,
  "transacaoId": 2,
  "identificadorTransacao": "TRX-D02",
  "tipoInconsistencia": "SINAL_INVALIDO",
  "descricao": "Sinal do valor incompativel com o tipo PAGAMENTO.",
  "dataIdentificacao": "2026-11-30T10:20:00.123"
}
```

### 7. Listar todas as transações

```bash
curl -i http://localhost:8080/transacoes
```

### Conferir direto no banco (opcional)

```bash
sql() {
  docker exec conciliacao-sqlserver /opt/mssql-tools18/bin/sqlcmd \
    -C -b -S localhost -U sa -P "$(grep MSSQL_SA_PASSWORD .env | cut -d= -f2)" "$@"
}

sql -d conciliacao -Q "SELECT identificador_transacao, tipo_transacao, valor, situacao_auditoria FROM dbo.transacoes"
sql -d conciliacao -Q "SELECT identificador_transacao, tipo_inconsistencia FROM dbo.logs_inconsistencias ORDER BY id DESC"
```

### Recomeçar do zero

Para limpar os dados e testar de novo (a ordem importa por causa da chave estrangeira):

```bash
sql -d conciliacao -Q "DELETE FROM dbo.logs_inconsistencias; DELETE FROM dbo.transacoes; DBCC CHECKIDENT ('dbo.transacoes', RESEED, 0);"
```

## Testes

```bash
./mvnw test
```

| Classe | O que testa |
|---|---|
| `TransacaoServiceTest` | Cadastro com sucesso e tentativa de cadastrar identificador duplicado |
| `InconsistenciaServiceTest` | Listagem completa e filtro por tipo (normalizado para maiúsculas) |
| `AuditoriaServiceTest` | Falha no banco convertida em `AuditoriaException` |
| `ConciliacaoApplicationTests` | Sobe o contexto do Spring (teste de integração, exige o SQL Server em execução) |

Os testes unitários usam Mockito e não dependem de banco nem de servidor. O caminho feliz da auditoria foi validado de ponta a ponta (API + SQL Server), e um teste de integração automatizado está listado como melhoria futura.

## Decisões técnicas

- **Stored Procedure para auditar:** a análise em massa roda no banco, perto dos dados, sem trafegar todas as linhas para a aplicação. Em contrapartida, a lógica fica menos testável por unidade.
- **JPA para o CRUD, JdbcTemplate para a procedure:** a procedure devolve dois result sets em sequência, algo mais direto de ler com JDBC.
- **DTOs separados das entities:** mudanças na tabela não quebram o contrato da API e o cliente não controla campos como `id` e `situacaoAuditoria`.
- **`trustServerCertificate=true`:** aceito apenas para desenvolvimento local com o certificado autoassinado do container. Em produção, usa-se certificado válido.
- **Nome `sp_...`:** mantido por fazer parte do enunciado, mas é desaconselhado pela Microsoft, pois o SQL Server procura primeiro no `master`.

## Melhorias futuras

- Teste de integração da procedure com Testcontainers.
- Migrations versionadas com Flyway.
- Paginação e filtros em `GET /transacoes`.
- Autenticação e autorização.
- Vincular estorno ao pagamento original.
- Renomear a procedure para `usp_...`.
- Interface web simples para cadastrar, auditar e consultar.