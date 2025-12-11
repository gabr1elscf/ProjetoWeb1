package br.com.estoque.manutencao;

import br.com.estoque.persistencia.Repositorio;
import br.com.estoque.servico.EstoqueService;
import br.com.estoque.auditoria.AuditoriaEstoque;
import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import java.util.zip.*;

public final class Backups {
    private Backups() { }
    private static String sha(byte[] dados) {
        try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(dados));}
        catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
    public static void criar(Path destino,EstoqueService estoque) throws IOException {
        byte[] dados=Repositorio.serializar(estoque.exportarEstado());var bytes=new ByteArrayOutputStream();
        try(var zip=new ZipOutputStream(bytes,StandardCharsets.UTF_8)){
            zip.putNextEntry(new ZipEntry("estoque.dat"));zip.write(dados);zip.closeEntry();
            zip.putNextEntry(new ZipEntry("sha256.txt"));zip.write(sha(dados).getBytes(StandardCharsets.US_ASCII));zip.closeEntry();
        }
        Files.createDirectories(destino.toAbsolutePath().getParent());Files.write(destino,bytes.toByteArray(),StandardOpenOption.CREATE_NEW);
    }
}
