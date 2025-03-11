package br.com.estoque.consulta;

import java.lang.annotation.*;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Consulta {
    String nome();
    String descricao();
    String[] campos() default {};
}
