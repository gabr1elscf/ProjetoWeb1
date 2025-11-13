package br.com.estoque;

import br.com.estoque.modelo.*;
import br.com.estoque.servico.*;
import java.nio.file.*;
import java.math.*;
import java.util.*;
import java.io.IOException;
import static br.com.estoque.TesteBase.*;

public final class TesteImportacoes {
    public static void main(String[] args) throws Exception {
        int executados=0;
        for(var m:TesteImportacoes.class.getDeclaredMethods())if(m.getName().startsWith("caso") && (args.length==0 || args[0].equals(m.getName()))) {
            try{m.invoke(null);executados++;}catch(java.lang.reflect.InvocationTargetException e){throw new AssertionError(m.getName(),e.getCause());}
        }
        if(args.length>0 && executados==0)throw new AssertionError("Cenário não encontrado");
        System.out.println("OK: importações CSV.");
    }
}
