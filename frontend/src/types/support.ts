export type SupportCategory = 'BUG' | 'DENUNCIA_USUARIO' | 'DENUNCIA_CAPA' | 'SUGESTAO' | 'OUTRO';
export type SupportStatus = 'ABERTO' | 'EM_ANDAMENTO' | 'RESOLVIDO';
export type CoverDecision = 'MANTIDA' | 'REMOVIDA';

export const SUPPORT_CATEGORY_LABEL: Record<SupportCategory, string> = {
  BUG: 'Bug ou erro',
  DENUNCIA_USUARIO: 'Denúncia de usuário',
  DENUNCIA_CAPA: 'Denúncia de capa',
  SUGESTAO: 'Sugestão',
  OUTRO: 'Outro assunto',
};

export const SUPPORT_STATUS_LABEL: Record<SupportStatus, string> = {
  ABERTO: 'Aberto',
  EM_ANDAMENTO: 'Em andamento',
  RESOLVIDO: 'Resolvido',
};

export const COVER_DECISION_LABEL: Record<CoverDecision, string> = {
  MANTIDA: 'Capa mantida',
  REMOVIDA: 'Capa removida',
};

export interface SupportTicket {
  id: number;
  categoria: SupportCategory;
  assunto: string;
  status: SupportStatus;
  mesaId: number | null;
  autorNome: string;
  decisaoCapa: CoverDecision | null;
  aguardandoDecisaoDaCapa: boolean;
  criadoEm: string;
  atualizadoEm: string;
}

export interface SupportMessage {
  id: number;
  autorNome: string;
  doSuporte: boolean;
  minha: boolean;
  texto: string;
  criadaEm: string;
}

export interface SupportTicketDetail {
  chamado: SupportTicket;
  mensagens: SupportMessage[];
}

export interface NewSupportTicket {
  categoria: Exclude<SupportCategory, 'DENUNCIA_CAPA'>;
  assunto: string;
  mensagem: string;
}
