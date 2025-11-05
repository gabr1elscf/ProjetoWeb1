package br.com.estoque;

import br.com.estoque.modelo.Movimentacao.Tipo;
import br.com.estoque.servico.EstoqueService;
import java.math.BigDecimal;
import java.util.*;
import static br.com.estoque.TesteBase.*;

public final class TesteOperacoes {
    public static void main(String[] args) throws Exception {
        for(var metodo:TesteOperacoes.class.getDeclaredMethods()) {
            if(metodo.getName().startsWith("caso") && (args.length==0 || args[0].equals(metodo.getName()))) {
                try { metodo.invoke(null); }
                catch(java.lang.reflect.InvocationTargetException e) {throw new AssertionError(metodo.getName(),e.getCause());}
            }
        }
        System.out.println("OK: operações de estoque.");
    }
}
