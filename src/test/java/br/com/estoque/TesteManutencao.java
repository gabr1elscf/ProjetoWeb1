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


    private static void casoSnapshotBinario() throws Exception {
        var original=Repositorio.Estado.vazio();var bytes=Repositorio.serializar(original);verificar(Repositorio.desserializar(bytes).equals(original),"Snapshot preserva os contadores");rejeitar(IOException.class,()->Repositorio.desserializar(Arrays.copyOf(bytes,bytes.length-1)));
    }


    private static void casoSnapshotImutavel() throws Exception {
        try(var t=new TesteBase()){var s=t.estoque;s.salvarCategoria(null,"Geral");var copia=s.exportarEstado();s.salvarCategoria(null,"Outra");verificar(copia.categorias().size()==1 && s.categorias().size()==2,"Snapshot não acompanha alterações posteriores");rejeitar(UnsupportedOperationException.class,()->copia.categorias().clear());}
    }

}
