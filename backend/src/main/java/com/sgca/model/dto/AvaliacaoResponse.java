package com.sgca.model.dto;

import com.sgca.model.enums.OrigemAvaliacao;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Avaliação com códigos do catálogo. O frontend resolve nomes e cores pela versão da metodologia
 * ({@code GET /methodologies/{metodologia}/versions/{versaoMetodologia}}). Sempre traz as três
 * classificações e todos os atributos da versão, na ordem canônica. Natureza e probabilidade ficam
 * {@code null} nas versões que não as definem. {@code tokenAcessoNome}: nome do token pessoal com que um agente de
 * IA gravou a avaliação ({@code AGENTE_IA}); {@code null} nas demais origens e depois que o token é revogado.
 */
public record AvaliacaoResponse(
        UUID id,
        String metodologia,
        String versaoMetodologia,
        OrigemAvaliacao origem,
        String tokenAcessoNome,
        List<ClassificacaoDto> classificacoes,
        List<PontuacaoDto> pontuacoes,
        String natureza,
        String probabilidade,
        String contencao,
        String comportamento,
        String estadoAmeaca,
        String recursosDisponiveis,
        String resumo,
        String incertezas,
        OffsetDateTime criadoEm) {}
