package com.sgca.model.entity;

import com.sgca.model.enums.OrigemAvaliacao;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

/**
 * Retrato de uma ameaça em determinado momento, feito em uma única versão de metodologia. Imutável:
 * correções e reavaliações são novos registros.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Immutable
public class Avaliacao {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID ameacaId;
    private UUID autorId;
    private UUID versaoMetodologiaId;

    @Enumerated(EnumType.STRING)
    private OrigemAvaliacao origem;

    /** Token pessoal usado pelo agente de IA ({@code AGENTE_IA}); vira {@code null} quando o token é revogado. */
    private UUID tokenAcessoId;

    /** Código de natureza (risco/incidente); {@code null} nas versões que não a definem. */
    private String natureza;

    /** Chance de o risco se materializar; {@code null} em incidentes e nas versões que não a definem. */
    private String probabilidade;

    private String contencao;
    private String comportamento;
    private String estadoAmeaca;
    private String recursosDisponiveis;
    private String resumo;
    private String incertezas;

    private OffsetDateTime criadoEm;

    @ElementCollection
    @CollectionTable(name = "avaliacao_classificacao", joinColumns = @JoinColumn(name = "avaliacao_id"))
    private List<ClassificacaoAvaliacao> classificacoes = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "avaliacao_pontuacao", joinColumns = @JoinColumn(name = "avaliacao_id"))
    private List<PontuacaoAtributo> pontuacoes = new ArrayList<>();

    @Builder
    public Avaliacao(
            UUID ameacaId,
            UUID autorId,
            UUID versaoMetodologiaId,
            OrigemAvaliacao origem,
            UUID tokenAcessoId,
            String natureza,
            String probabilidade,
            String contencao,
            String comportamento,
            String estadoAmeaca,
            String recursosDisponiveis,
            String resumo,
            String incertezas,
            List<ClassificacaoAvaliacao> classificacoes,
            List<PontuacaoAtributo> pontuacoes) {
        this.ameacaId = ameacaId;
        this.autorId = autorId;
        this.versaoMetodologiaId = versaoMetodologiaId;
        this.origem = origem;
        this.tokenAcessoId = tokenAcessoId;
        this.natureza = natureza;
        this.probabilidade = probabilidade;
        this.contencao = contencao;
        this.comportamento = comportamento;
        this.estadoAmeaca = estadoAmeaca;
        this.recursosDisponiveis = recursosDisponiveis;
        this.resumo = resumo;
        this.incertezas = incertezas;
        this.classificacoes.addAll(classificacoes);
        this.pontuacoes.addAll(pontuacoes);
        this.criadoEm = agora();
    }

    /** Precisão de microssegundos, a mesma do PostgreSQL. */
    private static OffsetDateTime agora() {
        return OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    }
}
