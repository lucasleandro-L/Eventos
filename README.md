# Eventos API

API RESTful desenvolvida em **Java 21** e **Spring Boot 4** para gerenciamento completo de eventos acadêmicos e corporativos, contemplando autenticação via **JWT**, controle de acesso baseado em perfis (**RBAC**) e propriedade de recursos, gestão de inscrições com controle de capacidade, registro de presença e emissão/validação pública de certificados.

---

## 1. Problema de Negócio e Objetivo

Instituições de ensino e organizadores de eventos frequentemente enfrentam descentralização no controle de divulgações, inscrições manuais em planilhas, dificuldade em controlar lotação de salas, falhas na apuração de presença e vulnerabilidade na emissão e validação de certificados.

**Objetivo da aplicação:** Centralizar todo o ciclo de vida de eventos em uma API REST segura, escalável e auditável, garantindo integridade nas regras de negócio (capacidade, unicidade de inscrição, controle de presença) e validação pública da autenticidade dos certificados emitidos.

---

## 2. Links da Aplicação Publicada

* **URL Base da API (Produção):** `https://[PREENCHER-URL-DO-RENDER].onrender.com/api/v1`
* **Documentação Interativa (Swagger UI):** `https://[PREENCHER-URL-DO-RENDER].onrender.com/swagger-ui.html`
* **Especificação OpenAPI (JSON):** `https://[PREENCHER-URL-DO-RENDER].onrender.com/v3/api-docs`

---

## 3. Tecnologias Utilizadas

| Tecnologia | Papel no Projeto |
| :--- | :--- |
| **Java 21** | Linguagem principal (uso de `records`, pattern matching e APIs modernas) |
| **Spring Boot 4.1.1** | Framework base para construção da API REST (`WebMVC`, `Data JPA`, `Validation`) |
| **Spring Security + OAuth2 Resource Server** | Autenticação stateless via **JWT (HMAC-SHA256)** e autorização por perfil (`RBAC`) |
| **BCrypt** | Algoritmo de hash seguro para armazenamento de senhas |
| **PostgreSQL (Supabase)** | Banco de dados relacional persistente em ambiente de produção e homologação |
| **H2 Database** | Banco relacional em memória isolado para execução da suíte de testes |
| **Springdoc OpenAPI 3** | Geração automática da documentação interativa Swagger UI com suporte a Bearer Token |
| **JUnit 5 + RestClient** | Testes automatizados de integração ponta a ponta |
| **Docker & Maven** | Empacotamento portátil e deploy contínuo em ambiente de produção |

---

## 4. Estrutura de Diretórios

```text
eventos-api/
├── src/
│   ├── main/
│   │   ├── java/com/eventos/api/
│   │   │   ├── config/          # SecurityConfig (JWT/RBAC), OpenApiConfig e DataInitializer
│   │   │   ├── controller/      # Endpoints REST organizados por domínio e tags OpenAPI
│   │   │   ├── dto/             # Records imutáveis de requisição/resposta com Bean Validation
│   │   │   ├── exception/       # Exceções de domínio e GlobalExceptionHandler padronizado
│   │   │   ├── model/           # Entidades JPA e Enums (Perfil, StatusEvento, StatusInscricao)
│   │   │   ├── repository/      # Interfaces Spring Data JPA
│   │   │   └── service/         # Regras de negócio, controle transacional e validação de propriedade
│   │   └── resources/
│   │       └── application.properties
│   └── test/
│       ├── java/com/eventos/api/
│       │   ├── EventosApiApplicationTests.java
│       │   └── PermissoesTest.java
│       └── resources/
│           └── application.properties
├── .dockerignore
├── .env.example
├── .gitignore
├── Dockerfile
├── pom.xml
└── README.md
```

---

## 5. Entidades Principais e Relacionamentos

* **`Usuario` (`usuarios`):** Armazena credenciais (`email` único, `senha` com hash BCrypt), `perfil` (`ADMIN`, `ORGANIZADOR`, `PARTICIPANTE`) e flag de inativação lógica (`ativo`).
* **`Categoria` (`categorias`):** Classifica os eventos (`nome` único e `descricao`). Relacionamento **1:N** com `Evento`.
* **`Evento` (`eventos`):** Representa o evento com `titulo`, `descricao`, `data_evento`, `local`, `carga_horaria`, `capacidade` e `status` (`ATIVO`, `CANCELADO`, `ENCERRADO`). Relacionamento **N:1** com `Categoria` e **N:1** com `Usuario` (`organizador_id`).
* **`Inscricao` (`inscricoes`):** Tabela associativa **N:N** entre `Usuario` e `Evento` com restrição de unicidade `(usuario_id, evento_id)`, `status` (`ATIVA`, `CANCELADA`) e controle de frequência (`presente`).
* **`Certificado` (`certificados`):** Relacionamento **1:1** com `Inscricao`, contendo `codigo_validacao` (UUID único) e `emitido_em`.

---

## 6. Evolução do Projeto (1AV → 2AV)

### Relatório de Evolução

| Item | Situação na 1AV | Ação Realizada na 2AV |
| :--- | :--- | :--- |
| **CRUD das entidades** | Implementado (Usuários, Categorias, Eventos, Inscrições, Certificados) | Revisado, padronizado sob prefixo `/api/v1` e integrado à camada de segurança |
| **Persistência** | Banco PostgreSQL configurado localmente | Validada integridade referencial, constraints únicas e persistência em produção (Supabase) com `ddl-auto=update` |
| **Relacionamentos** | Mapeados com JPA (`@ManyToOne`, `@OneToOne`) | Revisados com bloqueios de exclusão quando há vínculos ativos |
| **Regras de negócio** | Regras principais implementadas | Todas as 12 regras revisadas, validadas e cobertas por testes automatizados |
| **Validações** | Validações básicas nos DTOs | Padronizadas com Bean Validation (`@NotBlank`, `@Positive`, `@Email`, `@Size`) retornando HTTP `422` estruturado |
| **Segurança e Auth** | Planejada | Implementada autenticação stateless JWT (HS256), hash BCrypt, expiração configurável e proteção contra escalação de privilégio |
| **Autorização** | Planejada | Implementada matriz RBAC no `SecurityConfig` + validação de propriedade de recurso (`UsuarioAutenticadoService`) |
| **Testes** | Não implementados | Desenvolvida suíte com **24 testes automatizados** de integração cobrindo auth, RBAC, IDOR, CRUD, regras e validações |
| **Documentação e Deploy** | Swagger inicial e execução local | OpenAPI atualizado com Bearer Auth, README técnico completo, versionamento Git e deploy HTTPS |

### Melhorias Técnicas e Refatorações Realizadas

1. **Centralização da Validação de Identidade e Propriedade (`UsuarioAutenticadoService`):** Extração da lógica repetida de recuperação do usuário via `SecurityContextHolder` e verificação de posse de recurso (`exigirProprioUsuarioOuAdmin`, `exigirOrganizadorDoEventoOuAdmin`, `exigirAcessoAInscricao`), impedindo vulnerabilidades de IDOR (acesso indevido via alteração de ID na URL).
2. **Padronização Global de Exceções e Erros de Segurança (`GlobalExceptionHandler` + `SecurityConfig`):** Unificação de todas as respostas de erro no contrato `ErroResponse` (com timestamp, status, categoria, mensagem, caminho e lista de campos inválidos), garantindo distinção clara entre `401 Unauthorized` (token ausente/inválido/expirado) e `403 Forbidden` (perfil ou vínculo sem permissão).
3. **Externalização de Segredos e Proteção contra Escalação de Privilégio:** Remoção de chaves e senhas do código-fonte para variáveis de ambiente (`JWT_SECRET`, `DB_URL`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`) e separação entre `CadastroRequest` (público, força perfil `PARTICIPANTE`) e `UsuarioRequest` (restrito a `ADMIN`).

---

## 7. Perfis de Usuário e Matriz de Permissões

| Funcionalidade | Endpoint | Público | PARTICIPANTE | ORGANIZADOR | ADMIN |
|:----:|:----:|:-----:| :---: | :---: | :---: |
| Autenticar (Login JWT) | `POST /api/v1/auth/login` | Sim | Sim | Sim | Sim |
| Auto-cadastro (Participante) | `POST /api/v1/auth/cadastro` | Sim | — | — | — |
| Consultar próprio perfil | `GET /api/v1/auth/eu` | Não | Próprio | Próprio | Próprio |
| Gerenciar usuários (CRUD/Inativar) | `/api/v1/usuarios/**` | Não | Não | Não | Sim |
| Consultar inscrições/certificados do usuário | `GET /api/v1/usuarios/{id}/...` | Não | Próprio | Próprio | Sim |
| Listar / Consultar categorias e eventos | `GET /api/v1/categorias`, `/eventos` | Não | Sim | Sim | Sim |
| Criar / Editar categorias | `POST`, `PUT /api/v1/categorias` | Não | Não | Sim | Sim |
| Excluir categorias | `DELETE /api/v1/categorias/{id}` | Não | Não | Não | Sim |
| Criar evento | `POST /api/v1/eventos` | Não | Não | Próprio ID | Sim |
| Editar / Cancelar evento | `PUT`, `PATCH /api/v1/eventos/{id}` | Não | Não | Dono do evento | Sim |
| Excluir evento | `DELETE /api/v1/eventos/{id}` | Não | Não | Não | Sim |
| Inscrever-se em evento | `POST /api/v1/eventos/{id}/inscricoes` | Não | Próprio ID | Não | Não |
| Listar inscritos do evento | `GET /api/v1/eventos/{id}/inscricoes` | Não | Não | Dono do evento | Sim |
| Consultar inscrição por ID | `GET /api/v1/inscricoes/{id}` | Não | Própria | Dono do evento | Sim |
| Cancelar inscrição | `PATCH /api/v1/inscricoes/{id}/cancelar` | Não | Própria | Não | Sim |
| Registrar presença | `PATCH /api/v1/inscricoes/{id}/presenca` | Não | Não | Dono do evento | Sim |
| Emitir certificado | `POST /api/v1/inscricoes/{id}/certificado` | Não | Não | Dono do evento | Sim |
| Consultar certificado por ID | `GET /api/v1/certificados/{id}` | Não | Próprio | Dono do evento | Sim |
| Validar certificado por código UUID | `GET /api/v1/certificados/validar/{codigo}` | Sim | Sim | Sim | Sim |

---

## 8. Rastreabilidade de Requisitos e Regras de Negócio

| ID | Requisito / Regra de Negócio | Endpoint Relacionado | Status |
| :--- | :--- | :--- | :---: |
| **RF01** | Auto-cadastro público de participantes | `POST /api/v1/auth/cadastro` | Implementado |
| **RF02** | Autenticação com geração de token JWT e expiração | `POST /api/v1/auth/login` | Implementado |
| **RN01** | E-mail de usuário deve ser único (case-insensitive) | `POST /api/v1/auth/cadastro`, `/usuarios` | Implementado |
| **RN02** | Auto-cadastro força perfil `PARTICIPANTE` (impede escalação) | `POST /api/v1/auth/cadastro` | Implementado |
| **RN03** | Usuários inativos (`ativo = false`) não autenticam, não organizam e não se inscrevem | `POST /auth/login`, `/eventos`, `/inscricoes` | Implementado |
| **RN04** | Nome de categoria é único e categoria com eventos vinculados não pode ser excluída | `POST`, `DELETE /api/v1/categorias` | Implementado |
| **RN05** | Não é permitido criar ou editar evento com data passada | `POST`, `PUT /api/v1/eventos` | Implementado |
| **RN06** | Organizador só gerencia eventos e inscritos sob sua própria titularidade | `PUT`, `PATCH /eventos`, `GET /inscricoes` | Implementado |
| **RN07** | Evento com inscrições vinculadas não pode ser excluído fisicamente | `DELETE /api/v1/eventos/{id}` | Implementado |
| **RN08** | Inscrição permitida apenas em eventos com status `ATIVO` | `POST /api/v1/eventos/{id}/inscricoes` | Implementado |
| **RN09** | Bloqueio de inscrição ativa duplicada do mesmo usuário no mesmo evento | `POST /api/v1/eventos/{id}/inscricoes` | Implementado |
| **RN10** | Evento não pode exceder a capacidade máxima; cancelamento libera vaga | `POST /eventos/{id}/inscricoes`, `PATCH /cancelar` | Implementado |
| **RN11** | Presença só pode ser registrada em inscrição ativa pelo organizador dono ou ADMIN | `PATCH /api/v1/inscricoes/{id}/presenca` | Implementado |
| **RN12** | Certificado único emitido apenas para inscrição ativa com presença confirmada em evento não cancelado | `POST /api/v1/inscricoes/{id}/certificado` | Implementado |

---

## 9. Configuração, Instalação e Execução

### Pré-requisitos
* **Java 21** instalado
* **PostgreSQL** em execução (local ou em nuvem, como Supabase)

### Variáveis de Ambiente (`.env.example`)
Copie o arquivo `.env.example` e configure as variáveis no ambiente ou em `src/main/resources/application-local.properties` (ignorado pelo `.gitignore`):

| Variável | Descrição | Padrão |
| :--- | :--- | :--- |
| `PORT` | Porta HTTP do servidor | `8080` |
| `DB_URL` | String JDBC do PostgreSQL | `jdbc:postgresql://localhost:5432/eventos` |
| `DB_USERNAME` | Usuário do banco de dados | `postgres` |
| `DB_PASSWORD` | Senha do banco de dados | *(vazio)* |
| `DDL_AUTO` | Estratégia de schema Hibernate (`update` em produção) | `update` |
| `SHOW_SQL` | Exibição de queries SQL no log | `false` |
| `JWT_SECRET` | Chave secreta HMAC-SHA256 (mínimo 32 caracteres) | *(obrigatório)* |
| `JWT_EXPIRATION_MINUTES` | Tempo de validade do token JWT em minutos | `60` |
| `ADMIN_EMAIL` | E-mail do administrador inicial criado no startup | *(vazio)* |
| `ADMIN_PASSWORD` | Senha do administrador inicial | *(vazio)* |

### Inicialização do Banco e Execução Local

1. **Clone o repositório:**
   ```bash
   git clone [https://github.com/lucasleandro-L/Eventos.git](https://github.com/lucasleandro-L/Eventos.git)
   cd Eventos
   ```
2. **Inicialização do banco:** Ao iniciar a aplicação, o Hibernate (`spring.jpa.hibernate.ddl-auto=update`) cria/atualiza automaticamente as tabelas no PostgreSQL sem destruir dados existentes, e o `DataInitializer` provisiona o usuário `ADMIN` caso `ADMIN_EMAIL` e `ADMIN_PASSWORD` estejam definidos.
3. **Execute a API:**
   ```bash
   # Windows
   .\mvnw.cmd spring-boot:run

   # Linux / macOS
   ./mvnw spring-boot:run
   ```
4. **Acesse o Swagger UI:** `http://localhost:8080/swagger-ui.html`

---

## 10. Testes Automatizados

A suíte possui **24 testes automatizados** (`EventosApiApplicationTests` + `PermissoesTest`) executados contra um servidor HTTP real em porta aleatória e banco **H2 em memória** isolado (`create-drop`):

* **Autenticação e JWT (4 testes):** auto-cadastro, login válido com retorno de token e perfil, rejeição de credenciais inválidas (`401`) e bloqueio de rotas sem token ou com token adulterado (`401`).
* **Autorização e Controle de Acesso (6 testes):** bloqueio por perfil (`403` para participante criando categoria/evento, organizador listando usuários ou excluindo evento) e bloqueio de acesso a recursos de terceiros (`403` ao inscrever/cancelar inscrição de outro usuário ou gerenciar evento de outro organizador).
* **CRUD e Fluxo Completo (3 testes):** ciclo completo (inscrição → presença → emissão de certificado → validação pública UUID) e CRUD de eventos e categorias.
* **Regras de Negócio (7 testes):** inscrição duplicada (`409`), evento com data passada (`400`), certificado sem presença (`400`), evento lotado (`409`), exclusão de categoria com eventos (`400`), cancelamento liberando vaga e inscrição em evento cancelado (`400`).
* **Validação e Erros (4 testes):** carga do contexto Spring, payload inválido (`422`), recurso inexistente (`404`) e capacidade zero/negativa (`422`).

Para rodar os testes:
```bash
.\mvnw.cmd clean test
```

---

## 11. Integrantes e Responsabilidades Técnicas

* **Lucas Leandro:** Desenvolvimento integral da API (arquitetura Spring Boot, modelagem JPA, regras de negócio, segurança JWT/RBAC, suíte de 24 testes automatizados, documentação OpenAPI e deploy em produção).
* **Mateus Alves:** Apoio na revisão da documentação, validação funcional dos endpoints e elaboração dos slides de apresentação.