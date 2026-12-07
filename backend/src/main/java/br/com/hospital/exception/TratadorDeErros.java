package br.com.hospital.exception;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Converte as excecoes em respostas JSON no formato {"timestamp", "status", "tipo", "erro"}.
 * As excecoes de negocio (RegraNegocioException e subclasses, como AtendimentoIndisponivelException
 * ou QuartoSemVagasException) viram 422 e o campo "tipo" informa qual regra foi violada.
 */
@RestControllerAdvice
public class TratadorDeErros {

    private static final Logger LOG = LoggerFactory.getLogger(TratadorDeErros.class);

    @ExceptionHandler(NaoEncontradoException.class)
    public ResponseEntity<Map<String, Object>> naoEncontrado(NaoEncontradoException e) {
        return resposta(HttpStatus.NOT_FOUND, e, e.getMessage());
    }

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<Map<String, Object>> regraNegocio(RegraNegocioException e) {
        return resposta(HttpStatus.UNPROCESSABLE_ENTITY, e, e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validacao(MethodArgumentNotValidException e) {
        StringBuilder msg = new StringBuilder();
        e.getBindingResult().getFieldErrors().forEach(erro ->
                msg.append(erro.getField()).append(": ").append(erro.getDefaultMessage()).append("; "));
        return resposta(HttpStatus.BAD_REQUEST, e, msg.toString());
    }

    // JSON malformado ou valor de enum invalido (ex: situacao "QUALQUER")
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Map<String, Object>> requisicaoInvalida(Exception e) {
        return resposta(HttpStatus.BAD_REQUEST, e,
                "Requisição inválida: verifique o formato dos dados e os valores permitidos.");
    }

    // restricao do banco violada (ex: registro unico gravado ao mesmo tempo por duas requisicoes)
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> conflitoNoBanco(DataIntegrityViolationException e) {
        LOG.warn("Restrição do banco violada: {}", e.getMostSpecificCause().getMessage());
        return resposta(HttpStatus.CONFLICT, e,
                "A operação conflita com dados já gravados (registro duplicado ou em uso).");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, Object>> parametroAusente(MissingServletRequestParameterException e) {
        return resposta(HttpStatus.BAD_REQUEST, e, "Informe o parâmetro '" + e.getParameterName() + "'.");
    }

    /**
     * Ultimo recurso. Erros do proprio Spring (rota inexistente, metodo nao permitido...) mantem o
     * status deles; qualquer outro erro inesperado vira 500 sem expor detalhes internos ao cliente.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> inesperado(Exception e) {
        if (e instanceof ErrorResponse erroSpring) {
            return resposta(erroSpring.getStatusCode(), e, erroSpring.getBody().getDetail());
        }
        LOG.error("Erro inesperado", e);
        return resposta(HttpStatus.INTERNAL_SERVER_ERROR, e, "Erro interno. Tente novamente mais tarde.");
    }

    private ResponseEntity<Map<String, Object>> resposta(HttpStatusCode status, Exception e, String mensagem) {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("timestamp", LocalDateTime.now().toString());
        corpo.put("status", status.value());
        // em erro interno o nome da classe nao e exposto
        corpo.put("tipo", status.is5xxServerError() ? "ErroInterno" : e.getClass().getSimpleName());
        corpo.put("erro", mensagem);
        return ResponseEntity.status(status).body(corpo);
    }
}
