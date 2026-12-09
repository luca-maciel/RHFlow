# Back-End — RHFlow API (`backend/`)

Camada de serviços REST, regras de negócio, segurança e persistência poliglota do **RHFlow**, desenvolvida em **Java 17** com **Spring Boot 4.x**, **PostgreSQL** (dados transacionais versionados via **Flyway**) e **MongoDB** (trilha de auditoria).

---

## Sumário

- [Conexão com os Bancos de Dados](#conexão-com-os-bancos-de-dados)
- [Estruturação e Versionamento do Schema (Flyway)](#estruturação-e-versionamento-do-schema-flyway)
- [Validação de Dados e Tratamento de Erros](#validação-de-dados-e-tratamento-de-erros)
- [Relatório Simplificado de Testes de CRUD (Módulo de Funcionários)](#relatório-simplificado-de-testes-de-crud-módulo-de-funcionários)
  - [Resumo dos Cenários Testados](#resumo-dos-cenários-testados)
  - [Detalhamento e Evidências](#detalhamento-e-evidências)

---

## Conexão com os Bancos de Dados

A aplicação utiliza **persistência poliglota**, separando dados transacionais/relacionais de registros de auditoria:

1. **PostgreSQL (Banco Relacional Principal):**
   - Configurado via **Spring Data JPA / Hibernate** em `src/main/resources/application.properties`.
   - Armazena entidades de negócio com integridade referencial (`funcionarios`, `empresas`, `departamentos`, `cargos`, `contratos`, `ferias`, `documentos`, `usuarios`, `perfis` e `permissoes`).
2. **MongoDB (Banco NoSQL de Auditoria):**
   - Configurado via **Spring Data MongoDB** (`rhflow_audit`).
   - Armazena documentos de log de auditoria com registro das operações críticas realizadas no sistema.

### Segurança das Credenciais

Nenhuma credencial de acesso ao banco de dados é versionada no código-fonte. Todas as strings de conexão, usuários e senhas são injetados em tempo de execução por meio de **variáveis de ambiente**:

```properties
# PostgreSQL
spring.datasource.url=${DB_URL}
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}

# MongoDB
spring.mongodb.uri=${MONGO_URI}
