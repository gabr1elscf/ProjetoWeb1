package br.com.academia.modelo;

import java.io.Serializable;

public abstract class Pessoa implements Serializable {
    private static final long serialVersionUID = 1L;
    private final int id;
    private String nome;
    private String telefone;

    protected Pessoa(int id, String nome, String telefone) {
        this.id = Validacao.positivo(id, "Código");
        editarPessoa(nome, telefone);
    }

    protected final void editarPessoa(String nome, String telefone) {
        String novoNome = Validacao.texto(nome, "Nome");
        String novoTelefone = Validacao.texto(telefone, "Telefone");
        if (!novoTelefone.matches("[0-9()+ .-]{8,25}")
                || novoTelefone.replaceAll("\\D", "").length() < 8) {
            throw new IllegalArgumentException("Informe um telefone válido com pelo menos 8 dígitos.");
        }
        this.nome = novoNome;
        this.telefone = novoTelefone;
    }

    public int getId() { return id; }
    public String getNome() { return nome; }
    public String getTelefone() { return telefone; }

    @Override
    public String toString() { return id + " - " + nome + " | Telefone: " + telefone; }
}
