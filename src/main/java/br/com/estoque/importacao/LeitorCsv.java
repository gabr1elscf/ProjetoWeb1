package br.com.estoque.importacao;

import java.util.*;
import java.io.IOException;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;

public final class LeitorCsv {
    private LeitorCsv() { }
    public static List<List<String>> ler(String texto) {
        Objects.requireNonNull(texto);
        if(texto.startsWith("\uFEFF"))texto=texto.substring(1);
        var linhas=new ArrayList<List<String>>();var linha=new ArrayList<String>();var campo=new StringBuilder();
        boolean aspas=false,fechado=false;
        for(int i=0;i<texto.length();i++) {
            char c=texto.charAt(i);
            if(aspas){if(c=='"'){if(i+1<texto.length() && texto.charAt(i+1)=='"'){campo.append('"');i++;}else{aspas=false;fechado=true;}}else campo.append(c);continue;}
            if(c==';'){linha.add(campo.toString());campo.setLength(0);fechado=false;}
            else if(c=='\r' || c=='\n') {
                if(c=='\r' && i+1<texto.length() && texto.charAt(i+1)=='\n')i++;
                linha.add(campo.toString());if(linha.stream().anyMatch(v -> !v.isBlank()))linhas.add(List.copyOf(linha));
                linha.clear();campo.setLength(0);fechado=false;
            } else if(c=='"'){if(campo.length()!=0 || fechado)throw new IllegalArgumentException("Aspas em posição inválida no CSV.");aspas=true;}
            else {if(fechado)throw new IllegalArgumentException("Conteúdo após fechamento de aspas no CSV.");campo.append(c);}
        }
        if(aspas)throw new IllegalArgumentException("Campo com aspas não encerradas no CSV.");
        if(campo.length()>0 || !linha.isEmpty() || fechado){linha.add(campo.toString());if(linha.stream().anyMatch(v -> !v.isBlank()))linhas.add(List.copyOf(linha));}
        return List.copyOf(linhas);
    }
}
