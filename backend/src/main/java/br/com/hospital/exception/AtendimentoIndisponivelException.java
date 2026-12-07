package br.com.hospital.exception;

/**
 * O horario pedido nao esta livre: o profissional ou o paciente ja tem outro
 * atendimento no periodo, ou a sala cirurgica ja esta reservada.
 */
public class AtendimentoIndisponivelException extends RegraNegocioException {
    public AtendimentoIndisponivelException(String mensagem) {
        super(mensagem);
    }
}
