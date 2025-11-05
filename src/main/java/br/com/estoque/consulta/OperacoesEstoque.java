package br.com.estoque.consulta;

import br.com.estoque.servico.EstoqueService;
import java.lang.reflect.*;
import java.util.*;
import java.math.BigDecimal;
import java.io.IOException;

public final class OperacoesEstoque extends BaseConsultas {
    private final Map<String,Method> operacoes=new TreeMap<>();
    public OperacoesEstoque(EstoqueService estoque) {
        super(estoque);
        for(var m:getClass().getDeclaredMethods()) {var a=m.getAnnotation(Consulta.class);if(a!=null)operacoes.put(a.nome(),m);}
    }
    public List<Consulta> catalogo(){return operacoes.values().stream().map(m -> m.getAnnotation(Consulta.class)).toList();}
    public Consulta descricao(String nome){if(!operacoes.containsKey(nome))throw new IllegalArgumentException("Operação desconhecida.");return operacoes.get(nome).getAnnotation(Consulta.class);}
    public Tabela executar(String nome,String... args) throws IOException {
        if(descricao(nome).campos().length!=args.length)throw new IllegalArgumentException("Argumentos incorretos.");
        try{return (Tabela)operacoes.get(nome).invoke(this,(Object)args);}
        catch(IllegalAccessException e){throw new IllegalStateException(e);}
        catch(InvocationTargetException e){if(e.getCause() instanceof IOException causa)throw causa;if(e.getCause() instanceof RuntimeException causa)throw causa;throw new IllegalStateException(e.getCause());}
    }
}
