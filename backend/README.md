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
   - Armazena entidades de negócio com integridade referencial (`funcionario`, `empresas`, `departamentos`, `cargos`, `contratos`, `ferias`, `documentos`, `usuarios`, `perfis` e `permissoes`).
2. **MongoDB (Banco NoSQL de Auditoria):**
   - Configurado via **Spring Data MongoDB** (`rhflow_audit`).
   - Armazena documentos de log de auditoria com registro das operações críticas realizadas no sistema.

### Segurança das Credenciais

Nenhuma credencial de acesso ao banco de dados é versionada no código-fonte. Todas as strings de conexão, usuários e senhas são injetadas em tempo de execução por meio de **variáveis de ambiente**:

```properties
# PostgreSQL
spring.datasource.url=${DB_URL}
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}

# MongoDB
spring.mongodb.uri=${MONGO_URI}
```

---

## Estruturação e Versionamento do Schema (Flyway)

A criação e evolução das tabelas do PostgreSQL são gerenciadas automaticamente pelo **Flyway** (`src/main/resources/db/migration/`), garantindo rastreabilidade e reprodutibilidade em qualquer ambiente (local, Docker ou nuvem):

- **Migrations de Estrutura (`V1__*.sql` a `V20+__*.sql`):** Definição das tabelas relacionais, chaves primárias, chaves estrangeiras (`FK` entre `funcionario`, `departamentos`, `cargos` e `empresas`), restrições de unicidade (`CPF`, `e-mail`, `matrícula`) e índices de consulta.
- **Seeders Iniciais:** Carga automática de permissões base, perfil de Administrador Geral e dados iniciais necessários para operação do sistema.

---

## Validação de Dados e Tratamento de Erros

As requisições recebidas pelos controllers REST passam por validação declarativa e tratamento global de exceções:

- **Validação de Entrada (Bean Validation):** Uso de anotações nos DTOs de requisição (`@NotBlank`, `@NotNull`, `@Email`, `@Size`, `@PastOrPresent`, entre outras) acionadas via `@Valid` nos endpoints.
- **Tratamento Centralizado de Exceções:** Retorno padronizado com códigos HTTP semânticos:
  - `200 OK` / `201 Created` / `204 No Content`: Operações bem-sucedidas.
  - `400 Bad Request`: Campos obrigatórios ausentes, formatos inválidos ou violação de regra de negócio.
  - `401 Unauthorized` / `403 Forbidden`: Ausência de token JWT válido ou permissão insuficiente (RBAC).
  - `404 Not Found`: Consulta, atualização ou exclusão de registro inexistente no banco de dados.
  - `409 Conflict`: Tentativa de cadastro com identificador único já existente (ex.: CPF ou e-mail duplicado).

---

## Relatório Simplificado de Testes de CRUD (Módulo de Funcionários)

Os testes abaixo validam o ciclo completo de persistência do recurso **Funcionários** na aplicação **RHFlow** e no **PostgreSQL**.

### Resumo dos Cenários Testados

| ID | Operação / Categoria | Cenário Testado | Resultado Esperado | Resultado Obtido | Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **CT-01** | **Create** (Cadastro) | Cadastrar novo funcionário (`Lucas Maciel`) via modal **Novo funcionário** | Persistência na tabela `funcionario` do PostgreSQL e exibição na ficha do colaborador | Registro criado, exibido na ficha (`ATIVO`) e confirmado na linha 19 de `SELECT * FROM funcionario;` | **Aprovado** |
| **CT-02** | **Read** (Consulta) | Listar colaboradores (`19 funcionários encontrados`), filtrar por `lucas` (`2 funcionários encontrados`) e consultar por `created_at` no PostgreSQL | Exibição coerente dos registos na interface e no SGBD | Listagem, filtro e consulta SQL retornaram os mesmos dados persistidos para `Lucas Maciel` | **Aprovado** |
| **CT-03** | **Update** (Atualização) | Editar o cargo de `Lucas Maciel` de `Desenvolvedor Back-End` para `Engenheiro DevOps` via **Editar funcionário** | Atualização do vínculo de cargo (`cargo_id`) e reflexão imediata na interface | Cargo atualizado para `Engenheiro DevOps` na linha e na listagem filtrada por `lucas` | **Aprovado** |
| **CT-04** | **Delete** (Exclusão Lógica / Desligamento) | Executar o desligamento de `Lucas Maciel` com data `09/12/2026` | Atualização lógica do estado para `DESLIGADO` com data `09/12/2026` e preservação do histórico | Estado alterado para `DESLIGADO` na ficha e na listagem, mantendo a opção de reativação | **Aprovado** |
| **CT-05** | **Validação de Dados Inválidos** | Tentar salvar a edição de `Lucas Maciel` com o campo **CPF** em branco | Bloqueio da gravação e exibição de mensagem de validação | Mensagem `"O CPF deve conter exatamente 11 digitos."` exibida e gravação bloqueada | **Aprovado** |
| **CT-06** | **Registro Inexistente** | Acessar rota de detalhe com identificador inexistente/inválido (`localhost:5173/funcionarios/addw3e2-qeq2`) | Tratamento controlado do erro sem quebra da aplicação e opção de retorno | Mensagem `Bad Request` exibida com ligação `← Voltar para funcionários` | **Aprovado** |

---

### Detalhamento e Evidências

#### CT-01 — Create (Cadastro de Funcionário)
- **Cenário testado:** Cadastro de novo colaborador pela interface web (`Novo funcionário`) com nome completo (`Lucas Maciel`), CPF (`85824810478`), RG (`10883475`), data de nascimento (`30/01/2007`), e-mail (`luccmacielll@gmail.com`), empresa (`Nordeste Tech Matriz`), departamento (`Tecnologia da Informação`), cargo (`Desenvolvedor Back-End`), data de admissão (`01/01/2020`) e status (`Ativo`).
- **Resultado esperado:** Persistência do registo na tabela `funcionario` do PostgreSQL e apresentação dos dados salvos na ficha do colaborador.
- **Resultado obtido:** Colaborador criado e exibido na ficha de detalhe (`ATIVO`), com a linha correspondente confirmada na consulta `SELECT * FROM funcionario;` (linha 19).
- **Status:** Aprovado
- **Evidência:**
  ![Cadastro no modal](./docs/evidencias/ct01-create-funcionario-modal.png)
  ![Ficha do funcionário](./docs/evidencias/ct01-create-funcionario-detalhe.png)
  ![Consulta na tabela funcionario](./docs/evidencias/ct01-create-funcionario-db.png)

---

#### CT-02 — Read (Consulta de Funcionários)
- **Cenário testado:** Consulta da listagem geral de colaboradores (`19 funcionários encontrados`), pesquisa filtrada pelo termo `lucas` (`2 funcionários encontrados`) na interface do RHFlow e consulta filtrada por `created_at` na tabela `funcionario` no PostgreSQL.
- **Resultado esperado:** Exibição consistente dos registos armazenados na base de dados na listagem e nos filtros da aplicação, sem divergência em relação ao SGBD.
- **Resultado obtido:** Listagem geral, filtro por `lucas` e consulta SQL no PostgreSQL apresentaram os mesmos dados persistidos para o registo `Lucas Maciel` (`ATIVO`, `ativo = true`).
- **Status:** Aprovado
- **Evidência:**
  ![Listagem geral de funcionários](./docs/evidencias/ct02-read-listagem.png)
  ![Filtro por nome na listagem](./docs/evidencias/ct02-read-filtro.png)
  ![Consulta filtrada no PostgreSQL](./docs/evidencias/ct02-read-db.png)

---

#### CT-03 — Update (Atualização de Funcionário)
- **Cenário testado:** Edição do registro de `Lucas Maciel` pela interface web (`Editar funcionário`), alterando o campo **Cargo** de `Desenvolvedor Back-End` para `Engenheiro DevOps` (referenciado por chave estrangeira `cargo_id` no PostgreSQL).
- **Resultado esperado:** Atualização do vínculo de cargo no banco de dados e exibição imediata do novo cargo na listagem e na consulta da aplicação.
- **Resultado obtido:** Alteração salva com sucesso e confirmada na linha do colaborador e na listagem filtrada por `lucas`, exibindo `Engenheiro DevOps`.
- **Status:** Aprovado
- **Evidência:**
  ![Modal de edição de funcionário](./docs/evidencias/ct03-update-funcionario-modal.png)
  ![Linha atualizada após salvar](./docs/evidencias/ct03-update-funcionario-linha.png)
  ![Listagem confirmando atualização](./docs/evidencias/ct03-update-funcionario-listagem.png)

---

#### CT-04 — Delete (Exclusão Lógica / Desligamento de Funcionário)
- **Cenário testado:** Execução do fluxo de desligamento do colaborador `Lucas Maciel` pela interface web, informando a data de desligamento `09/12/2026` e confirmando a operação.
- **Resultado esperado:** Atualização lógica do registo no sistema com o estado `DESLIGADO`, registo da data de desligamento (`09/12/2026`) e preservação do histórico do colaborador.
- **Resultado obtido:** O colaborador passou para o estado `DESLIGADO` com a data `09/12/2026` registada na ficha e na listagem, mantendo a opção de reativação.
- **Status:** Aprovado
- **Evidência:**
  ![Ficha do funcionário antes do desligamento](./docs/evidencias/ct04-delete-funcionario-antes.png)
  ![Modal de confirmação de desligamento](./docs/evidencias/ct04-delete-funcionario-modal.png)
  ![Ficha atualizada como desligado](./docs/evidencias/ct04-delete-funcionario-ficha.png)
  ![Linha na listagem com estado desligado](./docs/evidencias/ct04-delete-funcionario-listagem.png)

---

#### CT-05 — Validação de Dados Inválidos
- **Cenário testado:** Tentativa de salvar a edição do colaborador `Lucas Maciel` no modal **Editar funcionário** com o campo **CPF** em branco (`0` dígitos).
- **Resultado esperado:** Bloqueio da gravação, exibição de mensagem de validação clara ao utilizador e manutenção do registo íntegro na base de dados.
- **Resultado obtido:** A aplicação exibiu a mensagem `"O CPF deve conter exatamente 11 digitos."` e bloqueou a persistência de dados inválidos.
- **Status:** Aprovado
- **Evidência:**
  ![Campo CPF em branco antes da submissão](./docs/evidencias/ct05-validacao-cpf-vazio.png)
  ![Mensagem de validação exibida ao tentar salvar](./docs/evidencias/ct05-validacao-mensagem-erro.png)

---

#### CT-06 — Tratamento de Consulta a Registro Inexistente
- **Cenário testado:** Acesso direto à rota `localhost:5173/funcionarios/addw3e2-qeq2` com identificador inexistente/inválido.
- **Resultado esperado:** Tratamento adequado da requisição sem falha inesperada na interface, exibindo retorno de erro e opção para regressar à listagem.
- **Resultado obtido:** A aplicação apresentou a mensagem `Bad Request` e a ligação `← Voltar para funcionários` de forma controlada.
- **Status:** Aprovado
- **Evidência:**
  ![Acesso a rota com ID inexistente/inválido](./docs/evidencias/ct06-registro-inexistente.png)
