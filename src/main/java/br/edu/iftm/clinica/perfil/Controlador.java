package br.edu.iftm.clinica.perfil;

import java.lang.annotation.*;

/**
 * Estereótipo «controlador» do PerfilClinica (Diagrama de Perfil).
 * Estende a metaclasse Class. Tag: rotaBase.
 * Restrição {rotaBase começa com /}: aplicado nos 7 controladores do pacote controle.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Controlador {
    String rotaBase();
}
