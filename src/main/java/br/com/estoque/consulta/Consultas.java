package br.com.estoque.consulta;

import br.com.estoque.modelo.*;
import br.com.estoque.servico.EstoqueService;
import java.lang.reflect.*;
import java.util.*;

/** Catálogo de consultas; cada entrada declara os argumentos necessários. */
public final class Consultas {
    private final EstoqueService estoque;
    private final Map<String, Method> metodos = new TreeMap<>();

    public Consultas(EstoqueService estoque) {
        this.estoque = Objects.requireNonNull(estoque);
        for (var metodo : getClass().getDeclaredMethods()) {
            var consulta = metodo.getAnnotation(Consulta.class);
            if (consulta != null && metodos.put(consulta.nome(), metodo) != null) {
                throw new IllegalStateException("Consulta duplicada: " + consulta.nome());
            }
        }
    }

    public List<Consulta> catalogo() {
        return metodos.values().stream().map(m -> m.getAnnotation(Consulta.class)).toList();
    }

    public Consulta descricao(String nome) {
        Method metodo = metodos.get(nome);
        if (metodo == null) throw new IllegalArgumentException("Consulta desconhecida: " + nome);
        return metodo.getAnnotation(Consulta.class);
    }

    public Tabela executar(String nome, String... argumentos) {
        var consulta = descricao(nome);
        if (argumentos.length != consulta.campos().length) {
            throw new IllegalArgumentException("Quantidade incorreta de argumentos para " + nome);
        }
        try { return (Tabela) metodos.get(nome).invoke(this, (Object) argumentos); }
        catch (IllegalAccessException e) { throw new IllegalStateException(e); }
        catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException causa) throw causa;
            throw new IllegalStateException(e.getCause());
        }
    }

    private Tabela produtos(List<Produto> produtos) {
        return Tabela.criar(new String[]{"Código", "Produto", "Categoria", "Preço", "Saldo", "Mínimo", "Valor"},
                produtos.stream().map(p -> List.of(p.id(), p.nome(), estoque.categoria(p.categoriaId()).nome(),
                        p.preco(), p.quantidade(), p.estoqueMinimo(), p.valorEmEstoque())).toList());
    }

    @Consulta(nome="produtos-sem-estoque", descricao="Lista os produtos sem unidades disponíveis")
    public Tabela semEstoque(String[] args) {
        return produtos(estoque.produtos().stream().filter(p -> p.quantidade() == 0).toList());
    }
}
