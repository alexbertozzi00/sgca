package com.sgca.service;

import com.sgca.exception.RecursoNaoEncontradoException;
import com.sgca.model.dto.AtributoDto;
import com.sgca.model.dto.ItemCatalogoDto;
import com.sgca.model.dto.MetodologiaResponse;
import com.sgca.model.dto.NivelAmeacaDto;
import com.sgca.model.entity.OpcaoMetodologia;
import com.sgca.model.entity.VersaoMetodologia;
import com.sgca.model.enums.CategoriaOpcao;
import com.sgca.model.enums.StatusMetodologia;
import com.sgca.model.enums.TipoClassificacao;
import com.sgca.repository.AtributoRepository;
import com.sgca.repository.DominioRepository;
import com.sgca.repository.NivelAmeacaRepository;
import com.sgca.repository.OpcaoMetodologiaRepository;
import com.sgca.repository.VersaoMetodologiaRepository;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class MetodologiaService {

    private final VersaoMetodologiaRepository versaoRepository;
    private final NivelAmeacaRepository nivelAmeacaRepository;
    private final AtributoRepository atributoRepository;
    private final OpcaoMetodologiaRepository opcaoRepository;
    private final DominioRepository dominioRepository;

    public MetodologiaService(
            VersaoMetodologiaRepository versaoRepository,
            NivelAmeacaRepository nivelAmeacaRepository,
            AtributoRepository atributoRepository,
            OpcaoMetodologiaRepository opcaoRepository,
            DominioRepository dominioRepository) {
        this.versaoRepository = versaoRepository;
        this.nivelAmeacaRepository = nivelAmeacaRepository;
        this.atributoRepository = atributoRepository;
        this.opcaoRepository = opcaoRepository;
        this.dominioRepository = dominioRepository;
    }

    public MetodologiaResponse buscarAtual() {
        return versaoRepository
                .findByStatus(StatusMetodologia.ATIVA)
                .map(this::montarResposta)
                .orElseThrow(() -> new IllegalStateException("Nenhuma metodologia ativa cadastrada."));
    }

    public MetodologiaResponse buscarPorVersao(String versao) {
        return versaoRepository
                .findByVersao(versao)
                .map(this::montarResposta)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Metodologia não encontrada."));
    }

    private MetodologiaResponse montarResposta(VersaoMetodologia versao) {
        Map<CategoriaOpcao, List<ItemCatalogoDto>> opcoesPorCategoria =
                opcaoRepository.findByVersaoMetodologiaIdOrderByCategoriaAscOrdemExibicaoAsc(versao.getId()).stream()
                        .collect(Collectors.groupingBy(
                                OpcaoMetodologia::getCategoria,
                                Collectors.mapping(
                                        o -> new ItemCatalogoDto(o.getCodigo(), o.getNome()), Collectors.toList())));

        return new MetodologiaResponse(
                versao.getVersao(),
                versao.getStatus(),
                versao.getReferenciaEspecificacao(),
                nivelAmeacaRepository.findByVersaoMetodologiaIdOrderByOrdem(versao.getId()).stream()
                        .map(n -> new NivelAmeacaDto(
                                n.getCodigo(), n.getOrdem(), n.getNome(), n.getDescricao(), n.getCor()))
                        .toList(),
                atributoRepository.findByVersaoMetodologiaIdOrderByOrdemExibicao(versao.getId()).stream()
                        .map(a -> new AtributoDto(
                                a.getCodigo(),
                                a.getNome(),
                                a.getDescricao(),
                                a.getOrdemExibicao(),
                                a.getNotaMinima(),
                                a.getNotaMaxima()))
                        .toList(),
                Arrays.stream(TipoClassificacao.values())
                        .map(t -> new ItemCatalogoDto(t.name(), t.getRotulo()))
                        .toList(),
                dominioRepository.findByAtivoTrueOrderByOrdemExibicao().stream()
                        .map(d -> new ItemCatalogoDto(d.getCodigo(), d.getNome()))
                        .toList(),
                opcoesPorCategoria.getOrDefault(CategoriaOpcao.CONTENCAO, List.of()),
                opcoesPorCategoria.getOrDefault(CategoriaOpcao.COMPORTAMENTO, List.of()),
                opcoesPorCategoria.getOrDefault(CategoriaOpcao.ESTADO_AMEACA, List.of()));
    }
}
