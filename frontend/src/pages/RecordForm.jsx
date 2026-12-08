import "../styles/pages/RecordForm.css";
import { useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import {
  api,
  asOptions,
  atuacao,
  categorias,
  code,
  especialidades,
  tiposQuarto,
  today,
  useLoad,
} from "../api";
import { DetailGrid, Field, FormActions, LoadState, Notice, PageHeader, Panel, useForm } from "../components/UI";

const names = {
  pacientes: "paciente",
  profissionais: "profissional",
  consultas: "consulta",
  internacoes: "internação",
  quartos: "quarto",
};

const vazio = (v) => (v === "" || v === undefined ? null : v);

export default function RecordForm({ type }) {
  const { id } = useParams();
  const edit = Boolean(id);
  // no modo edicao o registro e carregado antes de montar o formulario
  const { data, loading, error, reload } = useLoad(
    () => (edit ? api.get(`/${type}/${id}`) : Promise.resolve({})),
    [type, id],
  );
  const back = edit ? `/${type}/${id}` : `/${type}`;
  const title = edit
    ? `Editar ${names[type]}`
    : `${type === "consultas" ? "Agendar" : type === "internacoes" ? "Registrar" : "Cadastrar"} ${names[type]}`;
  return (
    <>
      <PageHeader title={title} description="Os dados são gravados no banco do sistema hospitalar." back={back} />
      <LoadState loading={loading} error={error} onRetry={reload} />
      {data && <Formulario key={`${type}-${id ?? "novo"}`} type={type} item={data} edit={edit} back={back} />}
    </>
  );
}

function Formulario({ type, item, edit, back }) {
  const navigate = useNavigate();
  const form = useForm(inicial(type, item));
  const [erro, setErro] = useState(null);
  const [busy, setBusy] = useState(false);

  async function submit(e) {
    e.preventDefault();
    setErro(null);
    setBusy(true);
    try {
      const salvo = await salvar(type, item, edit, form.values);
      navigate(`/${type}/${salvo.id}`);
    } catch (err) {
      setErro(err.message);
      setBusy(false);
    }
  }

  return (
    <Panel
      title={
        type === "quartos"
          ? "Informações do quarto"
          : type === "consultas" || type === "internacoes"
            ? "Informações do atendimento"
            : "Dados pessoais e de contato"
      }
      subtitle="As regras de negócio são validadas pelo servidor ao salvar."
    >
      <form className="record-form" onSubmit={submit}>
        <Notice tone="error">{erro}</Notice>
        <div className="form-grid">
          {type === "pacientes" && <CamposPaciente form={form} />}
          {type === "profissionais" && <CamposProfissional form={form} edit={edit} />}
          {type === "consultas" && (edit ? <EdicaoConsulta form={form} item={item} /> : <CamposConsulta form={form} />)}
          {type === "internacoes" &&
            (edit ? <EdicaoInternacao form={form} item={item} /> : <CamposInternacao form={form} />)}
          {type === "quartos" && <CamposQuarto form={form} />}
        </div>
        <FormActions
          back={back}
          busy={busy}
          label={
            edit
              ? "Salvar alterações"
              : type === "consultas"
                ? "Agendar consulta"
                : type === "internacoes"
                  ? "Registrar internação"
                  : "Salvar cadastro"
          }
        />
      </form>
    </Panel>
  );
}

// ---------- valores iniciais e envio para a API

function inicial(type, r) {
  switch (type) {
    case "pacientes":
      return {
        nome: r.nome,
        cpf: r.cpf,
        dataNascimento: r.dataNascimento,
        telefone: r.telefone,
        email: r.email,
        endereco: r.endereco,
      };
    case "profissionais":
      return {
        nome: r.nome,
        registro: r.registro,
        categoria: r.categoria,
        especialidade: r.especialidade,
        areaCirurgica: r.areaCirurgica,
        telefone: r.telefone,
        email: r.email,
      };
    case "consultas":
      return { tipo: "ROTINA", data: today(), observacoes: r.observacoes };
    case "internacoes":
      return { dataEntrada: today(), previsaoAlta: r.previsaoAlta, observacoes: r.observacoes };
    default:
      return { numero: r.numero, andar: r.andar, tipo: r.tipo, capacidade: r.capacidade };
  }
}

function salvar(type, item, edit, v) {
  const url = edit ? `/${type}/${item.id}` : `/${type}`;
  const send = (body) => (edit ? api.put(url, body) : api.post(url, body));
  switch (type) {
    case "pacientes":
      return send({
        nome: v.nome,
        cpf: v.cpf,
        dataNascimento: vazio(v.dataNascimento),
        telefone: vazio(v.telefone),
        email: vazio(v.email),
        endereco: vazio(v.endereco),
      });
    case "profissionais":
      return send({
        nome: v.nome,
        registro: v.registro,
        categoria: vazio(v.categoria),
        especialidade: v.categoria === "ESPECIALISTA" ? vazio(v.especialidade) : null,
        areaCirurgica: v.categoria === "CIRURGIAO" ? vazio(v.areaCirurgica) : null,
        telefone: vazio(v.telefone),
        email: vazio(v.email),
      });
    case "consultas":
      // uma consulta agendada nao e editada: so recebe observacoes durante/apos o atendimento
      if (edit) return api.put(`/consultas/${item.id}/observacoes`, { observacoes: v.observacoes });
      return api.post("/consultas", {
        tipo: v.tipo,
        pacienteId: vazio(v.pacienteId),
        medicoId: vazio(v.medicoId),
        data: vazio(v.data),
        hora: vazio(v.hora),
        motivo: vazio(v.motivo),
        especialidade: v.tipo === "ESPECIALIZADA" ? vazio(v.especialidade) : null,
      });
    case "internacoes":
      if (edit)
        return api.put(`/internacoes/${item.id}`, {
          previsaoAlta: vazio(v.previsaoAlta),
          observacoes: vazio(v.observacoes),
        });
      return api.post("/internacoes", {
        pacienteId: vazio(v.pacienteId),
        medicoId: vazio(v.medicoId),
        quartoId: vazio(v.quartoId),
        dataEntrada: vazio(v.dataEntrada),
        previsaoAlta: vazio(v.previsaoAlta),
        observacoes: vazio(v.observacoes),
      });
    default:
      return send({
        numero: v.numero,
        andar: vazio(v.andar),
        tipo: vazio(v.tipo),
        capacidade: v.capacidade === "" || v.capacidade == null ? null : Number(v.capacidade),
      });
  }
}

// ---------- campos de cada cadastro

function CamposPaciente({ form }) {
  return (
    <>
      <Field label="Nome completo" {...form.bind("nome")} wide />
      <Field label="CPF" {...form.bind("cpf")} hint="Formato: 000.000.000-00" />
      <Field label="Data de nascimento" type="date" max={today()} {...form.bind("dataNascimento")} />
      <Field label="Telefone" type="tel" {...form.bind("telefone")} required={false} />
      <Field label="E-mail para contato" type="email" {...form.bind("email")} required={false} />
      <Field label="Endereço completo" {...form.bind("endereco")} wide required={false} />
    </>
  );
}

function CamposProfissional({ form, edit }) {
  const categoria = form.values.categoria;
  return (
    <>
      <Field label="Nome completo" {...form.bind("nome")} wide />
      <Field label="Registro profissional" {...form.bind("registro")} hint="Exemplo: CRM-MG 000001" />
      <Field
        label="Categoria"
        {...form.bind("categoria")}
        options={asOptions(categorias)}
        disabled={edit}
        hint={edit ? "A categoria não pode ser alterada depois do cadastro." : undefined}
      />
      {categoria === "ESPECIALISTA" && (
        <Field label="Especialidade" {...form.bind("especialidade")} options={asOptions(especialidades)} />
      )}
      {categoria === "CIRURGIAO" && <Field label="Área cirúrgica" {...form.bind("areaCirurgica")} />}
      <Field label="Telefone" type="tel" {...form.bind("telefone")} required={false} />
      <Field label="E-mail para contato" type="email" {...form.bind("email")} required={false} />
    </>
  );
}

function usePessoas() {
  return useLoad(() => Promise.all([api.get("/pacientes"), api.get("/profissionais")]), []);
}

function CamposConsulta({ form }) {
  const { data, error } = usePessoas();
  const [pacientes, profissionais] = data ?? [[], []];
  const v = form.values;
  // mudar o tipo ou a especialidade troca a lista de medicos, entao a escolha anterior e descartada
  const mudaListaDeMedicos = (name, value) => {
    form.set(name, value);
    form.set("medicoId", "");
  };
  // rotina so com clinico geral; especializada so com especialista da especialidade escolhida
  const medicos = profissionais.filter((p) =>
    v.tipo === "ROTINA"
      ? p.categoria === "CLINICO_GERAL"
      : p.categoria === "ESPECIALISTA" && (!v.especialidade || p.especialidade === v.especialidade),
  );
  return (
    <>
      <Notice tone="error">{error?.message}</Notice>
      <Field
        label="Tipo de consulta"
        {...form.bind("tipo")}
        onChange={mudaListaDeMedicos}
        options={[
          { value: "ROTINA", label: "Consulta de rotina (clínico geral)" },
          { value: "ESPECIALIZADA", label: "Consulta especializada" },
        ]}
      />
      {v.tipo === "ESPECIALIZADA" ? (
        <Field
          label="Especialidade"
          {...form.bind("especialidade")}
          onChange={mudaListaDeMedicos}
          options={asOptions(especialidades)}
        />
      ) : (
        <div />
      )}
      <Field label="Paciente" {...form.bind("pacienteId")} options={pacientes.map((p) => ({ value: p.id, label: p.nome }))} />
      <Field
        label="Profissional responsável"
        {...form.bind("medicoId")}
        options={medicos.map((p) => ({ value: p.id, label: `${p.nome} · ${atuacao(p)}` }))}
        hint="Somente profissionais compatíveis com o tipo de consulta."
      />
      <Field label="Data da consulta" type="date" min={today()} {...form.bind("data")} />
      <Field
        label="Horário"
        type="time"
        {...form.bind("hora")}
        hint="Cada consulta ocupa 30 minutos; conflitos de agenda são recusados."
      />
      <Field label="Motivo da consulta" {...form.bind("motivo")} wide />
    </>
  );
}

function EdicaoConsulta({ form, item }) {
  return (
    <>
      <div className="wide">
        <DetailGrid
          items={[
            ["Consulta", code("CON", item.id)],
            ["Paciente", item.paciente.nome],
            ["Profissional", item.medico.nome],
          ]}
        />
      </div>
      <Field
        label="Observações médicas"
        type="textarea"
        {...form.bind("observacoes")}
        wide
        hint="Observações só podem ser registradas com a consulta em atendimento ou concluída."
      />
    </>
  );
}

function CamposInternacao({ form }) {
  const { data, error } = useLoad(
    () => Promise.all([api.get("/pacientes"), api.get("/profissionais"), api.get("/quartos/disponiveis")]),
    [],
  );
  const [pacientes, profissionais, quartos] = data ?? [[], [], []];
  return (
    <>
      <Notice tone="error">{error?.message}</Notice>
      <Field label="Paciente" {...form.bind("pacienteId")} options={pacientes.map((p) => ({ value: p.id, label: p.nome }))} />
      <Field
        label="Profissional responsável"
        {...form.bind("medicoId")}
        options={profissionais.map((p) => ({ value: p.id, label: `${p.nome} · ${atuacao(p)}` }))}
      />
      <Field
        label="Quarto"
        {...form.bind("quartoId")}
        options={quartos.map((q) => ({
          value: q.id,
          label: `Quarto ${q.numero} · ${tiposQuarto[q.tipo]} — ${q.vagasDisponiveis} vaga(s)`,
        }))}
        hint="Somente quartos com vagas são listados."
      />
      <Field label="Data de entrada" type="date" {...form.bind("dataEntrada")} />
      <Field label="Data prevista de alta" type="date" {...form.bind("previsaoAlta")} required={false} />
      <Field label="Observações" type="textarea" {...form.bind("observacoes")} wide required={false} />
    </>
  );
}

function EdicaoInternacao({ form, item }) {
  return (
    <>
      <div className="wide">
        <DetailGrid
          items={[
            ["Internação", code("INT", item.id)],
            ["Paciente", item.paciente.nome],
            ["Quarto atual", item.quarto.numero],
          ]}
        />
      </div>
      <Field label="Data prevista de alta" type="date" {...form.bind("previsaoAlta")} required={false} />
      <Field label="Observações" type="textarea" {...form.bind("observacoes")} wide required={false} />
    </>
  );
}

function CamposQuarto({ form }) {
  const tipo = form.values.tipo;
  return (
    <>
      <Field label="Número de identificação" {...form.bind("numero")} />
      <Field label="Andar" {...form.bind("andar")} required={false} />
      <Field label="Tipo de quarto" {...form.bind("tipo")} options={asOptions(tiposQuarto)} />
      <Field
        label="Capacidade máxima de pacientes"
        type="number"
        min={1}
        {...form.bind("capacidade")}
        hint={tipo ? `Limite para ${tiposQuarto[tipo]}: ${tipo === "ENFERMARIA" ? 4 : 1} paciente(s).` : undefined}
      />
    </>
  );
}
