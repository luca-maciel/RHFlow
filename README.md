# RHFlow — Sistema de Gestão de Recursos Humanos

![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.x-6DB33F?logo=springboot)
![React](https://img.shields.io/badge/React-18-61DAFB?logo=react)
![TypeScript](https://img.shields.io/badge/TypeScript-5-3178C6?logo=typescript)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16+-4169E1?logo=postgresql)
![MongoDB](https://img.shields.io/badge/MongoDB-7+-47A248?logo=mongodb)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker)

O **RHFlow** é uma plataforma web corporativa para centralização e automação de processos de Recursos Humanos, abrangendo o ciclo de vida completo de colaboradores, estrutura organizacional, gestão documental com limite controlado, férias, controle de acesso baseado em perfis (RBAC) e trilha de auditoria imutável.

- **Aplicação Web (Produção):** [https://rhflow.dev.br](https://rhflow.dev.br)
- **API REST (Produção):** [https://api.rhflow.dev.br](https://api.rhflow.dev.br)
- **Documentação do Back-End & Relatório de Testes CRUD (Entrega 7):** [`backend/README.md`](./backend/README.md)

---

## Sumário

- [Visão Geral e Módulos](#visão-geral-e-módulos)
- [Arquitetura e Stack Tecnológica](#arquitetura-e-stack-tecnológica)
- [Segurança e Blindagem](#segurança-e-blindagem)
- [Estrutura do Repositório](#estrutura-do-repositório)
- [Variáveis de Ambiente](#variáveis-de-ambiente)
- [Executando com Docker (Recomendado)](#executando-com-docker-recomendado)
- [Executando Localmente (Desenvolvimento)](#executando-localmente-desenvolvimento)
- [Credenciais Padrão (Seeder)](#credenciais-padrão-seeder)
- [Deploy em Nuvem](#deploy-em-nuvem)

---

## Visão Geral e Módulos

- **Dashboard Executivo:** Indicadores gerenciais em tempo real sobre quadro de colaboradores, distribuição por departamentos, contratos vigentes, férias e pendências documentais.
- **Gestão de Colaboradores (`Funcionários`):** Cadastro completo com dados pessoais, endereço, vínculos empregatícios, histórico funcional e visualização detalhada.
- **Estrutura Organizacional:** Gerenciamento de **Empresas**, **Departamentos** e **Cargos**.
- **Contratos e Férias:** Controle de vigência contratual, regimes de trabalho, períodos aquisitivos, solicitações e aprovações de férias.
- **Gestão Documental e Solicitações:** Upload e armazenamento de documentos individuais e fluxo de solicitação/entrega de documentos entre RH e colaboradores (limite configurado de **4 MB** por arquivo).
- **Controle de Acesso (RBAC):** Autenticação via **JWT** com gestão granular de **Usuários**, **Perfis** e **Permissões**.
- **Auditoria Distribuída:** Registro assíncrono de eventos críticos e alterações do sistema em banco NoSQL (**MongoDB**), mantendo o banco transacional desacoplado.

---

## Arquitetura e Stack Tecnológica

O sistema adota uma arquitetura desacoplada cliente-servidor com **persistência poliglota**:

### Back-End (`backend/`)
- **Linguagem & Framework:** Java 17, Spring Boot (Web, Security, Data JPA, Data MongoDB, Validation, Mail)
- **Banco Relacional:** PostgreSQL (dados transacionais, integridade referencial e regras de negócio)
- **Versionamento de Schema:** Flyway Migrations (`V1` a `V20+`)
- **Banco Não Relacional:** MongoDB / MongoDB Atlas (`rhflow_audit` para logs de auditoria)
- **Comunicação Externa:** `RestClient` nativo para integração com APIs de verificação (Cloudflare Turnstile) e `JavaMailSender` (SMTP) para notificações e recuperação de senha.

> **Persistência e Testes de CRUD:** Os detalhes técnicos de conexão com PostgreSQL/MongoDB, migrations do Flyway, tratamento de erros e o **relatório simplificado de testes de CRUD com evidências** estão documentados em [`backend/README.md`](./backend/README.md).

### Front-End (`frontend/`)
- **Core:** React, TypeScript e Vite
- **Roteamento & Estado:** React Router DOM (SPA com fallback de rotas)
- **Estilização & UI:** Tailwind CSS / componentes responsivos com suporte a tema escuro
- **Segurança no Cliente:** `@marsidev/react-turnstile` para validação humana no fluxo de recuperação de senha

### Infraestrutura & DevOps
- **Containerização:** Docker (builds multi-stage para Maven/JRE e Node/Nginx) e Docker Compose
- **Servidor Web SPA:** Nginx configurado com `try_files` para rotas React e `client_max_body_size 5M` (margem para requisições multipart contendo arquivos de até **4 MB**)
- **Hospedagem & DNS:** Render (Web Service + Static Site) e Cloudflare (DNS, SSL e Turnstile)

---

## Segurança e Blindagem

O RHFlow implementa múltiplas camadas de proteção tanto nos endpoints autenticados quanto nas rotas públicas:

1. **Autenticação Stateless (JWT):** Tokens assinados com chave secreta (`JWT_SECRET`) e validação de permissões por perfil.
2. **Proteção contra Bots (Cloudflare Turnstile):** Validação server-side (`/siteverify`) obrigatória na solicitação de recuperação de senha.
3. **Rate Limiting por IP:** Bloqueio de rajadas de requisições (`HTTP 429 Too Many Requests`) nos endpoints públicos de autenticação, com extração real do IP do cliente via headers `CF-Connecting-IP` e `X-Forwarded-For`.
4. **Blindagem de Recuperação de Senha:**
   - **Anti-enumeração:** Resposta neutra (`HTTP 200 OK`) independente de o e-mail existir ou estar ativo na base.
   - **Cooldown de 60 segundos:** Impede reenvios consecutivos para o mesmo endereço em menos de 1 minuto.
   - **Proteção contra Brute-Force de OTP:** Invalidação automática do código de 6 dígitos após **5 tentativas incorretas**.
5. **Controle de Upload:** Limite rígido de **4 MB** por arquivo validado no front-end, Spring Multipart/Services e margem de **5 MB** de payload total no Nginx.

---

## Estrutura do Repositório

```text
RHFlow/
├── backend/
│   ├── docs/
│   │   └── evidencias/              # Capturas de tela dos testes de CRUD (Entrega 7)
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/rhflow/backend/
│   │   │   │   ├── config/          # Segurança, CORS, JWT, Rate Limit e Seeders
│   │   │   │   ├── controller/      # Endpoints REST
│   │   │   │   ├── dto/             # Objetos de transferência e validações
│   │   │   │   ├── model/           # Entidades JPA (PostgreSQL) e Documents (MongoDB)
│   │   │   │   ├── repository/      # Repositórios Spring Data JPA e MongoDB
│   │   │   │   └── service/         # Regras de negócio, SMTP e TurnstileService
│   │   │   └── resources/
│   │   │       ├── db/migration/    # Scripts SQL versionados pelo Flyway
│   │   │       └── application.properties
│   │   └── test/                    # Testes unitários e de integração
│   ├── Dockerfile
│   ├── pom.xml
│   └── README.md                    # Documentação técnica do Back-End e Relatório CRUD
├── frontend/
│   ├── src/
│   │   ├── components/              # Componentes reutilizáveis e fluxo de Auth
│   │   ├── pages/                   # Telas dos módulos (Dashboard, Funcionários, etc.)
│   │   ├── services/                # Clientes HTTP e integração com a API
│   │   └── ...
│   ├── Dockerfile
│   ├── nginx.conf
│   └── package.json
├── docker-compose.yml
└── README.md
```

---

## Variáveis de Ambiente

### Back-End (`backend`)

| Variável | Descrição | Exemplo |
| :--- | :--- | :--- |
| `DB_URL` | URL JDBC do PostgreSQL | `jdbc:postgresql://localhost:5432/rhflow` |
| `DB_USERNAME` | Usuário do PostgreSQL | `postgres` |
| `DB_PASSWORD` | Senha do PostgreSQL | `sua_senha_segura` |
| `MONGO_URI` | String de conexão do MongoDB | `mongodb://localhost:27017/rhflow_audit` |
| `JWT_SECRET` | Chave Base64 para assinatura dos tokens JWT | *(chave aleatória 256-bit)* |
| `CORS_ALLOWED_ORIGINS` | Origens permitidas separadas por vírgula | `http://localhost:5173,https://rhflow.dev.br` |
| `MAIL_USERNAME` | Usuário de autenticação SMTP | `seu_email@gmail.com` |
| `MAIL_PASSWORD` | Senha ou App Password SMTP | `sua_senha_de_app` |
| `MAIL_FROM` | Remetente exibido nos e-mails enviados | `contato@rhflow.dev.br` |
| `TURNSTILE_ENABLED` | Ativa/desativa a validação do Cloudflare Turnstile | `true` |
| `TURNSTILE_SECRET_KEY` | Chave secreta do widget Cloudflare Turnstile | `1x0000000000000000000000000000000AA` *(teste)* |
| `ADMIN_NAME` | Nome do administrador inicial criado pelo seeder | `Administrador RHFlow` |
| `ADMIN_EMAIL` | E-mail do administrador inicial | `admin@rhflow.com` |
| `ADMIN_PASSWORD` | Senha do administrador inicial | `Admin@123` |

### Front-End (`frontend/.env`)

| Variável | Descrição | Exemplo |
| :--- | :--- | :--- |
| `VITE_API_URL` | URL base da API REST | `http://localhost:8080` |
| `VITE_TURNSTILE_SITE_KEY` | Chave pública (Site Key) do Cloudflare Turnstile | `1x00000000000000000000AA` *(teste)* |

---

## Executando com Docker (Recomendado)

Para subir toda a infraestrutura (**PostgreSQL + MongoDB + Back-End + Front-End Nginx**) com um único comando:

1. Certifique-se de ter o **Docker** e o **Docker Compose** instalados.
2. Na raiz do projeto (`RHFlow/`), execute:

```bash
docker compose up -d --build
```

3. Acesse os serviços:
   - **Front-End:** `http://localhost:3000`
   - **Back-End API:** `http://localhost:8080`

Para encerrar os containers mantendo os dados persistidos nos volumes:

```bash
docker compose down
```

---

## Executando Localmente (Desenvolvimento)

### Pré-requisitos
- **Java JDK 17+** e **Maven 3.9+**
- **Node.js 20+** e **npm**
- Instâncias ativas de **PostgreSQL 16+** e **MongoDB 7+**

### 1. Subir o Back-End
```bash
cd backend
./mvnw spring-boot:run
```
> O Flyway aplicará automaticamente todas as migrations e os seeders criarão os perfis e o usuário administrador inicial.

### 2. Subir o Front-End
Crie o arquivo `frontend/.env` com `VITE_API_URL=http://localhost:8080` e `VITE_TURNSTILE_SITE_KEY=1x00000000000000000000AA`, e execute:
```bash
cd frontend
npm install
npm run dev
```
> A interface estará disponível em `http://localhost:5173`.

---

## Credenciais Padrão (Seeder)

Na primeira inicialização com banco limpo, o sistema provisiona automaticamente o perfil de Administrador Geral:

- **E-mail:** `admin@rhflow.com`
- **Senha:** `Admin@123`

*(Altere as credenciais padrão em ambientes de produção por meio das variáveis `ADMIN_EMAIL` e `ADMIN_PASSWORD`).*

---

## Deploy em Nuvem

- **Back-End (`api.rhflow.dev.br`):** Implantado no **Render** via `backend/Dockerfile` (build Maven multi-stage), conectado a banco **PostgreSQL** gerenciado e cluster **MongoDB Atlas**.
- **Front-End (`rhflow.dev.br`):** Implantado no **Render Static Site** (`npm run build` $\rightarrow$ `dist/`) com regra de rewrite `/*` $\rightarrow$ `/index.html` para suporte a rotas SPA e DNS gerenciado pela **Cloudflare**.
