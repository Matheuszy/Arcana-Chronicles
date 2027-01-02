export type PanelAction =
  | 'MANTER_CAPA'
  | 'REMOVER_CAPA'
  | 'ALTERAR_STATUS_CHAMADO'
  | 'SUSPENDER_CONTA'
  | 'REATIVAR_CONTA'
  | 'EXCLUIR_CONTA';
export type PanelTargetType = 'USUARIO' | 'MESA' | 'CHAMADO';

export const PANEL_ACTION_LABEL: Record<PanelAction, string> = {
  MANTER_CAPA: 'Manteve capa',
  REMOVER_CAPA: 'Removeu capa',
  ALTERAR_STATUS_CHAMADO: 'Mudou status de chamado',
  SUSPENDER_CONTA: 'Suspendeu conta',
  REATIVAR_CONTA: 'Reativou conta',
  EXCLUIR_CONTA: 'Excluiu conta',
};

export interface Page<T> {
  itens: T[];
  pagina: number;
  totalPaginas: number;
  total: number;
}

export interface PanelNumbers {
  totalUsuarios: number;
  cadastrosUltimos7Dias: number;
  mesasPorStatus: Record<string, number>;
  mesasComSessaoAtiva: number;
  chamadosAbertos: number;
  chamadosEmAndamento: number;
}

export interface PanelUser {
  id: number;
  username: string;
  papel: 'MESTRE' | 'JOGADOR';
  criadoEm: string | null;
  root: boolean;
  mesasComoMestre: number;
  participacoesComoJogador: number;
  fichas: number;
  chamados: number;
  suspensa: boolean;
  suspensaAte: string | null;
  suspensaoMotivo: string | null;
}

export interface AuditEntry {
  id: number;
  rootUsername: string;
  acao: PanelAction;
  alvoTipo: PanelTargetType;
  alvoId: number | null;
  alvoDescricao: string;
  motivo: string | null;
  criadoEm: string;
}
