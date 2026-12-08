package com.sgca.service;

import com.sgca.exception.RecursoNaoEncontradoException;
import com.sgca.model.dto.AncoraAtributoDto;
import com.sgca.model.dto.AtributoDto;
import com.sgca.model.dto.ItemCatalogoDto;
import com.sgca.model.dto.MetodologiaResponse;
import com.sgca.model.dto.MetodologiaResumoDto;
import com.sgca.model.dto.NivelAmeacaDto;
import com.sgca.model.entity.AncoraAtributo;
import com.sgca.model.entity.Atributo;
import com.sgca.model.entity.Metodologia;
import com.sgca.model.entity.OpcaoMetodologia;
import com.sgca.model.entity.VersaoMetodologia;
import com.sgca.model.enums.CategoriaOpcao;
import com.sgca.model.enums.StatusMetodologia;
import com.sgca.model.enums.TipoClassificacao;
import com.sgca.repository.AncoraAtributoRepository;
import com.sgca.repository.AtributoRepository;
import com.sgca.repository.DominioRepository;
import com.sgca.repository.MetodologiaRepository;
import com.sgca.repository.NivelAmeacaRepository;
import com.sgca.repository.OpcaoMetodologiaRepository;
import com.sgca.repository.VersaoMetodologiaRepository;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class MetodologiaService {

    private final MetodologiaRepository metodologiaRepository;
    private final VersaoMetodologiaRepository versaoRepository;
    private final NivelAmeacaRepository nivelAmeacaRepository;
    private final AtributoRepository atributoRepository;
    private final AncoraAtributoRepository ancoraRepository;
    private final OpcaoMetodologiaRepository opcaoRepository;
    private final DominioRepository dominioRepository;

    /** Metodologias com versão vigente, disponíveis para novas avaliações. */
    public List<MetodologiaResumoDto> listarDisponiveis() {
        Map<UUID, VersaoMetodologia> versoesAtivas = versaoRepository.findByStatus(StatusMetodologia.ATIVA).stream()
                .collect(Collectors.toMap(VersaoMetodologia::getMetodologiaId, Function.identity()));
        return metodologiaRepository.findAllByOrderByNome().stream()
                .filter(m -> versoesAtivas.containsKey(m.getId()))
                .map(m -> new MetodologiaResumoDto(
                        m.getCodigo(),
                        m.getNome(),
                        m.getDescricao(),
                        versoesAtivas.get(m.getId()).getVersao()))
                .toList();
    }

    public MetodologiaResponse buscarVersaoAtual(String codigo) {
        Metodologia metodologia = buscarMetodologia(codigo);
        return versaoRepository
                .findByMetodologiaIdAndStatus(metodologia.getId(), StatusMetodologia.ATIVA)
                .map(versao -> montarResposta(metodologia, versao))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Metodologia sem versão vigente."));
    }

    public MetodologiaResponse buscarVersao(String codigo, String versao) {
        Metodologia metodologia = buscarMetodologia(codigo);
        return versaoRepository
                .findByMetodologiaIdAndVersao(metodologia.getId(), versao)
                .map(v -> montarResposta(metodologia, v))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Versão de metodologia não encontrada."));
    }

    private Metodologia buscarMetodologia(String codigo) {
        return metodologiaRepository
                .findByCodigo(codigo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Metodologia não encontrada."));
    }

    private MetodologiaResponse montarResposta(Metodologia metodologia, VersaoMetodologia versao) {
        Map<CategoriaOpcao, List<ItemCatalogoDto>> opcoesPorCategoria =
                opcaoRepository.findByVersaoMetodologiaIdOrderByCategoriaAscOrdemExibicaoAsc(versao.getId()).stream()
                        .collect(Collectors.groupingBy(
                                OpcaoMetodologia::getCategoria,
                                Collectors.mapping(
                                        o -> new ItemCatalogoDto(o.getCodigo(), o.getNome()), Collectors.toList())));
        List<Atributo> atributos = atributoRepository.findByVersaoMetodologiaIdOrderByOrdemExibicao(versao.getId());
        Map<UUID, List<AncoraAtributoDto>> ancorasPorAtributo =
                ancoraRepository
                        .findByAtributoIdInOrderByNota(
                                atributos.stream().map(Atributo::getId).toList())
                        .stream()
                        .collect(Collectors.groupingBy(
                                AncoraAtributo::getAtributoId,
                                Collectors.mapping(
                                        a -> new AncoraAtributoDto(a.getNota(), a.getDescricao(), a.getExemplo()),
                                        Collectors.toList())));

        return new MetodologiaResponse(
                metodologia.getCodigo(),
                metodologia.getNome(),
                metodologia.getDescricao(),
                versao.getVersao(),
                versao.getStatus(),
                versao.getReferenciaEspecificacao(),
                nivelAmeacaRepository.findByVersaoMetodologiaIdOrderByOrdem(versao.getId()).stream()
                        .map(n -> new NivelAmeacaDto(
                                n.getCodigo(), n.getOrdem(), n.getNome(), n.getDescricao(), n.getCor()))
                        .toList(),
                atributos.stream()
                        .map(a -> new AtributoDto(
                                a.getCodigo(),
                                a.getNome(),
                                a.getDescricao(),
                                a.getOrdemExibicao(),
                                a.getNotaMinima(),
                                a.getNotaMaxima(),
                                ancorasPorAtributo.getOrDefault(a.getId(), List.of())))
                        .toList(),
                Arrays.stream(TipoClassificacao.values())
                        .map(t -> new ItemCatalogoDto(t.name(), t.getRotulo()))
                        .toList(),
                dominioRepository.findByAtivoTrueOrderByOrdemExibicao().stream()
                        .map(d -> new ItemCatalogoDto(d.getCodigo(), d.getNome()))
                        .toList(),
                opcoesPorCategoria.getOrDefault(CategoriaOpcao.CONTENCAO, List.of()),
                opcoesPorCategoria.getOrDefault(CategoriaOpcao.COMPORTAMENTO, List.of()),
                opcoesPorCategoria.getOrDefault(CategoriaOpcao.ESTADO_AMEACA, List.of()),
                opcoesPorCategoria.getOrDefault(CategoriaOpcao.NATUREZA, List.of()),
                opcoesPorCategoria.getOrDefault(CategoriaOpcao.PROBABILIDADE, List.of()));
    }
}
