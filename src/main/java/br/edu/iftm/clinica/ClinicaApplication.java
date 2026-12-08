package br.edu.iftm.clinica;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Sistema de Gestão para Clínica de Atendimento Psicopedagógico a Crianças Autistas.
 * TCD - Engenharia de Software 3 - IFTM Campus Patrocínio.
 *
 * Pacotes (Diagrama de Pacotes): visao (templates), controle, modelo, persistencia, servicos
 * e perfil (estereótipos do Diagrama de Perfil).
 *
 * @EnableScheduling liga o «servicoAutomatico» que publica os relatórios finalizados
 * (Diagrama de Estados: Finalizado --after(30 s) / publicar()--> Disponível).
 */
@SpringBootApplication
@EnableScheduling
public class ClinicaApplication {

    public static void main(String[] args) {
        SpringApplication.run(ClinicaApplication.class, args);
    }
}
