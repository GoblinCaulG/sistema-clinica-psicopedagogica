package br.edu.iftm.clinica.perfil;

import java.lang.annotation.*;

/**
 * Estereótipo «dadoSensivel» do PerfilClinica (Diagrama de Perfil).
 * Estende a metaclasse Property. Tags: nivelProtecao, baseLegalLGPD.
 * Restrição {acesso restrito ao perfil autorizado (LGPD)}: só a secretaria (cadastro) e a
 * psicopedagoga (sessão) veem o diagnóstico; o CPF aparece mascarado no contrato.
 * Aplicado em Pessoa.cpf e Crianca.diagnostico.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface DadoSensivel {
    String nivelProtecao();
    String baseLegalLGPD();
}
