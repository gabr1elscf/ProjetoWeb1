package br.com.estoque;

import br.com.estoque.consulta.*;
import java.util.*;
import java.math.*;
import static br.com.estoque.TesteBase.*;

public final class TesteTabelas {
    private static Tabela exemplo() {
        return Tabela.criar(new String[]{"Código","Cor","Valor"}, List.of(
            List.of("B"," azul ","10"),List.of("A","vermelho","2.50"),
            List.of("B"," azul ","10"),List.of("C","","-3")));
    }
    public static void main(String[] args) throws Exception {
        verificar(exemplo().linhas().size() == 4,"Duplicatas permanecem no resultado original");
        rejeitar(IllegalArgumentException.class, () -> exemplo().indice("Ausente"));
        { var t = exemplo(); verificar(t.primeiras(0).linhas().isEmpty(),"Limite zero preserva cabeçalho"); verificar(t.primeiras(2).linhas().size()==2,"Limita sem alterar origem"); }
        { var t = exemplo(); verificar(t.ultimas(2).linhas().get(1).get(0).equals("C"),"Mantém ordem nas últimas linhas"); }
        System.out.println("OK: transformações de relatórios.");
    }
}
