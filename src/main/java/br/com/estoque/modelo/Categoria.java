package br.com.estoque.modelo;

/** Categoria imutável, identificada por um código estável. */
public record Categoria(long id, String nome) {
    public Categoria {
        if (id <= 0) throw new IllegalArgumentException("Código de categoria inválido.");
        nome = validarNome(nome);
    }

    public static String validarNome(String nome) {
        if (nome == null || nome.isBlank() || nome.strip().length() > 120) {
            throw new IllegalArgumentException("Informe um nome entre 1 e 120 caracteres.");
        }
        if (nome.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("O nome não pode conter caracteres de controle.");
        }
        return nome.strip();
    }
}
