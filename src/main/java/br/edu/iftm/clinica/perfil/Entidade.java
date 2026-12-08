package br.edu.iftm.clinica.perfil;

import java.lang.annotation.*;

/**
 * Estereótipo «entidade» do PerfilClinica (Diagrama de Perfil).
 * Estende a metaclasse Class. Tags: tabela, chavePrimaria.
 * Restrição {toda entidade deve possuir uma tabela no banco de dados}.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Entidade {
    String tabela() default "";
    String chavePrimaria() default "id";
}
