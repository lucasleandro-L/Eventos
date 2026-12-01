# Eventos API

API RESTful desenvolvida em **Java 21** e **Spring Boot** para gerenciamento completo de eventos acadêmicos e corporativos, contemplando autenticação via **JWT**, controle de acesso baseado em perfis (**RBAC**), gestão de inscrições com controle de capacidade, registro de presença e emissão/validação pública de certificados.

---

## Tecnologias Utilizadas

* **Linguagem:** Java 21
* **Framework:** Spring Boot 3 (Web, Data JPA, Security, Validation)
* **Autenticação & Segurança:** Spring Security + JSON Web Token (JWT) + BCrypt
* **Banco de Dados:** PostgreSQL (produção/homologação) e H2 Database (testes automatizados)
* **Documentação:** Springdoc OpenAPI 3 (Swagger UI)
* **Produtividade & Build:** Lombok e Maven Wrapper (`mvnw`)
* **Containerização:** Docker

---

## Funcionalidades e Regras de Negócio

### Autenticação e Controle de Acesso (RBAC)
* Autenticação stateless via **Bearer Token (JWT)** com expiração configurável.
* Criação automática do usuário administrador inicial via variáveis de ambiente (`ADMIN_EMAIL` e `ADMIN_PASSWORD`).
* Três níveis de permissão: **`ADMIN`**, **`ORGANIZADOR`** e **`PARTICIPANTE`**.

### Usuários
* Cadastro com validação de e-mail único (case-insensitive) e criptografia de senha com **BCrypt**.
* **Inativação lógica (`ativo = false`):** usuários inativos mantêm histórico íntegro, mas ficam impedidos de organizar eventos ou realizar novas inscrições.

### Categorias
* CRUD completo de categorias de eventos com validação de unicidade de nome.
* Bloqueio de exclusão caso existam eventos vinculados à categoria.

### Eventos
* Criação, edição, listagem (com filtros por `status` e `categoriaId`), cancelamento e exclusão.
* Validação contra datas retroativas e vínculo obrigatório com um organizador ativo.
* Apenas o organizador responsável pelo evento ou um `ADMIN` pode editar ou cancelar o evento.
* Eventos com inscrições vinculadas não podem ser excluídos fisicamente (devem ser cancelados).

### Inscrições e Presença
* Inscrição de participantes ativos em eventos com status `ATIVO`.
* Bloqueio de inscrição duplicada ativa no mesmo evento e validação automática de **capacidade máxima**.
* Registro de presença (`presente = true/false`) restrito ao organizador do evento ou `ADMIN`.

### Certificados
* Emissão permitida apenas para inscrições ativas com **presença confirmada** em eventos não cancelados.
* Geração de código único (**UUID**) para **validação pública** da autenticidade do certificado.

### Padrões Arquiteturais
* **Tratamento Global de Exceções (`GlobalExceptionHandler`):** respostas padronizadas (`ErroResponse`) para os códigos HTTP `400`, `401`, `403`, `404`, `405`, `409`, `422` e `500`.
* **Integridade Transacional:** uso de `@Transactional` nas operações de escrita e `@Transactional(readOnly = true)` nas consultas da camada de serviço.

---

## Matriz de Permissões

| Perfil | Permissões Principais |
| :--- | :--- |
| **Público (sem token)** | Login (`POST /auth/login`), cadastro de usuário (`POST /usuarios`), consulta de eventos/categorias e validação de certificados por código. |
| **PARTICIPANTE** | Consultar e gerenciar o próprio perfil, realizar e cancelar suas próprias inscrições, listar e baixar seus certificados. |
| **ORGANIZADOR** | Todas as ações de participante + criar, editar e cancelar seus próprios eventos, listar inscritos, registrar presença e emitir certificados dos seus eventos. |
| **ADMIN** | Acesso irrestrito a todos os recursos, gerenciamento de categorias, usuários, eventos, inscrições e certificados. |

---

## Principais Endpoints

| Recurso | Método | Endpoint | Descrição |
| :--- | :--- | :--- | :--- |
| **Auth** | `POST` | `/auth/login` | Autentica usuário e retorna token JWT |
| **Usuários** | `POST` | `/usuarios` | Cadastra novo usuário |
| **Usuários** | `GET` | `/usuarios` | Lista usuários cadastrados (`ADMIN`) |
| **Usuários** | `DELETE` | `/usuarios/{id}` | Realiza inativação lógica do usuário |
| **Categorias** | `GET` / `POST` | `/categorias` | Lista ou cria categorias de eventos |
| **Eventos** | `GET` / `POST` | `/eventos` | Lista (com filtros) ou cria um novo evento |
| **Eventos** | `PATCH` | `/eventos/{id}/cancelar` | Cancela um evento ativo |
| **Inscrições** | `POST` | `/eventos/{eventoId}/inscricoes` | Inscreve participante no evento |
| **Inscrições** | `PATCH` | `/inscricoes/{id}/presenca` | Registra presença do participante |
| **Inscrições** | `PATCH` | `/inscricoes/{id}/cancelar` | Cancela uma inscrição ativa |
| **Certificados** | `POST` | `/inscricoes/{inscricaoId}/certificado` | Emite certificado para inscrição com presença |
| **Certificados** | `GET` | `/certificados/validar/{codigo}` | Valida publicamente um certificado pelo código UUID |

---

## Configuração e Variáveis de Ambiente

As credenciais e parâmetros sensíveis são externalizados via variáveis de ambiente no `application.properties`:

| Variável | Descrição | Valor Padrão |
| :--- | :--- | :--- |
| `DB_URL` | URL JDBC do PostgreSQL | `jdbc:postgresql://localhost:5432/eventos` |
| `DB_USERNAME` | Usuário do banco de dados | `postgres` |
| `DB_PASSWORD` | Senha do banco de dados | *(vazio)* |
| `JWT_SECRET` | Chave secreta HMAC para assinatura dos tokens JWT (mín. 32 caracteres) | *(obrigatório)* |
| `JWT_EXPIRATION_MINUTES` | Tempo de expiração do token em minutos | `60` |
| `ADMIN_EMAIL` | E-mail do administrador inicial | *(vazio)* |
| `ADMIN_PASSWORD` | Senha do administrador inicial | *(vazio)* |
| `PORT` | Porta HTTP da aplicação | `8080` |

### Execução Local com `application-local.properties`
Para rodar localmente sem expor senhas no controle de versão, crie o arquivo `src/main/resources/application-local.properties` (ignorado pelo `.gitignore`):

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/eventos
spring.datasource.username=postgres
spring.datasource.password=sua_senha
jwt.secret=sua-chave-secreta-local-com-no-minimo-32-caracteres
admin.email=admin@eventos.com
admin.password=Admin@1234
```

---

## Como Executar o Projeto

### Pré-requisitos
* **Java 21** instalado
* **PostgreSQL** em execução (ou banco compatível configurado)

### Passo a Passo
1. **Clone o repositório:**
   ```bash
   git clone [https://github.com/lucasleandro-L/Eventos.git](https://github.com/lucasleandro-L/Eventos.git)
   cd Eventos
   ```

2. **Configure as variáveis de ambiente** (ou crie o `application-local.properties` conforme indicado acima).

3. **Execute a aplicação:**
   ```bash
   # Linux / macOS
   ./mvnw spring-boot:run

   # Windows (PowerShell / CMD)
   .\mvnw.cmd spring-boot:run
   ```

4. **Acesse a documentação interativa (Swagger UI):**
    * URL: `http://localhost:8080/swagger-ui.html`
    * Clique em **Authorize** e informe `Bearer <seu_token_jwt>` para testar rotas protegidas.

---

## Testes Automatizados

O projeto conta com uma suíte de **18 testes automatizados** (JUnit 5 + Spring Boot Test + MockMvc) executados em banco isolado **H2 em memória**, cobrindo fluxos de autenticação, regras de negócio (capacidade, duplicidade, presença, emissão de certificado) e restrições de permissão por perfil.

Para executar toda a suíte:

```bash
# Linux / macOS
./mvnw clean test

# Windows
.\mvnw.cmd clean test
```

---

## Estrutura do Projeto

```text
src/
├── main/
│   ├── java/com/eventos/api/
│   │   ├── config/        # Configurações de segurança, OpenAPI/Swagger e carga inicial
│   │   ├── controller/    # Endpoints REST documentados com OpenAPI
│   │   ├── dto/           # Records de requisição e resposta com Bean Validation
│   │   ├── exception/     # Exceções de domínio e GlobalExceptionHandler
│   │   ├── model/         # Entidades JPA e enums de status/perfil
│   │   ├── repository/    # Interfaces Spring Data JPA
│   │   ├── security/      # Filtro JWT e provedor de tokens
│   │   └── service/       # Regras de negócio com controle transacional
│   └── resources/
│       └── application.properties
└── test/
    └── java/com/eventos/api/ # Testes automatizados de integração, regras e permissões
```