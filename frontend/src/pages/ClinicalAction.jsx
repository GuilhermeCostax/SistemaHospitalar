import "../styles/pages/ClinicalAction.css";
import { useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { api, code, tiposQuarto, today, useLoad } from "../api";
import { DetailGrid, Field, FormActions, LoadState, Notice, PageHeader, Panel, useForm } from "../components/UI";
import NotFound from "./NotFound";

const titles = {
  remarcar: "Remarcar consulta",
  cancelar: "Cancelar consulta",
  finalizar: "Finalizar atendimento",
  alta: "Registrar alta",
  "trocar-quarto": "Trocar quarto",
};

export default function ClinicalAction({ type, action }) {
  const { id } = useParams();
  const { data, loading, error, reload } = useLoad(
    () =>
      Promise.all([
        api.get(`/${type}/${id}`),
        action === "trocar-quarto" ? api.get("/quartos/disponiveis") : Promise.resolve([]),
      ]),
    [type, id, action],
  );
  const back = `/${type}/${id}`;
  if (error?.status === 404) return <NotFound />;
  return (
    <>
      <PageHeader title={titles[action]} description="A operação é registrada no banco do sistema hospitalar." back={back} />
      <LoadState loading={loading} error={error} onRetry={reload} />
      {data && <Acao type={type} action={action} registro={data[0]} quartos={data[1]} back={back} />}
    </>
  );
}

function Acao({ type, action, registro: r, quartos, back }) {
  const navigate = useNavigate();
  const form = useForm({
    data: action === "remarcar" ? r.data : today(),
    hora: r.hora?.slice(0, 5),
    observacoes: r.observacoes,
  });
  const [erro, setErro] = useState(null);
  const [busy, setBusy] = useState(false);
  const v = form.values;

  async function executar() {
    const consulta = `/consultas/${r.id}`;
    switch (action) {
      case "remarcar": {
        // a API cria a nova consulta e marca a original como remarcada
        const nova = await api.post(`${consulta}/remarcar`, { data: v.data, hora: v.hora });
        return `/consultas/${nova.id}`;
      }
      case "cancelar":
        await api.put(`${consulta}/situacao`, { situacao: "CANCELADA" });
        return back;
      case "finalizar":
        await api.put(`${consulta}/observacoes`, { observacoes: v.observacoes });
        await api.put(`${consulta}/situacao`, { situacao: "CONCLUIDA" });
        return back;
      case "alta":
        await api.put(`/internacoes/${r.id}/alta`, { dataAlta: v.data });
        return back;
      default:
        await api.put(`/internacoes/${r.id}/trocar-quarto`, { quartoId: v.quartoId, data: v.data });
        return back;
    }
  }

  async function submit(e) {
    e.preventDefault();
    setErro(null);
    setBusy(true);
    try {
      navigate(await executar());
    } catch (err) {
      setErro(err.message);
      setBusy(false);
    }
  }

  const prefixo = type === "consultas" ? "CON" : "INT";
  return (
    <Panel title={`Atendimento ${code(prefixo, r.id)}`}>
      <DetailGrid
        items={[
          ["Paciente", r.paciente.nome],
          ["Profissional responsável", r.medico.nome],
          ...(type === "internacoes" ? [["Quarto atual", r.quarto.numero]] : []),
        ]}
      />
      <form className="clinical-action" onSubmit={submit}>
        <Notice tone="error">{erro}</Notice>
        <div className="form-grid">
          {action === "remarcar" && (
            <>
              <Field label="Nova data" type="date" min={today()} {...form.bind("data")} />
              <Field label="Novo horário" type="time" {...form.bind("hora")} />
              <div className="wide action-warning">
                Uma nova consulta é criada no novo horário (validando a agenda do profissional e do paciente) e
                a consulta atual fica registrada como cancelada, com o vínculo entre as duas.
              </div>
            </>
          )}
          {action === "cancelar" && (
            <div className="wide action-warning">
              O cancelamento libera o horário do profissional e preserva o registro do atendimento no histórico.
            </div>
          )}
          {action === "finalizar" && (
            <Field label="Observações médicas" type="textarea" {...form.bind("observacoes")} wide />
          )}
          {action === "alta" && (
            <>
              <Field label="Data efetiva de alta" type="date" min={r.dataEntrada} {...form.bind("data")} />
              <div className="wide action-warning">
                A alta encerra a internação, libera a vaga do quarto e mantém o atendimento no histórico.
              </div>
            </>
          )}
          {action === "trocar-quarto" && (
            <>
              <Field
                label="Novo quarto"
                {...form.bind("quartoId")}
                options={quartos
                  .filter((q) => q.id !== r.quarto.id)
                  .map((q) => ({
                    value: q.id,
                    label: `Quarto ${q.numero} · ${tiposQuarto[q.tipo]} — ${q.vagasDisponiveis} vaga(s)`,
                  }))}
                hint="Somente quartos com vagas são listados."
              />
              <Field label="Data da transferência" type="date" {...form.bind("data")} />
            </>
          )}
        </div>
        <FormActions back={back} label={titles[action]} busy={busy} />
      </form>
    </Panel>
  );
}
