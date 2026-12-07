package br.com.hospital.service;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import br.com.hospital.model.Atendimento;
import br.com.hospital.model.Entidade;
import br.com.hospital.model.ProcedimentoCirurgico;

/**
 * Regra que decide se dois atendimentos com periodos sobrepostos podem coexistir.
 * Devolve a mensagem do conflito, ou vazio quando nao ha conflito.
 *
 * Por ser uma interface funcional, cada regra e escrita como lambda e a agenda
 * aplica todas da mesma forma; uma regra nova e so mais um item na lista.
 */
@FunctionalInterface
public interface RegraConflito {

    Optional<String> verificar(Atendimento novo, Atendimento existente);

    /** Um profissional nao pode ter dois atendimentos no mesmo periodo. */
    static RegraConflito mesmoProfissional() {
        return quandoCompartilham(Atendimento::profissionalResponsavel, (novo, existente) ->
                "O profissional " + existente.profissionalResponsavel().getNome()
                        + " já possui um atendimento em " + existente.descreverPeriodo() + ".");
    }

    /** Um paciente nao pode estar em dois atendimentos ao mesmo tempo. */
    static RegraConflito mesmoPaciente() {
        return quandoCompartilham(Atendimento::getPaciente, (novo, existente) ->
                "O paciente " + existente.getPaciente().getNome()
                        + " já possui um atendimento em " + existente.descreverPeriodo() + ".");
    }

    /** Uma sala cirurgica nao pode receber dois procedimentos no mesmo periodo. */
    static RegraConflito mesmaSalaCirurgica() {
        Function<Atendimento, Entidade> sala = a -> a instanceof ProcedimentoCirurgico p ? p.getSala() : null;
        return quandoCompartilham(sala, (novo, existente) ->
                "A sala cirúrgica " + ((ProcedimentoCirurgico) existente).getSala().getNumero()
                        + " já está reservada em " + existente.descreverPeriodo() + ".");
    }

    /**
     * Monta uma regra que acusa conflito quando os dois atendimentos usam o mesmo
     * recurso (mesmo id), extraido pela funcao {@code recurso}.
     */
    static RegraConflito quandoCompartilham(Function<Atendimento, ? extends Entidade> recurso,
                                            MensagemConflito mensagem) {
        return (novo, existente) -> {
            Entidade deNovo = recurso.apply(novo);
            Entidade deExistente = recurso.apply(existente);
            boolean mesmoRecurso = deNovo != null && deExistente != null
                    && Objects.equals(deNovo.getId(), deExistente.getId());
            return mesmoRecurso ? Optional.of(mensagem.montar(novo, existente)) : Optional.empty();
        };
    }

    /** Monta o texto explicando o conflito entre os dois atendimentos. */
    @FunctionalInterface
    interface MensagemConflito {
        String montar(Atendimento novo, Atendimento existente);
    }
}
