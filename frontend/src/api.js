import { useCallback, useEffect, useState } from "react";

// Endereco da API. Em desenvolvimento o Vite repassa /api para http://localhost:8080
// (veja vite.config.js); em outro ambiente defina VITE_API_URL.
const BASE = import.meta.env.VITE_API_URL ?? "/api";

/** Erro devolvido pela API: a mensagem vem do campo "erro" e a regra violada do campo "tipo". */
export class ApiError extends Error {
  constructor(message, status, tipo) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.tipo = tipo;
  }
}

async function request(method, path, body) {
  let response;
  try {
    response = await fetch(BASE + path, {
      method,
      headers: body === undefined ? {} : { "Content-Type": "application/json" },
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new ApiError(
      "Não foi possível conectar ao servidor. Verifique se o backend está rodando na porta 8080.",
      0,
    );
  }
  const text = await response.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = null;
    }
  }
  if (!response.ok) {
    throw new ApiError(
      data?.erro || `O servidor respondeu com erro ${response.status}.`,
      response.status,
      data?.tipo,
    );
  }
  return data;
}

export const api = {
  get: (path) => request("GET", path),
  post: (path, body) => request("POST", path, body),
  put: (path, body) => request("PUT", path, body),
  remove: (path) => request("DELETE", path),
};

/** Monta a query string ignorando parametros vazios. */
export function query(params) {
  const q = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== "") q.append(k, v);
  });
  const s = q.toString();
  return s ? `?${s}` : "";
}

/**
 * Carrega dados da API quando a tela abre (e sempre que deps mudar).
 * loader e uma funcao assincrona; reload() busca de novo.
 */
export function useLoad(loader, deps = []) {
  const [state, setState] = useState({ data: null, error: null, loading: true });
  const [version, setVersion] = useState(0);
  useEffect(() => {
    let active = true;
    setState((s) => ({ ...s, loading: true, error: null }));
    loader().then(
      (data) => active && setState({ data, error: null, loading: false }),
      (error) => active && setState({ data: null, error, loading: false }),
    );
    return () => {
      active = false;
    };
    // deps vem de quem chama; loader muda a cada renderizacao e por isso nao entra na lista
  }, [...deps, version]);
  const reload = useCallback(() => setVersion((v) => v + 1), []);
  return { ...state, reload };
}

// ---------- rotulos em portugues para os valores dos enums do backend

export const situacoes = {
  AGENDADA: "Agendada",
  CONFIRMADA: "Confirmada",
  EM_ATENDIMENTO: "Em atendimento",
  CONCLUIDA: "Concluída",
  CANCELADA: "Cancelada",
  NAO_COMPARECEU: "Não compareceu",
};

export const statusInternacao = {
  EM_ANDAMENTO: "Em andamento",
  ALTA_REALIZADA: "Alta realizada",
};

const statusGerais = {
  ...situacoes,
  ...statusInternacao,
  AGUARDANDO_AVALIACAO: "Aguardando avaliação",
  CONCLUIDO: "Concluído",
  AGENDADO: "Agendado",
  CANCELADO: "Cancelado",
};

export const especialidades = {
  CARDIOLOGIA: "Cardiologia",
  NEUROLOGIA: "Neurologia",
  ORTOPEDIA: "Ortopedia",
  PEDIATRIA: "Pediatria",
  DERMATOLOGIA: "Dermatologia",
  GINECOLOGIA: "Ginecologia",
};

export const categorias = {
  CLINICO_GERAL: "Clínico geral",
  ESPECIALISTA: "Médico especialista",
  CIRURGIAO: "Cirurgião",
};

export const tiposQuarto = {
  ENFERMARIA: "Enfermaria",
  APARTAMENTO: "Apartamento",
  UTI: "UTI",
};

export const modalidades = {
  CONSULTA_ROTINA: "Consulta de rotina",
  CONSULTA_ESPECIALIZADA: "Consulta especializada",
  EMERGENCIA: "Emergência",
  PROCEDIMENTO_CIRURGICO: "Procedimento cirúrgico",
};

export const prioridades = {
  BAIXA: "Baixa",
  MODERADA: "Moderada",
  ALTA: "Alta",
  CRITICA: "Crítica",
};

export const statusLabel = (s) => statusGerais[s] ?? s;

/** Transforma um mapa de rotulos em opcoes de <select>. */
export const asOptions = (labels) =>
  Object.entries(labels).map(([value, label]) => ({ value, label }));

/** Especialidade ou area do profissional, para exibir ao lado do nome. */
export function atuacao(p) {
  if (!p) return "";
  if (p.categoria === "ESPECIALISTA") return especialidades[p.especialidade] ?? p.especialidade;
  if (p.categoria === "CIRURGIAO") return `Cirurgião · ${p.areaCirurgica}`;
  return categorias[p.categoria] ?? p.categoria;
}

// ---------- datas

/** "2026-10-06" -> "06/10/2026" */
export function dateLabel(iso) {
  if (!iso) return null;
  const [y, m, d] = iso.split("-");
  return `${d}/${m}/${y}`;
}

/** "09:00:00" -> "09:00" */
export const timeLabel = (t) => (t ? t.slice(0, 5) : null);

/** Data de hoje no formato do backend (yyyy-mm-dd), no fuso local. */
export function today() {
  const d = new Date();
  const pad = (n) => String(n).padStart(2, "0");
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

export const code = (prefix, id) => `${prefix}-${String(id).padStart(4, "0")}`;
