package br.com.karter.financeiro;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LancamentoRepository extends JpaRepository<Lancamento, Long> {

    @EntityGraph(attributePaths = { "locacao" })
    @Query("""
            SELECT l FROM Lancamento l
            WHERE (:tipo IS NULL OR l.tipo = :tipo)
              AND (CAST(:dataInicio AS date) IS NULL OR l.data >= :dataInicio)
              AND (CAST(:dataFim AS date) IS NULL OR l.data <= :dataFim)
            """)
    Page<Lancamento> filtrar(
            @Param("tipo") TipoLancamento tipo,
            @Param("dataInicio") LocalDate dataInicio,
            @Param("dataFim") LocalDate dataFim,
            Pageable pageable);

    @Query("""
            SELECT COALESCE(SUM(l.valor), 0)
            FROM Lancamento l
            WHERE l.tipo = :tipo
              AND (CAST(:dataInicio AS date) IS NULL OR l.data >= :dataInicio)
              AND (CAST(:dataFim AS date) IS NULL OR l.data <= :dataFim)
            """)
    BigDecimal somarPorTipoEPeriodo(
            @Param("tipo") TipoLancamento tipo,
            @Param("dataInicio") LocalDate dataInicio,
            @Param("dataFim") LocalDate dataFim);

    @Query("""
            SELECT YEAR(l.data) AS ano, MONTH(l.data) AS mes, l.tipo AS tipo, COALESCE(SUM(l.valor), 0) AS total
            FROM Lancamento l
            WHERE l.data >= :dataInicio AND l.data <= :dataFim
            GROUP BY YEAR(l.data), MONTH(l.data), l.tipo
            """)
    List<SomaMensalPorTipo> somarPorMesETipo(
            @Param("dataInicio") LocalDate dataInicio,
            @Param("dataFim") LocalDate dataFim);

    interface SomaMensalPorTipo {
        int getAno();

        int getMes();

        TipoLancamento getTipo();

        BigDecimal getTotal();
    }
}
