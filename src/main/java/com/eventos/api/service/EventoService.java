package com.eventos.api.service;

import com.eventos.api.dto.EventoRequest;
import com.eventos.api.dto.EventoResponse;
import com.eventos.api.exception.AcessoNegadoException;
import com.eventos.api.exception.RecursoNaoEncontradoException;
import com.eventos.api.exception.RegraDeNegocioException;
import com.eventos.api.model.Categoria;
import com.eventos.api.model.Evento;
import com.eventos.api.model.StatusEvento;
import com.eventos.api.model.StatusInscricao;
import com.eventos.api.model.Usuario;
import com.eventos.api.repository.EventoRepository;
import com.eventos.api.repository.InscricaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EventoService {

    private final EventoRepository repository;
    private final CategoriaService categoriaService;
    private final UsuarioService usuarioService;
    private final InscricaoRepository inscricaoRepository;
    private final UsuarioAutenticadoService usuarioAutenticadoService;

    @Transactional
    public EventoResponse criar(EventoRequest req) {
        Usuario atual = usuarioAutenticadoService.getUsuarioAtual();
        if (!usuarioAutenticadoService.isAdmin(atual) && !atual.getId().equals(req.organizadorId())) {
            throw new AcessoNegadoException("Um organizador só pode criar eventos vinculados ao seu próprio usuário.");
        }

        validarData(req.dataEvento());
        Categoria categoria = categoriaService.buscarEntidade(req.categoriaId());
        Usuario organizador = validarOrganizador(req.organizadorId());

        Evento evento = new Evento();
        preencher(evento, req, categoria, organizador);
        evento.setStatus(StatusEvento.ATIVO);
        return paraResponse(repository.save(evento));
    }

    @Transactional(readOnly = true)
    public List<EventoResponse> listar(StatusEvento status, Long categoriaId) {
        List<Evento> eventos;
        if (status != null && categoriaId != null) {
            eventos = repository.findByStatusAndCategoriaId(status, categoriaId);
        } else if (status != null) {
            eventos = repository.findByStatus(status);
        } else if (categoriaId != null) {
            eventos = repository.findByCategoriaId(categoriaId);
        } else {
            eventos = repository.findAll();
        }
        return eventos.stream().map(this::paraResponse).toList();
    }

    @Transactional(readOnly = true)
    public EventoResponse buscarPorId(Long id) {
        return paraResponse(buscarEntidade(id));
    }

    @Transactional
    public EventoResponse atualizar(Long id, EventoRequest req) {
        Evento evento = buscarEntidade(id);
        usuarioAutenticadoService.exigirOrganizadorDoEventoOuAdmin(
                evento, "Você só pode atualizar eventos organizados por você."
        );
        Usuario atual = usuarioAutenticadoService.getUsuarioAtual();
        if (!usuarioAutenticadoService.isAdmin(atual) && !atual.getId().equals(req.organizadorId())) {
            throw new AcessoNegadoException("Você não pode transferir a organização do evento para outro usuário.");
        }

        validarData(req.dataEvento());
        long ativas = inscricaoRepository.countByEventoIdAndStatus(id, StatusInscricao.ATIVA);
        if (req.capacidade() < ativas) {
            throw new RegraDeNegocioException("A capacidade não pode ser menor que o total de inscritos ativos (" + ativas + ").");
        }

        Categoria categoria = categoriaService.buscarEntidade(req.categoriaId());
        Usuario organizador = validarOrganizador(req.organizadorId());
        preencher(evento, req, categoria, organizador);
        return paraResponse(repository.save(evento));
    }

    @Transactional
    public EventoResponse cancelar(Long id) {
        Evento evento = buscarEntidade(id);
        usuarioAutenticadoService.exigirOrganizadorDoEventoOuAdmin(
                evento, "Você só pode cancelar eventos organizados por você."
        );
        if (evento.getStatus() == StatusEvento.CANCELADO) {
            throw new RegraDeNegocioException("Este evento já está cancelado.");
        }
        evento.setStatus(StatusEvento.CANCELADO);
        return paraResponse(repository.save(evento));
    }

    @Transactional
    public void excluir(Long id) {
        Evento evento = buscarEntidade(id);
        if (!inscricaoRepository.findByEventoId(id).isEmpty()) {
            throw new RegraDeNegocioException("Evento possui inscrições e não pode ser excluído. Cancele o evento em vez de excluir.");
        }
        repository.delete(evento);
    }

    @Transactional(readOnly = true)
    public Evento buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Evento não encontrado."));
    }

    private void preencher(Evento evento, EventoRequest req, Categoria categoria, Usuario organizador) {
        evento.setTitulo(req.titulo());
        evento.setDescricao(req.descricao());
        evento.setDataEvento(req.dataEvento());
        evento.setLocal(req.local());
        evento.setCargaHoraria(req.cargaHoraria());
        evento.setCapacidade(req.capacidade());
        evento.setCategoria(categoria);
        evento.setOrganizador(organizador);
    }

    private void validarData(LocalDate dataEvento) {
        if (dataEvento.isBefore(LocalDate.now())) {
            throw new RegraDeNegocioException("A data do evento não pode ser uma data passada.");
        }
    }

    private Usuario validarOrganizador(Long organizadorId) {
        Usuario organizador = usuarioService.buscarEntidade(organizadorId);
        if (!organizador.isAtivo()) {
            throw new RegraDeNegocioException("Usuário inativo não pode ser organizador de eventos.");
        }
        return organizador;
    }

    private EventoResponse paraResponse(Evento evento) {
        long ativas = inscricaoRepository.countByEventoIdAndStatus(evento.getId(), StatusInscricao.ATIVA);
        return EventoResponse.from(evento, ativas);
    }
}