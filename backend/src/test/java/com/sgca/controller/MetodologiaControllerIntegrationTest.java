package com.sgca.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sgca.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
@WithUserDetails(IntegrationTest.OPERADOR)
class MetodologiaControllerIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Test
    void listaMetodologiasDisponiveis() throws Exception {
        mvc.perform(get("/api/v1/methodologies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].codigo").value("SGCA"))
                .andExpect(jsonPath("$[0].nome").value("SGCA"))
                .andExpect(jsonPath("$[0].versaoAtual").value("0.2"));
    }

    @Test
    void versaoAtualExpoeCatalogoCompleto() throws Exception {
        mvc.perform(get("/api/v1/methodologies/SGCA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("SGCA"))
                .andExpect(jsonPath("$.versao").value("0.2"))
                .andExpect(jsonPath("$.status").value("ATIVA"))
                .andExpect(jsonPath("$.referenciaEspecificacao").value("docs/methodology/sgca-v0.2.md"))
                .andExpect(jsonPath("$.niveisAmeaca", hasSize(10)))
                .andExpect(jsonPath("$.niveisAmeaca[6].codigo").value("DRAGON"))
                .andExpect(jsonPath("$.niveisAmeaca[6].ordem").value(7))
                .andExpect(jsonPath("$.niveisAmeaca[6].nome").value("Dragão"))
                .andExpect(jsonPath("$.niveisAmeaca[6].cor").value("#D65A46"))
                .andExpect(jsonPath("$.niveisAmeaca[6].descricao")
                        .value("O sistema como um todo. Recuperação: mobilização total; recuperação incompleta."))
                .andExpect(jsonPath("$.atributos", hasSize(8)))
                .andExpect(jsonPath("$.atributos[*].codigo")
                        .value(contains(
                                "IMPACT",
                                "SCOPE",
                                "IRREVERSIBILITY",
                                "COMPLEXITY",
                                "RESISTANCE",
                                "UNPREDICTABILITY",
                                "ESCALATION",
                                "URGENCY")))
                .andExpect(jsonPath("$.atributos[0].ordemExibicao").value(1))
                .andExpect(jsonPath("$.atributos[0].notaMinima").value(0))
                .andExpect(jsonPath("$.atributos[0].notaMaxima").value(10))
                // Âncoras em ordem de nota; "—" da especificação vira exemplo nulo.
                .andExpect(jsonPath("$.atributos[0].ancoras[*].nota").value(contains(0, 3, 5, 7, 10)))
                .andExpect(jsonPath("$.atributos[0].ancoras[0].descricao").value("Nada é atingido."))
                .andExpect(jsonPath("$.atributos[0].ancoras[0].exemplo").value(nullValue()))
                .andExpect(jsonPath("$.atributos[0].ancoras[2].descricao").value("Uma função central."))
                .andExpect(jsonPath("$.atributos[0].ancoras[2].exemplo")
                        .value("Perder o cliente que traz 40% da receita."))
                .andExpect(jsonPath("$.atributos[7].ancoras[4].descricao")
                        .value("Janela fechada ou menor que a resposta: o dano chega antes."))
                .andExpect(
                        jsonPath("$.tiposClassificacao[*].codigo").value(contains("ABSOLUTA", "RELATIVA", "POTENCIAL")))
                .andExpect(jsonPath("$.dominios", hasSize(8)))
                .andExpect(jsonPath("$.contencao[*].codigo")
                        .value(contains("EASY", "MODERATE", "DIFFICULT", "EXTREME", "UNDETERMINED")))
                .andExpect(jsonPath("$.comportamento", hasSize(5)))
                .andExpect(jsonPath("$.estadosAmeaca[*].codigo")
                        .value(contains("ACTIVE", "IN_CONTAINMENT", "CONTAINED", "NEUTRALIZED")))
                .andExpect(jsonPath("$.natureza[*].codigo").value(contains("RISK", "INCIDENT")))
                .andExpect(jsonPath("$.natureza[0].nome").value("Risco"))
                .andExpect(jsonPath("$.probabilidade[*].codigo")
                        .value(contains("RARE", "UNLIKELY", "POSSIBLE", "LIKELY", "ALMOST_CERTAIN", "UNDETERMINED")))
                .andExpect(jsonPath("$.probabilidade[4].nome").value("Quase certa"));
    }

    @Test
    void versaoAnteriorContinuaDisponivelComSeuProprioCatalogo() throws Exception {
        mvc.perform(get("/api/v1/methodologies/SGCA/versions/0.1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.versao").value("0.1"))
                .andExpect(jsonPath("$.status").value("DESCONTINUADA"))
                .andExpect(jsonPath("$.niveisAmeaca[6].descricao")
                        .value("Ameaça sistêmica, exigindo mobilização extraordinária."))
                .andExpect(jsonPath("$.atributos[*].codigo")
                        .value(contains(
                                "IMPACT",
                                "SCOPE",
                                "COMPLEXITY",
                                "URGENCY",
                                "ESCALATION",
                                "UNPREDICTABILITY",
                                "IRREVERSIBILITY",
                                "RESISTANCE")))
                .andExpect(jsonPath("$.atributos[0].ancoras", hasSize(0)))
                .andExpect(jsonPath("$.natureza", hasSize(0)))
                .andExpect(jsonPath("$.probabilidade", hasSize(0)));
    }

    @Test
    void metodologiaInexistenteRetorna404() throws Exception {
        mvc.perform(get("/api/v1/methodologies/NAO_EXISTE"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Metodologia não encontrada."));
    }

    @Test
    void versaoInexistenteRetorna404ComProblemDetail() throws Exception {
        mvc.perform(get("/api/v1/methodologies/SGCA/versions/9.9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Versão de metodologia não encontrada."));
    }
}
