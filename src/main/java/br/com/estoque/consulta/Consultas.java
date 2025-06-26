package br.com.estoque.consulta;

import br.com.estoque.modelo.*;
import br.com.estoque.servico.EstoqueService;
import java.lang.reflect.*;
import java.util.*;

/** Catálogo de consultas; cada entrada declara os argumentos necessários. */
public final class Consultas extends BaseConsultas {
    private record Operacao(Object alvo, Method metodo) { }
    private final Map<String, Operacao> metodos = new TreeMap<>();

    public Consultas(EstoqueService estoque) {
        super(estoque);
        registrar(this);
        registrar(new ConsultasIndicadores(estoque));
        registrar(new ConsultasMovimentos(estoque));
        registrar(new ConsultasCategorias(estoque));
        registrar(new ConsultasProdutos(estoque));
    }

    private void registrar(Object modulo) {
        for (var metodo : modulo.getClass().getDeclaredMethods()) {
            var consulta = metodo.getAnnotation(Consulta.class);
            if (consulta != null && metodos.put(consulta.nome(), new Operacao(modulo, metodo)) != null) {
                throw new IllegalStateException("Consulta duplicada: " + consulta.nome());
            }
        }
    }

    public List<Consulta> catalogo() {
        return metodos.values().stream().map(m -> m.metodo().getAnnotation(Consulta.class)).toList();
    }

    public Consulta descricao(String nome) {
        Operacao operacao = metodos.get(nome);
        if (operacao == null) throw new IllegalArgumentException("Consulta desconhecida: " + nome);
        return operacao.metodo().getAnnotation(Consulta.class);
    }

    public Tabela executar(String nome, String... argumentos) {
        var consulta = descricao(nome);
        if (argumentos.length != consulta.campos().length) {
            throw new IllegalArgumentException("Quantidade incorreta de argumentos para " + nome);
        }
        try { return (Tabela) metodos.get(nome).metodo().invoke(metodos.get(nome).alvo(), (Object) argumentos); }
        catch (IllegalAccessException e) { throw new IllegalStateException(e); }
        catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException causa) throw causa;
            throw new IllegalStateException(e.getCause());
        }
    }

    @Consulta(nome="produtos-sem-estoque", descricao="Lista os produtos sem unidades disponíveis")
    public Tabela semEstoque(String[] args) {
        return produtos(estoque.produtos().stream().filter(p -> p.quantidade() == 0).toList());
    }
}
