package br.com.estoque.consulta;

import br.com.estoque.modelo.*;
import br.com.estoque.servico.EstoqueService;
import java.math.*;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

public final class ConsultasIndicadores extends BaseConsultas {
    public ConsultasIndicadores(EstoqueService estoque) { super(estoque); }
    @Consulta(nome="preco-medio", descricao="Apura a média dos preços unitários")
    public Tabela qPrecoMedio(String[] args) {
        return Tabela.valor("Resultado",estoque.produtos().isEmpty() ? new BigDecimal("0.00") : estoque.produtos().stream().map(Produto::preco).reduce(BigDecimal.ZERO,BigDecimal::add).divide(BigDecimal.valueOf(estoque.produtos().size()),2,RoundingMode.HALF_UP));
    }

    @Consulta(nome="preco-amplitude", descricao="Calcula a diferença entre o maior e o menor preço")
    public Tabela qPrecoAmplitude(String[] args) {
        return Tabela.valor("Resultado",estoque.produtos().stream().map(Produto::preco).max(BigDecimal::compareTo).orElse(new BigDecimal("0.00")).subtract(estoque.produtos().stream().map(Produto::preco).min(BigDecimal::compareTo).orElse(new BigDecimal("0.00"))));
    }

}
