package com.sgca.service;

import static com.sgca.utils.TextoUtils.limpar;

import com.sgca.exception.RecursoNaoEncontradoException;
import com.sgca.exception.RequisicaoInvalidaException;
import com.sgca.model.dto.AmeacaResponse;
import com.sgca.model.dto.AmeacaResumoDto;
import com.sgca.model.dto.AvaliacaoResponse;
import com.sgca.model.dto.NovaAmeacaRequest;
import com.sgca.model.entity.Ameaca;
import com.sgca.model.entity.Avaliacao;
import com.sgca.model.entity.Dominio;
import com.sgca.model.enums.OrigemAvaliacao;
import com.sgca.repository.AmeacaRepository;
import com.sgca.repository.DominioRepository;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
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
    private final AvaliacaoService avaliacaoService;

    public List<AmeacaResumoDto> listar(UUID usuarioId) {
        return ameacaRepository.findByProprietarioIdAndArquivadoEmIsNullOrderByCriadoEmDesc(usuarioId).stream()
                .map(a -> new AmeacaResumoDto(a.getId(), a.getTitulo(), a.getSistemaReferencia(), a.getCriadoEm()))
                .toList();
    }

    /** Cria a ameaça e sua primeira avaliação manual na mesma transação. */
    @Transactional
    public AmeacaResponse criar(UUID usuarioId, NovaAmeacaRequest request) {
        Ameaca ameaca = ameacaRepository.save(new Ameaca(
                usuarioId,
                limpar(request.titulo()),
                limpar(request.descricao()),
                limpar(request.sistemaReferencia()),
                buscarDominios(request.dominios())));
        Avaliacao avaliacao =
                avaliacaoService.registrar(ameaca.getId(), usuarioId, OrigemAvaliacao.MANUAL, request.avaliacao());
        return paraResposta(ameaca, avaliacaoService.paraResposta(avaliacao));
    }

    public AmeacaResponse buscar(UUID usuarioId, UUID id) {
        Ameaca ameaca = ameacaRepository
                .findByIdAndProprietarioId(id, usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Ameaça não encontrada."));
        return paraResposta(ameaca, avaliacaoService.buscarAtual(id).orElse(null));
    }

    private List<Dominio> buscarDominios(List<String> codigos) {
        Set<String> solicitados = new LinkedHashSet<>(Objects.requireNonNullElse(codigos, List.of()));
        if (solicitados.isEmpty()) {
            return List.of();
        }
        List<Dominio> dominios = dominioRepository.findByCodigoInAndAtivoTrue(solicitados);
        dominios.forEach(d -> solicitados.remove(d.getCodigo()));
        if (!solicitados.isEmpty()) {
            throw new RequisicaoInvalidaException("Domínio desconhecido: " + String.join(", ", solicitados));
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
                avaliacaoAtual);
    }
}
