package br.com.estoque.consulta;

import br.com.estoque.modelo.*;
import br.com.estoque.servico.EstoqueService;
import java.math.*;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

public final class ConsultasCategorias extends BaseConsultas {
    public ConsultasCategorias(EstoqueService estoque) { super(estoque); }
    @Consulta(nome="categorias-vazias", descricao="Lista as categorias que ainda não possuem produtos")
    public Tabela qCategoriasVazias(String[] args) {
        var ids = estoque.produtos().stream().map(Produto::categoriaId).collect(Collectors.toSet());
        return categorias(estoque.categorias().stream().filter(c -> !ids.contains(c.id())).toList());
    }

    @Consulta(nome="categorias-resumo", descricao="Resume quantidades e valor do estoque por categoria")
    public Tabela qCategoriasResumo(String[] args) {
        return Tabela.criar(new String[]{"Código","Categoria","Produtos","Unidades","Valor"},estoque.categorias().stream().map(c -> { var ps = estoque.produtos().stream().filter(p -> p.categoriaId() == c.id()).toList(); return List.of(c.id(),c.nome(),ps.size(),ps.stream().mapToLong(Produto::quantidade).sum(),ps.stream().map(Produto::valorEmEstoque).reduce(new BigDecimal("0.00"),BigDecimal::add)); }).toList());
    }


    @Consulta(nome="categorias-com-alertas", descricao="Identifica categorias afetadas por estoque baixo")
    public Tabela qCategoriasComAlertas(String[] args) {
        var ids = estoque.produtos().stream().filter(Produto::estoqueBaixo).map(Produto::categoriaId).collect(Collectors.toSet());
        return categorias(estoque.categorias().stream().filter(c -> ids.contains(c.id())).toList());
    }


    @Consulta(nome="categorias-rupturas", descricao="Conta os produtos em ruptura em cada categoria")
    public Tabela qCategoriasRupturas(String[] args) {
        return Tabela.criar(new String[]{"Código","Categoria","Rupturas"},estoque.categorias().stream().map(c -> List.of(c.id(),c.nome(),estoque.produtos().stream().filter(p -> p.categoriaId() == c.id() && p.quantidade() == 0).count())).toList());
    }

}
