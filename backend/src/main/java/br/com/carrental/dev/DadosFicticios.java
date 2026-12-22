package br.com.carrental.dev;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import br.com.carrental.cliente.Cliente;
import br.com.carrental.cliente.ClienteRepository;
import br.com.carrental.financeiro.CategoriaLancamento;
import br.com.carrental.financeiro.Lancamento;
import br.com.carrental.financeiro.LancamentoRepository;
import br.com.carrental.financeiro.TipoLancamento;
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

/**
 * Popula o banco com dados fictícios para os perfis {@code dev} e {@code demo},
 * agindo apenas em tabelas vazias. Também é reutilizado pelo {@link RestauradorDemo}
 * para recompor o ambiente de demonstração após a limpeza diária.
 */
@Component
@Profile({ "dev", "demo" })
@Order(0)
public class DadosFicticios implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DadosFicticios.class);

    private static final List<String> NOMES = List.of(
            "Ana Beatriz Carvalho", "Bruno Henrique Almeida", "Camila Ferreira Lopes", "Daniel Rocha Martins",
            "Eduarda Nogueira Pires", "Felipe Augusto Barros", "Gabriela Monteiro Dias", "Heitor Cardoso Lima",
            "Isabela Teixeira Ramos", "João Pedro Vasconcelos", "Karina Duarte Moreira", "Leonardo Batista Cunha");

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final ClienteRepository clienteRepository;
    private final VeiculoRepository veiculoRepository;
    private final LocacaoRepository locacaoRepository;
    private final LancamentoRepository lancamentoRepository;

    public DadosFicticios(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            ClienteRepository clienteRepository,
            VeiculoRepository veiculoRepository,
            LocacaoRepository locacaoRepository,
            LancamentoRepository lancamentoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.clienteRepository = clienteRepository;
        this.veiculoRepository = veiculoRepository;
        this.locacaoRepository = locacaoRepository;
        this.lancamentoRepository = lancamentoRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        popularSeVazio();
    }

    /** Popula todas as tabelas vazias respeitando a ordem das chaves estrangeiras. */
    public void popularSeVazio() {
        popularUsuarios();
        popularClientes();
        popularVeiculos();
        popularLocacoes();
        popularLancamentos();
    }

    private void popularUsuarios() {
        if (usuarioRepository.count() > 0) {
            return;
        }
        List<Usuario> usuarios = List.of(
                new Usuario("Ana Admin", "admin@karter.dev",
                        passwordEncoder.encode("karter123"), PerfilUsuario.ADMIN),
                new Usuario("Fábio Funcionário", "funcionario@karter.dev",
                        passwordEncoder.encode("karter123"), PerfilUsuario.FUNCIONARIO));
        usuarioRepository.saveAll(usuarios);
        log.info("Dados fictícios: {} usuários cadastrados.", usuarios.size());
    }

    private void popularClientes() {
        if (clienteRepository.count() > 0) {
            return;
        }
        List<Cliente> clientes = IntStream.range(0, NOMES.size()).mapToObj(DadosFicticios::cliente).toList();
        clienteRepository.saveAll(clientes);
        log.info("Dados fictícios: {} clientes cadastrados.", clientes.size());
    }

    private void popularVeiculos() {
        if (veiculoRepository.count() > 0) {
            return;
        }
        List<Veiculo> veiculos = criarVeiculos();
        veiculoRepository.saveAll(veiculos);
        log.info("Dados fictícios: {} veículos cadastrados.", veiculos.size());
    }

    private void popularLocacoes() {
        if (locacaoRepository.count() > 0) {
            return;
        }
        List<Cliente> clientes = clienteRepository.findAll();
        List<Veiculo> veiculos = veiculoRepository.findAll();
        if (clientes.isEmpty() || veiculos.isEmpty()) {
            return;
        }

        List<Veiculo> alugados = veiculos.stream()
                .filter(v -> v.getSituacao() == SituacaoVeiculo.ALUGADO)
                .toList();
        List<Veiculo> naoAlugados = veiculos.stream()
                .filter(v -> v.getSituacao() != SituacaoVeiculo.ALUGADO)
                .toList();

        LocalDate hoje = LocalDate.now();
        List<Locacao> locacoes = new ArrayList<>();

        // Locações abertas correspondentes exatamente aos veículos atualmente alugados
        // (a última fica atrasada para permitir testar o filtro de atrasadas).
        for (int i = 0; i < alugados.size(); i++) {
            Veiculo veiculo = alugados.get(i);
            Cliente cliente = clientes.get(i % clientes.size());
            boolean atrasada = i == alugados.size() - 1;
            LocalDate retirada = atrasada ? hoje.minusDays(6) : hoje.minusDays(i);
            long diarias = atrasada ? 3L : 3L + i;
            locacoes.add(new Locacao(
                    cliente,
                    veiculo,
                    retirada,
                    retirada.plusDays(diarias),
                    null,
                    veiculo.getValorDiaria(),
                    veiculo.getValorDiaria().multiply(BigDecimal.valueOf(diarias)),
                    StatusLocacao.ABERTA));
        }

        // Histórico de locações finalizadas com veículos que hoje não estão alugados.
        for (int i = 0; i < Math.min(7, naoAlugados.size()); i++) {
            Veiculo veiculo = naoAlugados.get(i);
            Cliente cliente = clientes.get((i + alugados.size()) % clientes.size());
            long diarias = 2L + (i % 4);
            LocalDate retirada = hoje.minusDays(28L - i * 3L);
            LocalDate prevista = retirada.plusDays(diarias);
            LocalDate devolucao = i % 3 == 0 ? prevista.plusDays(1) : prevista;
            locacoes.add(new Locacao(
                    cliente,
                    veiculo,
                    retirada,
                    prevista,
                    devolucao,
                    veiculo.getValorDiaria(),
                    veiculo.getValorDiaria().multiply(BigDecimal.valueOf(diarias)),
                    StatusLocacao.FINALIZADA));
        }

        // Locações canceladas vinculadas a veículos disponíveis.
        List<Veiculo> disponiveis = naoAlugados.stream()
                .filter(v -> v.getSituacao() == SituacaoVeiculo.DISPONIVEL)
                .toList();
        for (int i = 0; i < Math.min(2, disponiveis.size()); i++) {
            Veiculo veiculo = disponiveis.get(i);
            Cliente cliente = clientes.get((i + 10) % clientes.size());
            LocalDate retirada = hoje.minusDays(10L - i * 4L);
            long diarias = 2L + i;
            locacoes.add(new Locacao(
                    cliente,
                    veiculo,
                    retirada,
                    retirada.plusDays(diarias),
                    null,
                    veiculo.getValorDiaria(),
                    veiculo.getValorDiaria().multiply(BigDecimal.valueOf(diarias)),
                    StatusLocacao.CANCELADA));
        }

        locacaoRepository.saveAll(locacoes);
        log.info("Dados fictícios: {} locações cadastradas.", locacoes.size());
    }

    private void popularLancamentos() {
        if (lancamentoRepository.count() > 0) {
            return;
        }

        List<Lancamento> lancamentos = new ArrayList<>();
        List<Locacao> finalizadas = locacaoRepository
                .filtrar(StatusLocacao.FINALIZADA, false, false, LocalDate.now(), "", "", "",
                        Pageable.unpaged())
                .getContent();

        // Receitas automáticas vinculadas às locações finalizadas existentes.
        for (Locacao locacao : finalizadas) {
            if (locacao.getDataDevolucao() != null) {
                BigDecimal valor = locacao.getValorFinal() != null
                        ? locacao.getValorFinal()
                        : locacao.getValorPrevisto();
                lancamentos.add(new Lancamento(
                        TipoLancamento.RECEITA,
                        CategoriaLancamento.LOCACAO,
                        "Locação #" + locacao.getId() + " — " + locacao.getVeiculo().getModelo()
                                + " (" + locacao.getVeiculo().getPlaca() + ")",
                        valor,
                        locacao.getDataDevolucao(),
                        locacao));
            }
        }

        // Movimentações manuais ao longo dos últimos 6 meses para o financeiro e o painel.
        LocalDate hoje = LocalDate.now();
        for (int mesesAtras = 0; mesesAtras < 6; mesesAtras++) {
            LocalDate baseMes = hoje.minusMonths(mesesAtras).withDayOfMonth(1);
            LocalDate dataReceita = baseMes.plusDays(8);
            LocalDate dataManutencao = baseMes.plusDays(12);
            LocalDate dataSeguro = baseMes.plusDays(4);
            LocalDate dataMulta = baseMes.plusDays(18);

            if (mesesAtras > 0) {
                lancamentos.add(new Lancamento(
                        TipoLancamento.RECEITA,
                        CategoriaLancamento.LOCACAO,
                        "Receita consolidada de locações — mês " + baseMes.getMonthValue() + "/" + baseMes.getYear(),
                        new BigDecimal(2400 + (5 - mesesAtras) * 320),
                        dataReceita));
            }
            if (mesesAtras % 2 == 0) {
                lancamentos.add(new Lancamento(
                        TipoLancamento.RECEITA,
                        CategoriaLancamento.MULTA,
                        "Taxa de devolução fora do prazo",
                        new BigDecimal("180.00"),
                        dataMulta.isAfter(hoje) ? hoje : dataMulta));
            }
            lancamentos.add(new Lancamento(
                    TipoLancamento.DESPESA,
                    CategoriaLancamento.SEGURO,
                    "Parcela mensal do seguro da frota",
                    new BigDecimal("950.00"),
                    dataSeguro.isAfter(hoje) ? hoje : dataSeguro));
            lancamentos.add(new Lancamento(
                    TipoLancamento.DESPESA,
                    CategoriaLancamento.MANUTENCAO,
                    "Revisão preventiva e troca de óleo",
                    new BigDecimal(420 + mesesAtras * 65),
                    dataManutencao.isAfter(hoje) ? hoje : dataManutencao));
            lancamentos.add(new Lancamento(
                    TipoLancamento.DESPESA,
                    CategoriaLancamento.LIMPEZA,
                    "Higienização e lavagem dos veículos",
                    new BigDecimal("210.00"),
                    baseMes.plusDays(1).isAfter(hoje) ? hoje : baseMes.plusDays(1)));
        }

        lancamentoRepository.saveAll(lancamentos);
        log.info("Dados fictícios: {} lançamentos financeiros cadastrados.", lancamentos.size());
    }

    /** Cria instâncias novas a cada população para evitar reutilizar entidades já gerenciadas pelo JPA. */
    private static List<Veiculo> criarVeiculos() {
        return List.of(
                new Veiculo("BRA2E19", "Renault Kwid 1.0 Zen", CategoriaVeiculo.ECONOMICO, new BigDecimal("119.90"), SituacaoVeiculo.DISPONIVEL),
                new Veiculo("QWE4R56", "Fiat Mobi Like 1.0", CategoriaVeiculo.ECONOMICO, new BigDecimal("115.00"), SituacaoVeiculo.ALUGADO),
                new Veiculo("RTY7U89", "Chevrolet Onix 1.0 LT", CategoriaVeiculo.HATCH, new BigDecimal("149.90"), SituacaoVeiculo.DISPONIVEL),
                new Veiculo("UIO1P23", "Hyundai HB20 Comfort 1.0", CategoriaVeiculo.HATCH, new BigDecimal("154.90"), SituacaoVeiculo.DISPONIVEL),
                new Veiculo("ASD4F56", "Volkswagen Polo Track 1.0", CategoriaVeiculo.HATCH, new BigDecimal("159.00"), SituacaoVeiculo.EM_MANUTENCAO),
                new Veiculo("GHJ7K89", "Toyota Corolla GLi 2.0", CategoriaVeiculo.SEDAN, new BigDecimal("249.90"), SituacaoVeiculo.DISPONIVEL),
                new Veiculo("ZKL2M34", "Chevrolet Onix Plus LTZ", CategoriaVeiculo.SEDAN, new BigDecimal("179.90"), SituacaoVeiculo.ALUGADO),
                new Veiculo("XCV5B67", "Honda City Touring 1.5", CategoriaVeiculo.SEDAN, new BigDecimal("229.00"), SituacaoVeiculo.DISPONIVEL),
                new Veiculo("BNM8Q12", "Jeep Compass Longitude 1.3", CategoriaVeiculo.SUV, new BigDecimal("289.90"), SituacaoVeiculo.ALUGADO),
                new Veiculo("PLM3N45", "Volkswagen T-Cross 200 TSI", CategoriaVeiculo.SUV, new BigDecimal("259.90"), SituacaoVeiculo.DISPONIVEL),
                new Veiculo("OKN6J78", "Hyundai Creta Action 1.6", CategoriaVeiculo.SUV, new BigDecimal("239.90"), SituacaoVeiculo.EM_MANUTENCAO),
                new Veiculo("IJB9V01", "Fiat Strada Freedom 1.3", CategoriaVeiculo.UTILITARIO, new BigDecimal("219.90"), SituacaoVeiculo.DISPONIVEL));
    }

    private static Cliente cliente(int i) {
        String nome = NOMES.get(i);
        String[] partes = nome.toLowerCase().split(" ");
        String email = semAcentos(partes[0] + "." + partes[partes.length - 1]) + "@exemplo.com";
        String telefone = "349" + String.format("%08d", 91000000 + i * 137041);
        return new Cliente(nome, cpfFicticio(i), email, telefone);
    }

    /** Gera um CPF com dígitos verificadores corretos a partir de uma base determinística. */
    private static String cpfFicticio(int i) {
        String base = String.format("%09d", 100200300 + i * 7919417L % 800000000);
        String comPrimeiro = base + digitoVerificador(base);
        return comPrimeiro + digitoVerificador(comPrimeiro);
    }

    private static int digitoVerificador(String digitos) {
        int soma = 0;
        for (int i = 0; i < digitos.length(); i++) {
            soma += (digitos.charAt(i) - '0') * (digitos.length() + 1 - i);
        }
        int resto = soma * 10 % 11;
        return resto == 10 ? 0 : resto;
    }

    private static String semAcentos(String texto) {
        return java.text.Normalizer.normalize(texto, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }
}
