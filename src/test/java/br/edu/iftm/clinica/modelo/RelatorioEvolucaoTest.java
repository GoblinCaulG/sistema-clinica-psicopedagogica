package br.edu.iftm.clinica.modelo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testes de unidade (JUnit) da classe RelatorioEvolucao.
 * Cada teste confere uma transição do Diagrama de Estados do relatório.
 */
class RelatorioEvolucaoTest {

    private static final Map<String, String> COMPLETO =
            Map.of("Comportamento", "Participativo", "Atenção", "Boa", "Evolução", "Avançou");
    private static final Map<String, String> INCOMPLETO =
            Map.of("Comportamento", "Participativo", "Atenção", "", "Evolução", "");

    @Test
    @DisplayName("CTU01 - encerrarSessao / abrirModeloPadrao(): Não Iniciado vai para Em Elaboração")
    void ctu01AbrirModeloPadrao() {
        RelatorioEvolucao relatorio = Cenario.modeloPadrao().gerarRelatorio();
        assertEquals(StatusRelatorio.NAO_INICIADO, relatorio.getStatus());

        relatorio.abrirModeloPadrao();

        assertEquals(StatusRelatorio.EM_ELABORACAO, relatorio.getStatus());
        assertEquals(3, relatorio.getValores().size());
    }

    @Test
    @DisplayName("CTU02 - salvarRascunho / preencherCampos(): continua Em Elaboração (autotransição)")
    void ctu02SalvarRascunho() {
        RelatorioEvolucao relatorio = Cenario.relatorioEmElaboracao(Cenario.responsavel(1, "Maria"));

        relatorio.preencherCampos(INCOMPLETO);
        relatorio.salvarRascunho();

        assertEquals(StatusRelatorio.EM_ELABORACAO, relatorio.getStatus());
        assertEquals("Participativo", relatorio.getValores().get("Comportamento"));
    }

    @Test
    @DisplayName("CTU03 - finalizar [relatório completo]: relatório incompleto não é finalizado")
    void ctu03NaoFinalizaIncompleto() {
        RelatorioEvolucao relatorio = Cenario.relatorioEmElaboracao(Cenario.responsavel(1, "Maria"));
        relatorio.preencherCampos(INCOMPLETO);

        assertFalse(relatorio.isCompleto());
        assertThrows(IllegalStateException.class, relatorio::finalizar);
        assertEquals(StatusRelatorio.EM_ELABORACAO, relatorio.getStatus());
    }

    @Test
    @DisplayName("CTU04 - finalizar [relatório completo]: vai para Finalizado e não pode mais ser alterado")
    void ctu04FinalizarCompleto() {
        RelatorioEvolucao relatorio = Cenario.relatorioEmElaboracao(Cenario.responsavel(1, "Maria"));
        relatorio.preencherCampos(COMPLETO);

        relatorio.finalizar();

        assertEquals(StatusRelatorio.FINALIZADO, relatorio.getStatus());
        assertThrows(IllegalStateException.class, () -> relatorio.preencherCampos(INCOMPLETO));
    }

    @Test
    @DisplayName("CTU05 - reabrirParaCorrecao: Finalizado volta para Em Elaboração")
    void ctu05ReabrirParaCorrecao() {
        RelatorioEvolucao relatorio = Cenario.relatorioEmElaboracao(Cenario.responsavel(1, "Maria"));
        relatorio.preencherCampos(COMPLETO);
        relatorio.finalizar();

        relatorio.reabrirParaCorrecao();

        assertEquals(StatusRelatorio.EM_ELABORACAO, relatorio.getStatus());
    }

    @Test
    @DisplayName("CTU06 - after(30 s) / publicar(): Finalizado vai para Disponível e notifica o responsável")
    void ctu06PublicarNotificaResponsavel() {
        Responsavel maria = Cenario.responsavel(1, "Maria");
        RelatorioEvolucao relatorio = Cenario.relatorioEmElaboracao(maria);
        relatorio.preencherCampos(COMPLETO);
        relatorio.finalizar();

        relatorio.publicar();

        assertEquals(StatusRelatorio.DISPONIVEL, relatorio.getStatus());
        assertEquals(1, maria.getNotificacoes().size());
        assertEquals(Notificacao.RELATORIO, maria.getNotificacoes().get(0).getTipo());
    }

    @Test
    @DisplayName("CTU07 - Relatório em elaboração não pode ser publicado")
    void ctu07NaoPublicaEmElaboracao() {
        RelatorioEvolucao relatorio = Cenario.relatorioEmElaboracao(Cenario.responsavel(1, "Maria"));

        assertThrows(IllegalStateException.class, relatorio::publicar);
    }

    @Test
    @DisplayName("CTU08 - acessarRelatorio / registrarVisualizacao(): Disponível vai para Visualizado")
    void ctu08RegistrarVisualizacao() {
        RelatorioEvolucao relatorio = Cenario.relatorioEmElaboracao(Cenario.responsavel(1, "Maria"));
        relatorio.preencherCampos(COMPLETO);
        relatorio.finalizar();
        relatorio.publicar();

        relatorio.registrarVisualizacao();

        assertEquals(StatusRelatorio.VISUALIZADO, relatorio.getStatus());
        assertNotNull(relatorio.getDataVisualizacao());
    }

    @Test
    @DisplayName("CTU09 - Família não vê relatório que ainda não foi publicado")
    void ctu09NaoVisualizaAntesDePublicar() {
        RelatorioEvolucao relatorio = Cenario.relatorioEmElaboracao(Cenario.responsavel(1, "Maria"));

        assertThrows(IllegalStateException.class, relatorio::registrarVisualizacao);
        assertTrue(relatorio.getDataVisualizacao() == null);
    }
}
