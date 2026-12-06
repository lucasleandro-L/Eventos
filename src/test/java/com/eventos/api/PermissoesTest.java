package com.eventos.api;

import com.eventos.api.dto.*;
import com.eventos.api.model.Perfil;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PermissoesTest {

    @LocalServerPort
    private int port;

    private RestClient client;

    private String tokenAdmin;
    private UsuarioResponse organizadorA;
    private String tokenOrganizadorA;
    private UsuarioResponse organizadorB;
    private String tokenOrganizadorB;
    private UsuarioResponse participanteA;
    private String tokenParticipanteA;
    private UsuarioResponse participanteB;
    private String tokenParticipanteB;
    private CategoriaResponse categoriaBase;

    @BeforeAll
    void setup() {
        this.client = RestClient.create("http://localhost:" + port + "/api/v1");

        LoginResponse loginAdmin = client.post()
                .uri("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new LoginRequest("admin@eventos.com", "Admin@123"))
                .retrieve()
                .body(LoginResponse.class);
        assertNotNull(loginAdmin);
        this.tokenAdmin = loginAdmin.token();

        this.organizadorA = criarUsuarioViaAdmin("Organizador Alpha", Perfil.ORGANIZADOR);
        this.tokenOrganizadorA = autenticar(organizadorA.email(), "Senha@1234");

        this.organizadorB = criarUsuarioViaAdmin("Organizador Beta", Perfil.ORGANIZADOR);
        this.tokenOrganizadorB = autenticar(organizadorB.email(), "Senha@1234");

        this.participanteA = cadastrarParticipante("Participante Um");
        this.tokenParticipanteA = autenticar(participanteA.email(), "Senha@123");

        this.participanteB = cadastrarParticipante("Participante Dois");
        this.tokenParticipanteB = autenticar(participanteB.email(), "Senha@123");

        this.categoriaBase = client.post()
                .uri("/categorias")
                .header("Authorization", "Bearer " + tokenOrganizadorA)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CategoriaRequest("Tecnologia " + sufixo(), "Categoria de teste"))
                .retrieve()
                .body(CategoriaResponse.class);
    }

    private String sufixo() {
        return UUID.randomUUID().toString().substring(0, 6);
    }

    private String autenticar(String email, String senha) {
        LoginResponse resp = client.post()
                .uri("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new LoginRequest(email, senha))
                .retrieve()
                .body(LoginResponse.class);
        assertNotNull(resp);
        return resp.token();
    }

    private UsuarioResponse criarUsuarioViaAdmin(String nome, Perfil perfil) {
        String email = perfil.name().toLowerCase() + "." + sufixo() + "@teste.com";
        return client.post()
                .uri("/usuarios")
                .header("Authorization", "Bearer " + tokenAdmin)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new UsuarioRequest(nome, email, "Senha@1234", perfil))
                .retrieve()
                .body(UsuarioResponse.class);
    }

    private UsuarioResponse cadastrarParticipante(String nome) {
        String email = "part." + sufixo() + "@teste.com";
        return client.post()
                .uri("/auth/cadastro")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CadastroRequest(nome, email, "Senha@123"))
                .retrieve()
                .body(UsuarioResponse.class);
    }

    private EventoResponse criarEvento(UsuarioResponse organizador, String token, int capacidade) {
        return client.post()
                .uri("/eventos")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new EventoRequest(
                        "Workshop " + sufixo(),
                        "Descrição do evento",
                        LocalDate.now().plusDays(15),
                        "Auditório 1",
                        8,
                        capacidade,
                        categoriaBase.id(),
                        organizador.id()
                ))
                .retrieve()
                .body(EventoResponse.class);
    }

    // ==================== 1. AUTENTICAÇÃO (401 Unauthorized) ====================

    @Test
    void test01_cadastroPublicoCriaUsuarioComPerfilParticipante() {
        UsuarioResponse criado = cadastrarParticipante("Aluno Teste");
        assertNotNull(criado.id());
        assertEquals("PARTICIPANTE", criado.perfil());
        assertTrue(criado.ativo());
    }

    @Test
    void test02_loginValidoRetornaTokenJwtEPerfil() {
        LoginResponse resp = client.post()
                .uri("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new LoginRequest(participanteA.email(), "Senha@123"))
                .retrieve()
                .body(LoginResponse.class);

        assertNotNull(resp);
        assertEquals("Bearer", resp.tipo());
        assertEquals("PARTICIPANTE", resp.perfil());
        assertFalse(resp.token().isBlank());
    }

    @Test
    void test03_loginComSenhaInvalidaRetorna401Unauthorized() {
        HttpStatusCodeException ex = assertThrows(HttpStatusCodeException.class, () ->
                client.post()
                        .uri("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(new LoginRequest(participanteA.email(), "SenhaErrada999"))
                        .retrieve()
                        .toBodilessEntity()
        );
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }

    @Test
    void test04_acessoSemTokenOuTokenInvalidoRetorna401Unauthorized() {
        HttpStatusCodeException semToken = assertThrows(HttpStatusCodeException.class, () ->
                client.get().uri("/eventos").retrieve().toBodilessEntity()
        );
        assertEquals(HttpStatus.UNAUTHORIZED, semToken.getStatusCode());

        HttpStatusCodeException tokenFalso = assertThrows(HttpStatusCodeException.class, () ->
                client.get()
                        .uri("/eventos")
                        .header("Authorization", "Bearer token.jwt.invalido")
                        .retrieve()
                        .toBodilessEntity()
        );
        assertEquals(HttpStatus.UNAUTHORIZED, tokenFalso.getStatusCode());
    }

    // ==================== 2. AUTORIZAÇÃO POR PERFIL (403 Forbidden) ====================

    @Test
    void test05_participanteNaoPodeCriarCategoriaRetorna403Forbidden() {
        HttpStatusCodeException ex = assertThrows(HttpStatusCodeException.class, () ->
                client.post()
                        .uri("/categorias")
                        .header("Authorization", "Bearer " + tokenParticipanteA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(new CategoriaRequest("Proibida " + sufixo(), "Negado"))
                        .retrieve()
                        .toBodilessEntity()
        );
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void test06_participanteNaoPodeCriarEventoRetorna403Forbidden() {
        HttpStatusCodeException ex = assertThrows(HttpStatusCodeException.class, () ->
                client.post()
                        .uri("/eventos")
                        .header("Authorization", "Bearer " + tokenParticipanteA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(new EventoRequest(
                                "Evento Indevido",
                                "Desc",
                                LocalDate.now().plusDays(10),
                                "Sala 1",
                                4,
                                20,
                                categoriaBase.id(),
                                organizadorA.id()
                        ))
                        .retrieve()
                        .toBodilessEntity()
        );
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void test07_organizadorNaoPodeListarUsuariosNemExcluirEventoRetorna403Forbidden() {
        HttpStatusCodeException listarUsuarios = assertThrows(HttpStatusCodeException.class, () ->
                client.get()
                        .uri("/usuarios")
                        .header("Authorization", "Bearer " + tokenOrganizadorA)
                        .retrieve()
                        .toBodilessEntity()
        );
        assertEquals(HttpStatus.FORBIDDEN, listarUsuarios.getStatusCode());

        EventoResponse evento = criarEvento(organizadorA, tokenOrganizadorA, 30);
        HttpStatusCodeException excluirEvento = assertThrows(HttpStatusCodeException.class, () ->
                client.delete()
                        .uri("/eventos/" + evento.id())
                        .header("Authorization", "Bearer " + tokenOrganizadorA)
                        .retrieve()
                        .toBodilessEntity()
        );
        assertEquals(HttpStatus.FORBIDDEN, excluirEvento.getStatusCode());
    }

    // ==================== 3. RESTRIÇÃO AOS PRÓPRIOS RECURSOS (403 Forbidden) ====================

    @Test
    void test08_participanteNaoPodeInscreverOutroUsuarioRetorna403Forbidden() {
        EventoResponse evento = criarEvento(organizadorA, tokenOrganizadorA, 30);

        HttpStatusCodeException ex = assertThrows(HttpStatusCodeException.class, () ->
                client.post()
                        .uri("/eventos/" + evento.id() + "/inscricoes")
                        .header("Authorization", "Bearer " + tokenParticipanteA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(new InscricaoRequest(participanteB.id()))
                        .retrieve()
                        .toBodilessEntity()
        );
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void test09_participanteNaoPodeCancelarInscricaoDeOutroUsuarioRetorna403Forbidden() {
        EventoResponse evento = criarEvento(organizadorA, tokenOrganizadorA, 30);
        InscricaoResponse inscricaoB = client.post()
                .uri("/eventos/" + evento.id() + "/inscricoes")
                .header("Authorization", "Bearer " + tokenParticipanteB)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new InscricaoRequest(participanteB.id()))
                .retrieve()
                .body(InscricaoResponse.class);
        assertNotNull(inscricaoB);

        HttpStatusCodeException ex = assertThrows(HttpStatusCodeException.class, () ->
                client.patch()
                        .uri("/inscricoes/" + inscricaoB.id() + "/cancelar")
                        .header("Authorization", "Bearer " + tokenParticipanteA)
                        .retrieve()
                        .toBodilessEntity()
        );
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void test10_organizadorNaoPodeCancelarOuGerenciarEventoDeOutroOrganizadorRetorna403Forbidden() {
        EventoResponse eventoDeA = criarEvento(organizadorA, tokenOrganizadorA, 30);

        HttpStatusCodeException cancelar = assertThrows(HttpStatusCodeException.class, () ->
                client.patch()
                        .uri("/eventos/" + eventoDeA.id() + "/cancelar")
                        .header("Authorization", "Bearer " + tokenOrganizadorB)
                        .retrieve()
                        .toBodilessEntity()
        );
        assertEquals(HttpStatus.FORBIDDEN, cancelar.getStatusCode());

        HttpStatusCodeException listarInscritos = assertThrows(HttpStatusCodeException.class, () ->
                client.get()
                        .uri("/eventos/" + eventoDeA.id() + "/inscricoes")
                        .header("Authorization", "Bearer " + tokenOrganizadorB)
                        .retrieve()
                        .toBodilessEntity()
        );
        assertEquals(HttpStatus.FORBIDDEN, listarInscritos.getStatusCode());
    }

    // ==================== 4. FUNCIONALIDADES DA API (Fluxo Completo & Regras) ====================

    @Test
    void test11_fluxoCompletoInscricaoPresencaCertificadoEValidacaoPublica() {
        EventoResponse evento = criarEvento(organizadorA, tokenOrganizadorA, 20);

        // 1. Participante realiza a própria inscrição
        InscricaoResponse inscricao = client.post()
                .uri("/eventos/" + evento.id() + "/inscricoes")
                .header("Authorization", "Bearer " + tokenParticipanteA)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new InscricaoRequest(participanteA.id()))
                .retrieve()
                .body(InscricaoResponse.class);
        assertNotNull(inscricao);
        assertEquals("ATIVA", inscricao.status());

        // 2. Organizador dono do evento confirma presença
        InscricaoResponse comPresenca = client.patch()
                .uri("/inscricoes/" + inscricao.id() + "/presenca")
                .header("Authorization", "Bearer " + tokenOrganizadorA)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new PresencaRequest(true))
                .retrieve()
                .body(InscricaoResponse.class);
        assertNotNull(comPresenca);
        assertTrue(comPresenca.presente());

        // 3. Organizador dono do evento emite certificado
        CertificadoResponse certificado = client.post()
                .uri("/inscricoes/" + inscricao.id() + "/certificado")
                .header("Authorization", "Bearer " + tokenOrganizadorA)
                .retrieve()
                .body(CertificadoResponse.class);
        assertNotNull(certificado);
        assertNotNull(certificado.codigoValidacao());

        // 4. Validação pública do certificado sem autenticação
        ValidacaoCertificadoResponse validacao = client.get()
                .uri("/certificados/validar/" + certificado.codigoValidacao())
                .retrieve()
                .body(ValidacaoCertificadoResponse.class);
        assertNotNull(validacao);
        assertTrue(validacao.valido());
    }

    @Test
    void test12_inscricaoDuplicadaNoMesmoEventoRetorna409Conflict() {
        EventoResponse evento = criarEvento(organizadorA, tokenOrganizadorA, 20);

        client.post()
                .uri("/eventos/" + evento.id() + "/inscricoes")
                .header("Authorization", "Bearer " + tokenParticipanteA)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new InscricaoRequest(participanteA.id()))
                .retrieve()
                .toBodilessEntity();

        HttpStatusCodeException duplicada = assertThrows(HttpStatusCodeException.class, () ->
                client.post()
                        .uri("/eventos/" + evento.id() + "/inscricoes")
                        .header("Authorization", "Bearer " + tokenParticipanteA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(new InscricaoRequest(participanteA.id()))
                        .retrieve()
                        .toBodilessEntity()
        );
        assertEquals(HttpStatus.CONFLICT, duplicada.getStatusCode());
    }

    // ==================== 5. REGRAS DE NEGÓCIO E VALIDAÇÕES ====================

    @Test
    void test13_criarEventoComDataPassadaRetorna400BadRequest() {
        HttpStatusCodeException ex = assertThrows(HttpStatusCodeException.class, () ->
                client.post()
                        .uri("/eventos")
                        .header("Authorization", "Bearer " + tokenOrganizadorA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(new EventoRequest(
                                "Evento Passado",
                                "Desc",
                                LocalDate.now().minusDays(2),
                                "Sala 1",
                                4,
                                20,
                                categoriaBase.id(),
                                organizadorA.id()
                        ))
                        .retrieve()
                        .toBodilessEntity()
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void test14_emitirCertificadoSemPresencaConfirmadaRetorna400BadRequest() {
        EventoResponse evento = criarEvento(organizadorA, tokenOrganizadorA, 20);
        InscricaoResponse inscricao = client.post()
                .uri("/eventos/" + evento.id() + "/inscricoes")
                .header("Authorization", "Bearer " + tokenParticipanteA)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new InscricaoRequest(participanteA.id()))
                .retrieve()
                .body(InscricaoResponse.class);
        assertNotNull(inscricao);

        HttpStatusCodeException ex = assertThrows(HttpStatusCodeException.class, () ->
                client.post()
                        .uri("/inscricoes/" + inscricao.id() + "/certificado")
                        .header("Authorization", "Bearer " + tokenOrganizadorA)
                        .retrieve()
                        .toBodilessEntity()
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void test15_inscricaoEmEventoLotadoRetorna409Conflict() {
        EventoResponse eventoLotado = criarEvento(organizadorA, tokenOrganizadorA, 1);

        client.post()
                .uri("/eventos/" + eventoLotado.id() + "/inscricoes")
                .header("Authorization", "Bearer " + tokenParticipanteA)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new InscricaoRequest(participanteA.id()))
                .retrieve()
                .toBodilessEntity();

        HttpStatusCodeException ex = assertThrows(HttpStatusCodeException.class, () ->
                client.post()
                        .uri("/eventos/" + eventoLotado.id() + "/inscricoes")
                        .header("Authorization", "Bearer " + tokenParticipanteB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(new InscricaoRequest(participanteB.id()))
                        .retrieve()
                        .toBodilessEntity()
        );
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void test16_excluirCategoriaComEventoVinculadoRetorna400BadRequest() {
        criarEvento(organizadorA, tokenOrganizadorA, 10);

        HttpStatusCodeException ex = assertThrows(HttpStatusCodeException.class, () ->
                client.delete()
                        .uri("/categorias/" + categoriaBase.id())
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .retrieve()
                        .toBodilessEntity()
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void test17_cadastroComDadosInvalidosRetorna422UnprocessableEntity() {
        HttpStatusCodeException ex = assertThrows(HttpStatusCodeException.class, () ->
                client.post()
                        .uri("/auth/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(new CadastroRequest("", "email-invalido", "123"))
                        .retrieve()
                        .toBodilessEntity()
        );
        assertEquals(422, ex.getStatusCode().value());
    }

    // ==================== 6. COMPLEMENTO DE CRUD, REGRAS E VALIDAÇÕES ====================

    @Test
    void test18_crudEventoConsultaAtualizacaoEExclusaoComSucesso() {
        EventoResponse criado = criarEvento(organizadorA, tokenOrganizadorA, 40);

        EventoResponse consultado = client.get()
                .uri("/eventos/" + criado.id())
                .header("Authorization", "Bearer " + tokenParticipanteA)
                .retrieve()
                .body(EventoResponse.class);
        assertNotNull(consultado);
        assertEquals(criado.titulo(), consultado.titulo());

        EventoResponse atualizado = client.put()
                .uri("/eventos/" + criado.id())
                .header("Authorization", "Bearer " + tokenOrganizadorA)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new EventoRequest(
                        "Titulo Atualizado " + sufixo(),
                        "Nova descrição",
                        LocalDate.now().plusDays(20),
                        "Auditório 2",
                        12,
                        50,
                        categoriaBase.id(),
                        organizadorA.id()
                ))
                .retrieve()
                .body(EventoResponse.class);
        assertNotNull(atualizado);
        assertEquals(50, atualizado.capacidade());

        var respDelete = client.delete()
                .uri("/eventos/" + criado.id())
                .header("Authorization", "Bearer " + tokenAdmin)
                .retrieve()
                .toBodilessEntity();
        assertEquals(HttpStatus.NO_CONTENT, respDelete.getStatusCode());
    }

    @Test
    void test19_crudCategoriaListagemEAtualizacaoComSucesso() {
        CategoriaResponse criada = client.post()
                .uri("/categorias")
                .header("Authorization", "Bearer " + tokenOrganizadorA)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CategoriaRequest("Categoria CRUD " + sufixo(), "Desc inicial"))
                .retrieve()
                .body(CategoriaResponse.class);
        assertNotNull(criada);

        CategoriaResponse atualizada = client.put()
                .uri("/categorias/" + criada.id())
                .header("Authorization", "Bearer " + tokenOrganizadorA)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CategoriaRequest("Categoria Editada " + sufixo(), "Desc nova"))
                .retrieve()
                .body(CategoriaResponse.class);
        assertNotNull(atualizada);
        assertEquals("Desc nova", atualizada.descricao());
    }

    @Test
    void test20_participanteCancelaPropriaInscricaoELiberaVaga() {
        EventoResponse evento = criarEvento(organizadorA, tokenOrganizadorA, 1);

        InscricaoResponse inscricao = client.post()
                .uri("/eventos/" + evento.id() + "/inscricoes")
                .header("Authorization", "Bearer " + tokenParticipanteA)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new InscricaoRequest(participanteA.id()))
                .retrieve()
                .body(InscricaoResponse.class);
        assertNotNull(inscricao);

        InscricaoResponse cancelada = client.patch()
                .uri("/inscricoes/" + inscricao.id() + "/cancelar")
                .header("Authorization", "Bearer " + tokenParticipanteA)
                .retrieve()
                .body(InscricaoResponse.class);
        assertNotNull(cancelada);
        assertEquals("CANCELADA", cancelada.status());

        EventoResponse aposCancelamento = client.get()
                .uri("/eventos/" + evento.id())
                .header("Authorization", "Bearer " + tokenParticipanteA)
                .retrieve()
                .body(EventoResponse.class);
        assertNotNull(aposCancelamento);
        assertEquals(1, aposCancelamento.vagasDisponiveis());
    }

    @Test
    void test21_inscricaoEmEventoCanceladoRetorna400BadRequest() {
        EventoResponse evento = criarEvento(organizadorA, tokenOrganizadorA, 20);

        client.patch()
                .uri("/eventos/" + evento.id() + "/cancelar")
                .header("Authorization", "Bearer " + tokenOrganizadorA)
                .retrieve()
                .toBodilessEntity();

        HttpStatusCodeException ex = assertThrows(HttpStatusCodeException.class, () ->
                client.post()
                        .uri("/eventos/" + evento.id() + "/inscricoes")
                        .header("Authorization", "Bearer " + tokenParticipanteA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(new InscricaoRequest(participanteA.id()))
                        .retrieve()
                        .toBodilessEntity()
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void test22_consultaDeRecursoInexistenteRetorna404NotFound() {
        HttpStatusCodeException ex = assertThrows(HttpStatusCodeException.class, () ->
                client.get()
                        .uri("/eventos/999999")
                        .header("Authorization", "Bearer " + tokenParticipanteA)
                        .retrieve()
                        .toBodilessEntity()
        );
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void test23_criarEventoComCapacidadeZeroOuNegativaRetorna422() {
        HttpStatusCodeException ex = assertThrows(HttpStatusCodeException.class, () ->
                client.post()
                        .uri("/eventos")
                        .header("Authorization", "Bearer " + tokenOrganizadorA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(new EventoRequest(
                                "Evento Inválido",
                                "Desc",
                                LocalDate.now().plusDays(5),
                                "Auditório",
                                4,
                                0,
                                categoriaBase.id(),
                                organizadorA.id()
                        ))
                        .retrieve()
                        .toBodilessEntity()
        );
        assertEquals(422, ex.getStatusCode().value());
    }
}