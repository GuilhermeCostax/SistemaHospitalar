package br.com.hospital.dto;

import java.time.LocalDate;

import br.com.hospital.exception.RegraNegocioException;
import br.com.hospital.model.Atendimento;
import br.com.hospital.pesquisa.Criterio;
import br.com.hospital.pesquisa.CriteriosAtendimento;

/**
 * Filtros opcionais recebidos pela query string (?pacienteId=&profissionalId=&situacao=&modalidade=&de=&ate=).
 * Cada filtro informado vira um Criterio; os que nao vierem simplesmente nao filtram.
 */
public record FiltroAtendimento(
        Long pacienteId,
        Long profissionalId,
        String situacao,
        String modalidade,
        LocalDate de,
        LocalDate ate) {

    public static FiltroAtendimento vazio() {
        return new FiltroAtendimento(null, null, null, null, null, null);
    }

    public FiltroAtendimento comPaciente(Long id) {
        return new FiltroAtendimento(id, profissionalId, situacao, modalidade, de, ate);
    }

    public Criterio<Atendimento> criterio() {
        if (de != null && ate != null && ate.isBefore(de)) {
            throw new RegraNegocioException("A data final do período não pode ser anterior à inicial.");
        }
        return Criterio.<Atendimento, Long>seInformado(pacienteId, CriteriosAtendimento::doPaciente)
                .e(Criterio.seInformado(profissionalId, CriteriosAtendimento::doProfissional))
                .e(Criterio.seInformado(semBranco(situacao), CriteriosAtendimento::comSituacao))
                .e(Criterio.seInformado(semBranco(modalidade), CriteriosAtendimento::daModalidade))
                .e(CriteriosAtendimento.noPeriodo(de, ate));
    }

    private static String semBranco(String texto) {
        return texto == null || texto.isBlank() ? null : texto;
    }
}
