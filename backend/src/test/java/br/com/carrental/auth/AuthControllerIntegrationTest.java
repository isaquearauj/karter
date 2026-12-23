package br.com.carrental.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import br.com.carrental.TestcontainersConfiguration;
import br.com.carrental.cliente.Cliente;
import br.com.carrental.cliente.ClienteRepository;
import br.com.carrental.financeiro.LancamentoRepository;
import br.com.carrental.locacao.Locacao;
import br.com.carrental.locacao.LocacaoRepository;
import br.com.carrental.locacao.StatusLocacao;
import br.com.carrental.usuario.PerfilUsuario;
import br.com.carrental.usuario.Usuario;
import br.com.carrental.usuario.UsuarioRepository;
import br.com.carrental.veiculo.CategoriaVeiculo;
import br.com.carrental.veiculo.SituacaoVeiculo;
import br.com.carrental.veiculo.Veiculo;
import br.com.carrental.veiculo.VeiculoRepository;
import jakarta.servlet.http.Cookie;

/** Teste de integração completo de autenticação, sessão, CSRF SPA, força bruta e autorização por perfil. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuthControllerIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private LancamentoRepository lancamentoRepository;

    @Autowired
    private LocacaoRepository locacaoRepository;

    @Autowired
    private VeiculoRepository veiculoRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ControleTentativasLogin controleTentativas;

    private Usuario admin;
    private Usuario funcionario;

    @BeforeEach
    void prepararUsuarios() {
        limparEstado();
        admin = usuarioRepository.save(new Usuario(
                "Ana Admin", "admin@karter.dev", passwordEncoder.encode("karter123"), PerfilUsuario.ADMIN));
        funcionario = usuarioRepository.save(new Usuario(
                "Fábio Funcionário", "funcionario@karter.dev", passwordEncoder.encode("karter123"),
                PerfilUsuario.FUNCIONARIO));
    }

    @AfterEach
    void limparEstado() {
        controleTentativas.limpar();
        lancamentoRepository.deleteAll();
        locacaoRepository.deleteAll();
        veiculoRepository.deleteAll();
        clienteRepository.deleteAll();
        usuarioRepository.deleteAll();
    }

    private record SessaoSpa(MockHttpSession session, Cookie xsrfCookie) {
    }

    private Cookie obterCookieXsrf() throws Exception {
        MvcResult resultado = mvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andReturn();
        Cookie xsrf = resultado.getResponse().getCookie("XSRF-TOKEN");
        assertThat(xsrf).isNotNull();
        return xsrf;
    }

    private SessaoSpa fazerLogin(String email, String senha) throws Exception {
        Cookie xsrfInicial = obterCookieXsrf();
        String body = """
                {"email": "%s", "senha": "%s"}
                """.formatted(email, senha);

        MvcResult loginResult = mvc.perform(post("/api/v1/auth/login")
                        .cookie(xsrfInicial)
                        .header("X-XSRF-TOKEN", xsrfInicial.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();

        MockHttpSession sessao = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertThat(sessao).isNotNull();
        Cookie xsrfAtualizado = loginResult.getResponse().getCookie("XSRF-TOKEN");
        return new SessaoSpa(sessao, xsrfAtualizado != null ? xsrfAtualizado : xsrfInicial);
    }

    @Test
    void meSemSessaoRetorna401EEntregaCookieXsrfTokenParaSpa() throws Exception {
        MvcResult resultado = mvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.detail").value("Faça login para continuar."))
                .andReturn();

        Cookie xsrf = resultado.getResponse().getCookie("XSRF-TOKEN");
        assertThat(xsrf).isNotNull();
        assertThat(xsrf.getValue()).isNotBlank();
        assertThat(xsrf.isHttpOnly()).isFalse();
        assertThat(xsrf.getPath()).isEqualTo("/");
        assertThat(xsrf.getAttribute("SameSite")).isEqualTo("Lax");
    }

    @Test
    void loginComFluxoRealDeSpaIniciaSessaoETrocaIdContraSessionFixation() throws Exception {
        Cookie xsrf = obterCookieXsrf();
        MockHttpSession sessaoPrevia = new MockHttpSession();
        String idAnterior = sessaoPrevia.getId();

        MvcResult resultado = mvc.perform(post("/api/v1/auth/login")
                        .session(sessaoPrevia)
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "admin@karter.dev", "senha": "karter123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(admin.getId()))
                .andExpect(jsonPath("$.nome").value("Ana Admin"))
                .andExpect(jsonPath("$.email").value("admin@karter.dev"))
                .andExpect(jsonPath("$.perfil").value("ADMIN"))
                .andExpect(jsonPath("$.senhaHash").doesNotExist())
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andReturn();

        assertThat(sessaoPrevia.getId()).isNotEqualTo(idAnterior);
        assertThat(resultado.getResponse().getCookie("XSRF-TOKEN")).isNotNull();

        mvc.perform(get("/api/v1/auth/me").session(sessaoPrevia))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(admin.getId()))
                .andExpect(jsonPath("$.email").value("admin@karter.dev"));
    }

    @Test
    void loginInvalidoOuUsuarioInativoRetornam401ComMensagemIdentica() throws Exception {
        Usuario inativo = new Usuario("Inativo", "inativo@karter.dev",
                passwordEncoder.encode("karter123"), PerfilUsuario.FUNCIONARIO);
        inativo.atualizar("Inativo", "inativo@karter.dev", PerfilUsuario.FUNCIONARIO, false);
        usuarioRepository.save(inativo);

        Cookie xsrf = obterCookieXsrf();

        for (String body : new String[] {
                """
                {"email": "naoexiste@karter.dev", "senha": "karter123"}
                """,
                """
                {"email": "admin@karter.dev", "senha": "senha-errada"}
                """,
                """
                {"email": "inativo@karter.dev", "senha": "karter123"}
                """
        }) {
            mvc.perform(post("/api/v1/auth/login")
                            .cookie(xsrf)
                            .header("X-XSRF-TOKEN", xsrf.getValue())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value(401))
                    .andExpect(jsonPath("$.detail").value("E-mail ou senha inválidos."));
        }
    }

    @Test
    void bloqueiaLoginAposCincoFalhasERetorna429MesmoComSenhaCorreta() throws Exception {
        Cookie xsrf = obterCookieXsrf();
        String tentativaInvalida = """
                {"email": "admin@karter.dev", "senha": "errada"}
                """;

        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/v1/auth/login")
                            .cookie(xsrf)
                            .header("X-XSRF-TOKEN", xsrf.getValue())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(tentativaInvalida))
                    .andExpect(status().isUnauthorized());
        }

        // Mesmo com a senha correta, o e-mail continua bloqueado com 429.
        mvc.perform(post("/api/v1/auth/login")
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": " ADMIN@karter.dev ", "senha": "karter123"}
                                """))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429))
                .andExpect(jsonPath("$.detail")
                        .value("Muitas tentativas de login. Tente novamente em alguns minutos."));
    }

    @Test
    void logoutInvalidaSessaoRemoveCookieERotacionaCsrf() throws Exception {
        SessaoSpa spa = fazerLogin("admin@karter.dev", "karter123");
        String xsrfAntes = spa.xsrfCookie().getValue();

        MvcResult logoutResult = mvc.perform(post("/api/v1/auth/logout")
                        .session(spa.session())
                        .cookie(spa.xsrfCookie())
                        .header("X-XSRF-TOKEN", xsrfAntes))
                .andExpect(status().isNoContent())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")))
                .andReturn();

        assertThat(spa.session().isInvalid()).isTrue();
        Cookie xsrfNovo = logoutResult.getResponse().getCookie("XSRF-TOKEN");
        assertThat(xsrfNovo).isNotNull();
        assertThat(xsrfNovo.getValue()).isNotBlank().isNotEqualTo(xsrfAntes);

        // Token CSRF antigo (em conjunto com o cookie novo) não é mais aceito.
        mvc.perform(post("/api/v1/auth/login")
                        .cookie(xsrfNovo)
                        .header("X-XSRF-TOKEN", xsrfAntes)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "admin@karter.dev", "senha": "karter123"}
                                """))
                .andExpect(status().isForbidden());

        // Novo login funciona imediatamente com o XSRF-TOKEN rotacionado pelo logout.
        mvc.perform(post("/api/v1/auth/login")
                        .cookie(xsrfNovo)
                        .header("X-XSRF-TOKEN", xsrfNovo.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "admin@karter.dev", "senha": "karter123"}
                                """))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/clientes"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void senhaMultibyteAcimaDe72BytesRetorna400EmVezDe500() throws Exception {
        Cookie xsrf = obterCookieXsrf();
        // 40 caracteres "á" = 40 chars (<=72) mas 80 bytes UTF-8 (>72 bytes do BCrypt)
        String senhaMultibyte = "á".repeat(40);

        mvc.perform(post("/api/v1/auth/login")
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "admin@karter.dev", "senha": "%s"}
                                """.formatted(senhaMultibyte)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("senha"));
    }

    @Test
    void csrfAusenteOuInvalidoRetorna403ComProblemDetailsEspecifico() throws Exception {
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "admin@karter.dev", "senha": "karter123"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.detail").value("Sessão de segurança expirada. Recarregue a página."));

        SessaoSpa spa = fazerLogin("admin@karter.dev", "karter123");
        mvc.perform(post("/api/v1/clientes")
                        .session(spa.session())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Maria", "cpf": "529.982.247-25", "email": "m@ex.com", "telefone": "34999990000"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("Sessão de segurança expirada. Recarregue a página."));
    }

    @Test
    void rotasProtegidasSemSessaoRetornam401ERotasPublicasRespondem() throws Exception {
        for (String rota : new String[] {
                "/api/v1/clientes", "/api/v1/veiculos", "/api/v1/locacoes",
                "/api/v1/lancamentos", "/api/v1/indicadores", "/api/v1/usuarios"
        }) {
            mvc.perform(get(rota))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value(401))
                    .andExpect(jsonPath("$.detail").value("Faça login para continuar."));
        }

        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());

        mvc.perform(get("/actuator/health/liveness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk());
    }

    @Test
    void funcionarioAcessaRotasOperacionaisERecebe403NasRotasDeAdmin() throws Exception {
        SessaoSpa spa = fazerLogin("funcionario@karter.dev", "karter123");

        // Rotas operacionais liberadas
        mvc.perform(get("/api/v1/clientes").session(spa.session())).andExpect(status().isOk());
        mvc.perform(get("/api/v1/veiculos").session(spa.session())).andExpect(status().isOk());
        mvc.perform(get("/api/v1/locacoes").session(spa.session())).andExpect(status().isOk());

        // Rotas exclusivas de ADMIN bloqueadas com 403 Problem Details
        for (String rotaAdmin : new String[] {
                "/api/v1/usuarios", "/api/v1/lancamentos", "/api/v1/indicadores"
        }) {
            mvc.perform(get(rotaAdmin).session(spa.session()))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.status").value(403))
                    .andExpect(jsonPath("$.detail")
                            .value("Você não tem permissão para acessar este recurso."));
        }

        // Devolução feita por FUNCIONARIO continua gerando receita automática no financeiro.
        Cliente cliente = clienteRepository.save(
                new Cliente("Maria da Silva", "52998224725", "maria@exemplo.com", "34999990000"));
        Veiculo veiculo = veiculoRepository.save(
                new Veiculo("BRA2E19", "Renault Kwid", CategoriaVeiculo.ECONOMICO,
                        new BigDecimal("120.00"), SituacaoVeiculo.ALUGADO));
        Locacao aberta = locacaoRepository.save(new Locacao(
                cliente, veiculo, LocalDate.now().minusDays(2), LocalDate.now(), null,
                new BigDecimal("120.00"), new BigDecimal("240.00"), StatusLocacao.ABERTA));

        mvc.perform(patch("/api/v1/locacoes/{id}/devolucao", aberta.getId())
                        .session(spa.session())
                        .cookie(spa.xsrfCookie())
                        .header("X-XSRF-TOKEN", spa.xsrfCookie().getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dataDevolucao": "%s", "situacaoVeiculo": "DISPONIVEL"}
                                """.formatted(LocalDate.now())))
                .andExpect(status().isOk());
        assertThat(lancamentoRepository.count()).isEqualTo(1);
    }

    @Test
    void alterarPropriaSenhaValidaSenhaAtualEMantemSessaoAtual() throws Exception {
        SessaoSpa spa = fazerLogin("funcionario@karter.dev", "karter123");

        // Senha atual incorreta -> 400 com erro no campo senhaAtual
        mvc.perform(patch("/api/v1/auth/senha")
                        .session(spa.session())
                        .cookie(spa.xsrfCookie())
                        .header("X-XSRF-TOKEN", spa.xsrfCookie().getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"senhaAtual": "errada123", "novaSenha": "novaSenha123"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("senhaAtual"))
                .andExpect(jsonPath("$.erros[0].mensagem").value("Senha atual incorreta."));

        // Senha atual correta -> 204, rotaciona o ID da sessão e mantém o acesso atual
        String idAntes = spa.session().getId();
        mvc.perform(patch("/api/v1/auth/senha")
                        .session(spa.session())
                        .cookie(spa.xsrfCookie())
                        .header("X-XSRF-TOKEN", spa.xsrfCookie().getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"senhaAtual": "karter123", "novaSenha": "novaSenha123"}
                                """))
                .andExpect(status().isNoContent());

        assertThat(spa.session().getId()).isNotEqualTo(idAntes);

        mvc.perform(get("/api/v1/auth/me").session(spa.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("funcionario@karter.dev"));

        // Novo login exige a nova senha
        Cookie xsrf = obterCookieXsrf();
        mvc.perform(post("/api/v1/auth/login")
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "funcionario@karter.dev", "senha": "karter123"}
                                """))
                .andExpect(status().isUnauthorized());

        fazerLogin("funcionario@karter.dev", "novaSenha123");
    }

    @Test
    void usuarioDesativadoOuAlteradoPorAdminPerdeSessaoImediatamente() throws Exception {
        SessaoSpa sessaoAdmin = fazerLogin("admin@karter.dev", "karter123");

        // 1) Admin desativa o funcionário -> próxima requisição do funcionário recebe 401
        SessaoSpa sessaoFunc1 = fazerLogin("funcionario@karter.dev", "karter123");
        mvc.perform(put("/api/v1/usuarios/{id}", funcionario.getId())
                        .session(sessaoAdmin.session())
                        .cookie(sessaoAdmin.xsrfCookie())
                        .header("X-XSRF-TOKEN", sessaoAdmin.xsrfCookie().getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Fábio Funcionário", "email": "funcionario@karter.dev", "perfil": "FUNCIONARIO", "ativo": false}
                                """))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/clientes").session(sessaoFunc1.session()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Faça login para continuar."));

        // Reativa para testar alteração de perfil
        mvc.perform(put("/api/v1/usuarios/{id}", funcionario.getId())
                        .session(sessaoAdmin.session())
                        .cookie(sessaoAdmin.xsrfCookie())
                        .header("X-XSRF-TOKEN", sessaoAdmin.xsrfCookie().getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Fábio Funcionário", "email": "funcionario@karter.dev", "perfil": "FUNCIONARIO", "ativo": true}
                                """))
                .andExpect(status().isOk());

        // 2) Admin altera o perfil do funcionário -> sessão anterior é invalidada (401)
        SessaoSpa sessaoFunc2 = fazerLogin("funcionario@karter.dev", "karter123");
        mvc.perform(put("/api/v1/usuarios/{id}", funcionario.getId())
                        .session(sessaoAdmin.session())
                        .cookie(sessaoAdmin.xsrfCookie())
                        .header("X-XSRF-TOKEN", sessaoAdmin.xsrfCookie().getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Fábio Funcionário", "email": "funcionario@karter.dev", "perfil": "ADMIN", "ativo": true}
                                """))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/auth/me").session(sessaoFunc2.session()))
                .andExpect(status().isUnauthorized());

        // 3) Admin redefine a senha do funcionário -> sessão anterior é invalidada (401)
        SessaoSpa sessaoFunc3 = fazerLogin("funcionario@karter.dev", "karter123");
        mvc.perform(patch("/api/v1/usuarios/{id}/senha", funcionario.getId())
                        .session(sessaoAdmin.session())
                        .cookie(sessaoAdmin.xsrfCookie())
                        .header("X-XSRF-TOKEN", sessaoAdmin.xsrfCookie().getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"novaSenha": "senhaRedefinida123"}
                                """))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/clientes").session(sessaoFunc3.session()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void cadastroSemCsrfRetorna403() throws Exception {
        mvc.perform(post("/api/v1/auth/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Marina Silva", "email": "marina@karter.dev", "senha": "senhaSegura123"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.detail").value("Sessão de segurança expirada. Recarregue a página."));
    }

    @Test
    void cadastroValidoCriaSempreFuncionarioIniciaSessaoERotacionaCsrf() throws Exception {
        Cookie xsrfInicial = obterCookieXsrf();
        MockHttpSession sessaoPrevia = new MockHttpSession();
        String idAnterior = sessaoPrevia.getId();

        // Mesmo enviando "perfil": "ADMIN" no JSON, o contrato ignora e cria sempre FUNCIONARIO.
        MvcResult resultado = mvc.perform(post("/api/v1/auth/cadastro")
                        .session(sessaoPrevia)
                        .cookie(xsrfInicial)
                        .header("X-XSRF-TOKEN", xsrfInicial.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "  Marina Silva ", "email": " Marina@Karter.Dev ", "senha": "senhaSegura123", "perfil": "ADMIN"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nome").value("Marina Silva"))
                .andExpect(jsonPath("$.email").value("marina@karter.dev"))
                .andExpect(jsonPath("$.perfil").value("FUNCIONARIO"))
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andExpect(jsonPath("$.senhaHash").doesNotExist())
                .andReturn();

        assertThat(sessaoPrevia.getId()).isNotEqualTo(idAnterior);
        Cookie xsrfRotacionado = resultado.getResponse().getCookie("XSRF-TOKEN");
        assertThat(xsrfRotacionado).isNotNull();
        assertThat(xsrfRotacionado.getValue()).isNotBlank().isNotEqualTo(xsrfInicial.getValue());

        Usuario salvo = usuarioRepository.findByEmail("marina@karter.dev").orElseThrow();
        assertThat(salvo.getPerfil()).isEqualTo(PerfilUsuario.FUNCIONARIO);
        assertThat(salvo.isAtivo()).isTrue();

        // Sessão já iniciada: acessa /auth/me e /clientes, mas não /usuarios (403).
        mvc.perform(get("/api/v1/auth/me").session(sessaoPrevia))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("marina@karter.dev"))
                .andExpect(jsonPath("$.perfil").value("FUNCIONARIO"));

        mvc.perform(get("/api/v1/clientes").session(sessaoPrevia))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/usuarios").session(sessaoPrevia))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("Você não tem permissão para acessar este recurso."));

        // Com o XSRF-TOKEN rotacionado, consegue alterar a própria senha e fazer novo login.
        mvc.perform(patch("/api/v1/auth/senha")
                        .session(sessaoPrevia)
                        .cookie(xsrfRotacionado)
                        .header("X-XSRF-TOKEN", xsrfRotacionado.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"senhaAtual": "senhaSegura123", "novaSenha": "novaSenha456"}
                                """))
                .andExpect(status().isNoContent());

        fazerLogin("marina@karter.dev", "novaSenha456");
    }

    @Test
    void cadastroComEmailJaCadastradoRetorna409() throws Exception {
        Cookie xsrf = obterCookieXsrf();

        mvc.perform(post("/api/v1/auth/cadastro")
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Outro Nome", "email": " ADMIN@karter.dev ", "senha": "senhaSegura123"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value("Já existe um usuário cadastrado com este e-mail."));
    }

    @Test
    void cadastroComDadosInvalidosRetorna400() throws Exception {
        Cookie xsrf = obterCookieXsrf();

        // Senha curta (< 8 caracteres)
        mvc.perform(post("/api/v1/auth/cadastro")
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Marina Silva", "email": "marina@karter.dev", "senha": "1234567"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("senha"));

        // Senha multibyte > 72 bytes UTF-8
        String senhaMultibyte = "á".repeat(40);
        mvc.perform(post("/api/v1/auth/cadastro")
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Marina Silva", "email": "marina@karter.dev", "senha": "%s"}
                                """.formatted(senhaMultibyte)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("senha"));

        // E-mail inválido
        mvc.perform(post("/api/v1/auth/cadastro")
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Marina Silva", "email": "invalido", "senha": "senhaSegura123"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("email"));
    }
}
