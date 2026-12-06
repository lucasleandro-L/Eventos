package com.eventos.api.service;

import com.eventos.api.dto.InscricaoRequest;
import com.eventos.api.dto.InscricaoResponse;
import com.eventos.api.exception.AcessoNegadoException;
import com.eventos.api.exception.ConflitoException;
import com.eventos.api.exception.RecursoNaoEncontradoException;
import com.eventos.api.exception.RegraDeNegocioException;
import com.eventos.api.model.Evento;
import com.eventos.api.model.Inscricao;
import com.eventos.api.model.StatusEvento;
import com.eventos.api.model.StatusInscricao;
import com.eventos.api.model.Usuario;
import com.eventos.api.repository.InscricaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class InscricaoService {

    private final InscricaoRepository repository;
    private final EventoService eventoService;
    private final UsuarioService usuarioService;
    private final UsuarioAutenticadoService usuarioAutenticadoService;

    @Transactional
    public InscricaoResponse criar(Long eventoId, InscricaoRequest req) {
        Usuario atual = usuarioAutenticadoService.getUsuarioAtual();
        if (!atual.getId().equals(req.usuarioId())) {
            throw new AcessoNegadoException("Você só pode realizar inscrições para o seu próprio usuário.");
        }

        Evento evento = eventoService.buscarEntidade(eventoId);
        Usuario usuario = usuarioService.buscarEntidade(req.usuarioId());

        if (!usuario.isAtivo()) {
            throw new RegraDeNegocioException("Usuário inativo não pode se inscrever em eventos.");
        }

        if (evento.getStatus() != StatusEvento.ATIVO) {
            throw new RegraDeNegocioException("Não é possível se inscrever em um evento que não está ativo.");
        }

        Optional<Inscricao> existente = repository.findByUsuarioIdAndEventoId(usuario.getId(), eventoId);
        if (existente.isPresent()) {
            Inscricao inscricaoExistente = existente.get();
            if (inscricaoExistente.getStatus() == StatusInscricao.ATIVA) {
                throw new ConflitoException("Este usuário já está inscrito neste evento.");
            }
            long ativas = repository.countByEventoIdAndStatus(eventoId, StatusInscricao.ATIVA);
            if (ativas >= evento.getCapacidade()) {
                throw new ConflitoException("Este evento já atingiu a capacidade máxima de inscritos.");
            }
            inscricaoExistente.setStatus(StatusInscricao.ATIVA);
            inscricaoExistente.setPresente(false);
            return InscricaoResponse.from(repository.save(inscricaoExistente));
        }

        long ativas = repository.countByEventoIdAndStatus(eventoId, StatusInscricao.ATIVA);
        if (ativas >= evento.getCapacidade()) {
            throw new ConflitoException("Este evento já atingiu a capacidade máxima de inscritos.");
        }

        Inscricao inscricao = new Inscricao();
        inscricao.setEvento(evento);
        inscricao.setUsuario(usuario);
        return InscricaoResponse.from(repository.save(inscricao));
    }

    @Transactional(readOnly = true)
    public List<InscricaoResponse> listarPorEvento(Long eventoId) {
        Evento evento = eventoService.buscarEntidade(eventoId);
        usuarioAutenticadoService.exigirOrganizadorDoEventoOuAdmin(
                evento, "Você só pode listar inscrições de eventos organizados por você."
        );
        return repository.findByEventoId(eventoId).stream().map(InscricaoResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<InscricaoResponse> listarPorUsuario(Long usuarioId) {
        usuarioAutenticadoService.exigirProprioUsuarioOuAdmin(
                usuarioId, "Você só pode consultar suas próprias inscrições."
        );
        usuarioService.buscarEntidade(usuarioId);
        return repository.findByUsuarioId(usuarioId).stream().map(InscricaoResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public InscricaoResponse buscarPorId(Long id) {
        Inscricao inscricao = buscarEntidade(id);
        usuarioAutenticadoService.exigirAcessoAInscricao(inscricao);
        return InscricaoResponse.from(inscricao);
    }

    @Transactional
    public InscricaoResponse cancelar(Long id) {
        Inscricao inscricao = buscarEntidade(id);
        usuarioAutenticadoService.exigirProprioUsuarioOuAdmin(
                inscricao.getUsuario().getId(),
                "Você só pode cancelar suas próprias inscrições."
        );
        if (inscricao.getStatus() == StatusInscricao.CANCELADA) {
            throw new RegraDeNegocioException("Esta inscrição já está cancelada.");
        }
        inscricao.setStatus(StatusInscricao.CANCELADA);
        return InscricaoResponse.from(repository.save(inscricao));
    }

    @Transactional
    public InscricaoResponse registrarPresenca(Long id, boolean presente) {
        Inscricao inscricao = buscarEntidade(id);
        usuarioAutenticadoService.exigirOrganizadorDoEventoOuAdmin(
                inscricao.getEvento(),
                "Você só pode registrar presença em eventos organizados por você."
        );
        if (inscricao.getStatus() != StatusInscricao.ATIVA) {
            throw new RegraDeNegocioException("Não é possível registrar presença em uma inscrição cancelada.");
        }
        inscricao.setPresente(presente);
        return InscricaoResponse.from(repository.save(inscricao));
    }

    @Transactional(readOnly = true)
    public Inscricao buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Inscrição não encontrada."));
    }
}