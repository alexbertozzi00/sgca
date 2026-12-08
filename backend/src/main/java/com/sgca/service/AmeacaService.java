package com.sgca.service;

import static com.sgca.utils.TextoUtils.limpar;

import com.sgca.exception.ConflitoException;
import com.sgca.exception.RecursoNaoEncontradoException;
import com.sgca.exception.RequisicaoInvalidaException;
import com.sgca.model.dto.AmeacaResponse;
import com.sgca.model.dto.AmeacaResumoDto;
import com.sgca.model.dto.AvaliacaoResponse;
import com.sgca.model.dto.EditarAmeacaRequest;
import com.sgca.model.dto.NovaAmeacaRequest;
import com.sgca.model.dto.NovaAvaliacaoRequest;
import com.sgca.model.dto.OrigemUltimaAvaliacaoDto;
import com.sgca.model.entity.Ameaca;
import com.sgca.model.entity.Avaliacao;
import com.sgca.model.entity.Dominio;
import com.sgca.model.enums.OrigemAvaliacao;
import com.sgca.repository.AmeacaRepository;
import com.sgca.repository.AvaliacaoRepository;
import com.sgca.repository.DominioRepository;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Ameaças do operador autenticado. O proprietário vem sempre da sessão, nunca do cliente. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class AmeacaService {

    private final AmeacaRepository ameacaRepository;
    private final DominioRepository dominioRepository;
    private final AvaliacaoRepository avaliacaoRepository;
    private final AvaliacaoService avaliacaoService;

    /**
     * Ativas (mais recentes primeiro) ou arquivadas (arquivadas mais recentemente primeiro), com a origem da avaliação
     * atual de cada uma (uma consulta para todas).
     */
    public List<AmeacaResumoDto> listar(UUID usuarioId, boolean arquivadas) {
        List<Ameaca> ameacas = arquivadas
                ? ameacaRepository.findByProprietarioIdAndArquivadoEmIsNotNullOrderByArquivadoEmDesc(usuarioId)
                : ameacaRepository.findByProprietarioIdAndArquivadoEmIsNullOrderByCriadoEmDesc(usuarioId);
        if (ameacas.isEmpty()) {
            return List.of();
        }
        Map<UUID, OrigemAvaliacao> origens =
                avaliacaoRepository
                        .buscarOrigensAtuais(ameacas.stream().map(Ameaca::getId).toList())
                        .stream()
                        .collect(Collectors.toMap(
                                OrigemUltimaAvaliacaoDto::ameacaId, o -> OrigemAvaliacao.valueOf(o.origem())));
        return ameacas.stream()
                .map(a -> new AmeacaResumoDto(
                        a.getId(),
                        a.getTitulo(),
                        a.getSistemaReferencia(),
                        a.getCriadoEm(),
                        a.getArquivadoEm(),
                        origens.get(a.getId())))
                .toList();
    }

    /**
     * Cria a ameaça e sua primeira avaliação na mesma transação. {@code origem}: {@code MANUAL} pela interface,
     * {@code AGENTE_IA} pelo MCP, com o {@code tokenAcessoId} usado pelo agente ({@code null} pela interface).
     */
    @Transactional
    public AmeacaResponse criar(UUID usuarioId, OrigemAvaliacao origem, UUID tokenAcessoId, NovaAmeacaRequest request) {
        Ameaca ameaca = ameacaRepository.save(new Ameaca(
                usuarioId,
                limpar(request.titulo()),
                limpar(request.descricao()),
                limpar(request.sistemaReferencia()),
                buscarDominios(request.dominios())));
        Avaliacao avaliacao =
                avaliacaoService.registrar(ameaca.getId(), usuarioId, origem, tokenAcessoId, request.avaliacao());
        return paraResposta(ameaca, avaliacaoService.paraResposta(avaliacao));
    }

    public AmeacaResponse buscar(UUID usuarioId, UUID id) {
        return paraResposta(buscarDoUsuario(usuarioId, id));
    }

    /** Edita a identificação. Classificações e notas não mudam aqui: alterá-las é registrar uma reavaliação. */
    @Transactional
    public AmeacaResponse editar(UUID usuarioId, UUID id, EditarAmeacaRequest request) {
        Ameaca ameaca = buscarAtiva(usuarioId, id);
        ameaca.editar(
                limpar(request.titulo()),
                limpar(request.descricao()),
                limpar(request.sistemaReferencia()),
                buscarDominios(request.dominios()));
        return paraResposta(ameaca);
    }

    /** Registra uma nova avaliação manual; as anteriores permanecem inalteradas no histórico. */
    @Transactional
    public AvaliacaoResponse reavaliar(UUID usuarioId, UUID id, NovaAvaliacaoRequest request) {
        Ameaca ameaca = buscarAtiva(usuarioId, id);
        return avaliacaoService.paraResposta(
                avaliacaoService.registrar(ameaca.getId(), usuarioId, OrigemAvaliacao.MANUAL, null, request));
    }

    @Transactional
    public AmeacaResponse arquivar(UUID usuarioId, UUID id) {
        Ameaca ameaca = buscarDoUsuario(usuarioId, id);
        ameaca.arquivar();
        return paraResposta(ameaca);
    }

    @Transactional
    public AmeacaResponse restaurar(UUID usuarioId, UUID id) {
        Ameaca ameaca = buscarDoUsuario(usuarioId, id);
        ameaca.restaurar();
        return paraResposta(ameaca);
    }

    /** Exclusão definitiva, com todas as avaliações. Só para ameaças já arquivadas (evita exclusão acidental). */
    @Transactional
    public void excluir(UUID usuarioId, UUID id) {
        Ameaca ameaca = buscarDoUsuario(usuarioId, id);
        if (!ameaca.isArquivada()) {
            throw new ConflitoException("Arquive a ameaça antes de excluí-la definitivamente.");
        }
        ameacaRepository.delete(ameaca);
    }

    private Ameaca buscarDoUsuario(UUID usuarioId, UUID id) {
        return ameacaRepository
                .findByIdAndProprietarioId(id, usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Ameaça não encontrada."));
    }

    private Ameaca buscarAtiva(UUID usuarioId, UUID id) {
        Ameaca ameaca = buscarDoUsuario(usuarioId, id);
        if (ameaca.isArquivada()) {
            throw new ConflitoException("Ameaça arquivada: restaure-a antes de alterá-la.");
        }
        return ameaca;
    }

    private AmeacaResponse paraResposta(Ameaca ameaca) {
        return paraResposta(ameaca, avaliacaoService.buscarAtual(ameaca.getId()).orElse(null));
    }

    private List<Dominio> buscarDominios(List<String> codigos) {
        Set<String> solicitados = new LinkedHashSet<>(Objects.requireNonNullElse(codigos, List.of()));
        if (solicitados.isEmpty()) {
            return List.of();
        }
        List<Dominio> dominios = dominioRepository.findByCodigoInAndAtivoTrue(solicitados);
        dominios.forEach(d -> solicitados.remove(d.getCodigo()));
        if (!solicitados.isEmpty()) {
            throw new RequisicaoInvalidaException("Domínio desconhecido: %s. Aceitos: %s."
                    .formatted(
                            String.join(", ", solicitados),
                            dominioRepository.findByAtivoTrueOrderByOrdemExibicao().stream()
                                    .map(Dominio::getCodigo)
                                    .collect(Collectors.joining(", "))));
        }
        return dominios;
    }

    private static AmeacaResponse paraResposta(Ameaca ameaca, AvaliacaoResponse avaliacaoAtual) {
        return new AmeacaResponse(
                ameaca.getId(),
                ameaca.getTitulo(),
                ameaca.getDescricao(),
                ameaca.getSistemaReferencia(),
                ameaca.getDominios().stream()
                        .sorted(Comparator.comparingInt(Dominio::getOrdemExibicao))
                        .map(Dominio::getCodigo)
                        .toList(),
                ameaca.getCriadoEm(),
                ameaca.getAtualizadoEm(),
                ameaca.getArquivadoEm(),
                avaliacaoAtual);
    }
}
