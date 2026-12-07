package br.com.hospital.exception;

/**
 * O profissional nao pode realizar a modalidade pedida: especialista de outra area,
 * consulta de rotina sem clinico geral ou procedimento cirurgico sem cirurgiao.
 */
public class ProfissionalIncompativelException extends RegraNegocioException {
    public ProfissionalIncompativelException(String mensagem) {
        super(mensagem);
    }
}
