package br.com.academia.modelo;

import java.io.Serializable;

public final class Modalidade implements Serializable {
    private static final long serialVersionUID = 1L;
    private final int id;
    private final String nome;

    public Modalidade(int id, String nome) {
        this.id = Validacao.positivo(id, "Código");
        this.nome = Validacao.texto(nome, "Nome da modalidade");
    }

    public int getId() { return id; }
    public String getNome() { return nome; }
    @Override
    public String toString() { return id + " - " + nome; }
}
