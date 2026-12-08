package com.sgca.service;

import static com.sgca.utils.TextoUtils.limpar;

import com.sgca.exception.RequisicaoInvalidaException;
import com.sgca.model.dto.AvaliacaoResponse;
import com.sgca.model.dto.ClassificacaoDto;
import com.sgca.model.dto.NovaAvaliacaoRequest;
import com.sgca.model.dto.PontuacaoDto;
import com.sgca.model.entity.Atributo;
import com.sgca.model.entity.Avaliacao;
import com.sgca.model.entity.ClassificacaoAvaliacao;
import com.sgca.model.entity.Metodologia;
import com.sgca.model.entity.NivelAmeaca;
import com.sgca.model.entity.OpcaoMetodologia;
import com.sgca.model.entity.PontuacaoAtributo;
import com.sgca.model.entity.TokenAcesso;
import com.sgca.model.entity.VersaoMetodologia;
import com.sgca.model.enums.CategoriaOpcao;
import com.sgca.model.enums.OrigemAvaliacao;
import com.sgca.model.enums.StatusMetodologia;
import com.sgca.model.enums.TipoClassificacao;
import com.sgca.repository.AtributoRepository;
import com.sgca.repository.AvaliacaoRepository;
import com.sgca.repository.MetodologiaRepository;
import com.sgca.repository.NivelAmeacaRepository;
import com.sgca.repository.OpcaoMetodologiaRepository;
import com.sgca.repository.TokenAcessoRepository;
import com.sgca.repository.VersaoMetodologiaRepository;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registro e leitura de avaliações, validadas contra o catálogo da versão de metodologia. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class AvaliacaoService {

    /** Códigos de natureza da SGCA v0.2 que mudam a regra da probabilidade (seção 6 da especificação). */
    private static final String NATUREZA_RISCO = "RISK";

    private static final String NATUREZA_INCIDENTE = "INCIDENT";

    private final AvaliacaoRepository avaliacaoRepository;
    private final MetodologiaRepository metodologiaRepository;
    private final VersaoMetodologiaRepository versaoRepository;
    private final NivelAmeacaRepository nivelAmeacaRepository;
    private final AtributoRepository atributoRepository;
    private final OpcaoMetodologiaRepository opcaoRepository;
    private final TokenAcessoRepository tokenAcessoRepository;

    /**
     * Grava a avaliação na versão vigente da metodologia escolhida. {@code tokenAcessoId}: token pessoal usado pelo
     * agente de IA ({@code AGENTE_IA}); {@code null} nas demais origens.
     */
    @Transactional
    public Avaliacao registrar(
            UUID ameacaId, UUID autorId, OrigemAvaliacao origem, UUID tokenAcessoId, NovaAvaliacaoRequest request) {
        Metodologia metodologia = metodologiaRepository
                .findByCodigo(request.metodologia())
                .orElseThrow(
                        () -> new RequisicaoInvalidaException("Metodologia desconhecida: " + request.metodologia()));
        UUID versaoId = versaoRepository
                .findByMetodologiaIdAndStatus(metodologia.getId(), StatusMetodologia.ATIVA)
                .orElseThrow(() -> new RequisicaoInvalidaException("Metodologia sem versão vigente."))
                .getId();

        Map<CategoriaOpcao, List<String>> opcoes =
                opcaoRepository.findByVersaoMetodologiaIdOrderByCategoriaAscOrdemExibicaoAsc(versaoId).stream()
                        .collect(Collectors.groupingBy(
                                OpcaoMetodologia::getCategoria,
                                Collectors.mapping(OpcaoMetodologia::getCodigo, Collectors.toList())));
        String natureza = validarOpcao(opcoes, CategoriaOpcao.NATUREZA, request.natureza(), "natureza");
        String probabilidade =
                validarOpcao(opcoes, CategoriaOpcao.PROBABILIDADE, request.probabilidade(), "probabilidade");
        validarNaturezaEProbabilidade(opcoes, natureza, probabilidade);

        return avaliacaoRepository.save(Avaliacao.builder()
                .ameacaId(ameacaId)
                .autorId(autorId)
                .versaoMetodologiaId(versaoId)
                .origem(origem)
                .tokenAcessoId(tokenAcessoId)
                .classificacoes(montarClassificacoes(versaoId, request.classificacoes()))
                .pontuacoes(montarPontuacoes(versaoId, request.pontuacoes()))
                .natureza(natureza)
                .probabilidade(probabilidade)
                .contencao(validarOpcao(opcoes, CategoriaOpcao.CONTENCAO, request.contencao(), "contenção"))
                .comportamento(
                        validarOpcao(opcoes, CategoriaOpcao.COMPORTAMENTO, request.comportamento(), "comportamento"))
                .estadoAmeaca(
                        validarOpcao(opcoes, CategoriaOpcao.ESTADO_AMEACA, request.estadoAmeaca(), "estado da ameaça"))
                .recursosDisponiveis(limpar(request.recursosDisponiveis()))
                .resumo(limpar(request.resumo()))
                .incertezas(limpar(request.incertezas()))
                .build());
    }

    public Optional<AvaliacaoResponse> buscarAtual(UUID ameacaId) {
        return avaliacaoRepository
                .findFirstByAmeacaIdOrderByCriadoEmDescIdDesc(ameacaId)
                .map(this::paraResposta);
    }

    /** Converte para a resposta da API, com códigos do catálogo na ordem canônica. */
    public AvaliacaoResponse paraResposta(Avaliacao avaliacao) {
        VersaoMetodologia versao =
                versaoRepository.findById(avaliacao.getVersaoMetodologiaId()).orElseThrow();
        Metodologia metodologia =
                metodologiaRepository.findById(versao.getMetodologiaId()).orElseThrow();
        Map<UUID, String> codigosNiveis =
                nivelAmeacaRepository.findByVersaoMetodologiaIdOrderByOrdem(versao.getId()).stream()
                        .collect(Collectors.toMap(NivelAmeaca::getId, NivelAmeaca::getCodigo));
        Map<UUID, PontuacaoAtributo> pontuacoesPorAtributo = avaliacao.getPontuacoes().stream()
                .collect(Collectors.toMap(PontuacaoAtributo::getAtributoId, Function.identity()));
        Map<TipoClassificacao, ClassificacaoAvaliacao> classificacoesPorTipo = new EnumMap<>(TipoClassificacao.class);
        avaliacao.getClassificacoes().forEach(c -> classificacoesPorTipo.put(c.getTipo(), c));

        List<ClassificacaoDto> classificacoes = Arrays.stream(TipoClassificacao.values())
                .map(tipo -> {
                    ClassificacaoAvaliacao c = classificacoesPorTipo.get(tipo);
                    return c == null
                            ? new ClassificacaoDto(tipo, null, null)
                            : new ClassificacaoDto(tipo, codigosNiveis.get(c.getNivelAmeacaId()), c.getJustificativa());
                })
                .toList();
        List<PontuacaoDto> pontuacoes =
                atributoRepository.findByVersaoMetodologiaIdOrderByOrdemExibicao(versao.getId()).stream()
                        .map(atributo -> {
                            PontuacaoAtributo p = pontuacoesPorAtributo.get(atributo.getId());
                            return p == null
                                    ? new PontuacaoDto(atributo.getCodigo(), null, null)
                                    : new PontuacaoDto(
                                            atributo.getCodigo(),
                                            p.getNota() == null
                                                    ? null
                                                    : p.getNota().intValue(),
                                            p.getJustificativa());
                        })
                        .toList();

        return new AvaliacaoResponse(
                avaliacao.getId(),
                metodologia.getCodigo(),
                versao.getVersao(),
                avaliacao.getOrigem(),
                nomeDoToken(avaliacao),
                classificacoes,
                pontuacoes,
                avaliacao.getNatureza(),
                avaliacao.getProbabilidade(),
                avaliacao.getContencao(),
                avaliacao.getComportamento(),
                avaliacao.getEstadoAmeaca(),
                avaliacao.getRecursosDisponiveis(),
                avaliacao.getResumo(),
                avaliacao.getIncertezas(),
                avaliacao.getCriadoEm());
    }

    /** Nome do token que gravou a avaliação, só se ele ainda existir e for do autor (nunca o de outro operador). */
    private String nomeDoToken(Avaliacao avaliacao) {
        if (avaliacao.getTokenAcessoId() == null) {
            return null;
        }
        return tokenAcessoRepository
                .findByIdAndUsuarioId(avaliacao.getTokenAcessoId(), avaliacao.getAutorId())
                .map(TokenAcesso::getNome)
                .orElse(null);
    }

    /** Sempre grava as três classificações; as omitidas ficam desconhecidas. */
    private List<ClassificacaoAvaliacao> montarClassificacoes(UUID versaoId, List<ClassificacaoDto> recebidas) {
        List<NivelAmeaca> niveisDaVersao = nivelAmeacaRepository.findByVersaoMetodologiaIdOrderByOrdem(versaoId);
        Map<String, UUID> niveis =
                niveisDaVersao.stream().collect(Collectors.toMap(NivelAmeaca::getCodigo, NivelAmeaca::getId));
        Map<TipoClassificacao, ClassificacaoDto> porTipo = new EnumMap<>(TipoClassificacao.class);
        for (ClassificacaoDto c : Objects.requireNonNullElse(recebidas, List.<ClassificacaoDto>of())) {
            if (porTipo.put(c.tipo(), c) != null) {
                throw new RequisicaoInvalidaException("Classificação repetida: " + c.tipo());
            }
        }

        return Arrays.stream(TipoClassificacao.values())
                .map(tipo -> {
                    ClassificacaoDto c = porTipo.get(tipo);
                    String codigoNivel = c == null ? null : limpar(c.nivel());
                    UUID nivelId = null;
                    if (codigoNivel != null) {
                        nivelId = niveis.get(codigoNivel);
                        if (nivelId == null) {
                            throw new RequisicaoInvalidaException("Nível de ameaça desconhecido: %s. Aceitos: %s."
                                    .formatted(
                                            codigoNivel,
                                            niveisDaVersao.stream()
                                                    .map(NivelAmeaca::getCodigo)
                                                    .collect(Collectors.joining(", "))));
                        }
                    }
                    return new ClassificacaoAvaliacao(
                            versaoId, tipo, nivelId, c == null ? null : limpar(c.justificativa()));
                })
                .toList();
    }

    /** Sempre grava todos os atributos da versão; os omitidos ficam indeterminados (null, não zero). */
    private List<PontuacaoAtributo> montarPontuacoes(UUID versaoId, List<PontuacaoDto> recebidas) {
        List<Atributo> atributos = atributoRepository.findByVersaoMetodologiaIdOrderByOrdemExibicao(versaoId);
        Map<String, Atributo> porCodigo =
                atributos.stream().collect(Collectors.toMap(Atributo::getCodigo, Function.identity()));
        Map<String, PontuacaoDto> porAtributo = new HashMap<>();
        for (PontuacaoDto p : Objects.requireNonNullElse(recebidas, List.<PontuacaoDto>of())) {
            Atributo atributo = porCodigo.get(p.atributo());
            if (atributo == null) {
                throw new RequisicaoInvalidaException("Atributo desconhecido: %s. Aceitos: %s."
                        .formatted(
                                p.atributo(),
                                atributos.stream().map(Atributo::getCodigo).collect(Collectors.joining(", "))));
            }
            if (porAtributo.put(p.atributo(), p) != null) {
                throw new RequisicaoInvalidaException("Atributo repetido: " + p.atributo());
            }
            if (p.nota() != null && (p.nota() < atributo.getNotaMinima() || p.nota() > atributo.getNotaMaxima())) {
                throw new RequisicaoInvalidaException("Nota de %s fora da faixa (%d a %d)."
                        .formatted(atributo.getNome(), atributo.getNotaMinima(), atributo.getNotaMaxima()));
            }
        }

        return atributos.stream()
                .map(atributo -> {
                    PontuacaoDto p = porAtributo.get(atributo.getCodigo());
                    return p == null
                            ? new PontuacaoAtributo(versaoId, atributo.getId(), null, null)
                            : new PontuacaoAtributo(
                                    versaoId,
                                    atributo.getId(),
                                    p.nota() == null ? null : p.nota().shortValue(),
                                    limpar(p.justificativa()));
                })
                .toList();
    }

    /** Código vazio vira {@code null}; código fora do vocabulário da versão é rejeitado com as opções aceitas. */
    private static String validarOpcao(
            Map<CategoriaOpcao, List<String>> opcoes, CategoriaOpcao categoria, String codigo, String rotulo) {
        String limpo = limpar(codigo);
        List<String> aceitas = opcoes.getOrDefault(categoria, List.of());
        if (limpo != null && aceitas.isEmpty()) {
            throw new RequisicaoInvalidaException("Esta versão da metodologia não usa " + rotulo
                    + ": deixe o campo vazio (recebido: " + limpo + ").");
        }
        if (limpo != null && !aceitas.contains(limpo)) {
            throw new RequisicaoInvalidaException(
                    "Opção de %s desconhecida: %s. Aceitas: %s.".formatted(rotulo, limpo, String.join(", ", aceitas)));
        }
        return limpo;
    }

    /**
     * Nas versões que definem natureza, ela é obrigatória; a probabilidade é obrigatória para riscos
     * ({@code UNDETERMINED} vale como resposta) e vazia para incidentes. Versões sem natureza não aceitam nenhuma
     * das duas (já rejeitado em {@link #validarOpcao}).
     */
    private static void validarNaturezaEProbabilidade(
            Map<CategoriaOpcao, List<String>> opcoes, String natureza, String probabilidade) {
        List<String> naturezas = opcoes.getOrDefault(CategoriaOpcao.NATUREZA, List.of());
        if (naturezas.isEmpty()) {
            return;
        }
        if (natureza == null) {
            throw new RequisicaoInvalidaException(
                    "Natureza obrigatória nesta versão da metodologia. Aceitas: " + String.join(", ", naturezas) + ".");
        }
        if (NATUREZA_RISCO.equals(natureza) && probabilidade == null) {
            throw new RequisicaoInvalidaException("Probabilidade obrigatória quando a natureza é RISK"
                    + " (use UNDETERMINED se não for possível estimar). Aceitas: "
                    + String.join(", ", opcoes.getOrDefault(CategoriaOpcao.PROBABILIDADE, List.of())) + ".");
        }
        if (NATUREZA_INCIDENTE.equals(natureza) && probabilidade != null) {
            throw new RequisicaoInvalidaException(
                    "Probabilidade só se aplica a riscos: deixe-a vazia quando a natureza é INCIDENT (recebido: "
                            + probabilidade + ").");
        }
    }
}
