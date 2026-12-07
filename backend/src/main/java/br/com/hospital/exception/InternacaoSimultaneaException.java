package br.com.hospital.exception;

/** O paciente ja tem uma internacao em andamento. */
public class InternacaoSimultaneaException extends RegraNegocioException {
    public InternacaoSimultaneaException(String mensagem) {
        super(mensagem);
    }
}
