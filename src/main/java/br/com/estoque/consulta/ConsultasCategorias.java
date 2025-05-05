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
}
