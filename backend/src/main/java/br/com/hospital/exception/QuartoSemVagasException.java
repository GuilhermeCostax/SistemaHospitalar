package br.com.hospital.exception;

/** O quarto ja esta com todos os leitos ocupados. */
public class QuartoSemVagasException extends RegraNegocioException {
    public QuartoSemVagasException(String mensagem) {
        super(mensagem);
    }
}
