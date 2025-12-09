package br.com.estoque;

import br.com.estoque.persistencia.Repositorio;
import br.com.estoque.servico.EstoqueService;
import br.com.estoque.modelo.*;
import java.util.*;
import java.io.*;
import java.nio.file.*;
import java.math.*;
import static br.com.estoque.TesteBase.*;

public final class TesteManutencao {
    public static void main(String[] args) throws Exception {
        int n=0;
        for(var m:TesteManutencao.class.getDeclaredMethods())if(m.getName().startsWith("caso") && (args.length==0 || args[0].equals(m.getName()))) {
            try{m.invoke(null);n++;}catch(java.lang.reflect.InvocationTargetException e){throw new AssertionError(m.getName(),e.getCause());}
        }
        if(args.length>0 && n==0)throw new AssertionError("Cenário não encontrado");
        System.out.println("OK: integridade e manutenção.");
    }

    private static void casoSerializacao() throws Exception {
        var bytes=Repositorio.serializar(Repositorio.Estado.vazio());verificar(bytes.length>0,"Estado vazio possui cabeçalho e sequências de códigos");
    }

}
