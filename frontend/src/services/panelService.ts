import { AuditEntry, Page, PanelNumbers, PanelTable, PanelUser } from '../types/panel';
import { apiRequest } from './httpClient';

const PANEL = '/painel';

export const panelService = {
  numbers(): Promise<PanelNumbers> {
    return apiRequest<PanelNumbers>(`${PANEL}/numeros`);
  },

  users(search: string, page: number): Promise<Page<PanelUser>> {
    const query = new URLSearchParams({ busca: search, pagina: String(page) });
    return apiRequest<Page<PanelUser>>(`${PANEL}/usuarios?${query.toString()}`);
  },

  suspend(userId: number, motivo: string, dias: number | null): Promise<void> {
    return apiRequest<void>(`${PANEL}/usuarios/${userId}/suspensao`, {
      method: 'POST',
      body: JSON.stringify({ motivo, dias }),
    });
  },

  reactivate(userId: number): Promise<void> {
    return apiRequest<void>(`${PANEL}/usuarios/${userId}/suspensao`, { method: 'DELETE' });
  },

  deleteAccount(userId: number, motivo: string, confirmacao: string): Promise<void> {
    return apiRequest<void>(`${PANEL}/usuarios/${userId}/exclusao`, {
      method: 'POST',
      body: JSON.stringify({ motivo, confirmacao }),
    });
  },

  tables(search: string, page: number): Promise<Page<PanelTable>> {
    const query = new URLSearchParams({ busca: search, pagina: String(page) });
    return apiRequest<Page<PanelTable>>(`${PANEL}/mesas?${query.toString()}`);
  },

  closeTable(tableId: number, motivo: string): Promise<void> {
    return apiRequest<void>(`${PANEL}/mesas/${tableId}/encerramento`, {
      method: 'POST',
      body: JSON.stringify({ motivo }),
    });
  },

  deleteTable(tableId: number, motivo: string): Promise<void> {
    return apiRequest<void>(`${PANEL}/mesas/${tableId}/exclusao`, {
      method: 'POST',
      body: JSON.stringify({ motivo }),
    });
  },

  removeTableCover(tableId: number, motivo: string): Promise<void> {
    return apiRequest<void>(`${PANEL}/mesas/${tableId}/remocao-da-capa`, {
      method: 'POST',
      body: JSON.stringify({ motivo }),
    });
  },

  audit(page: number): Promise<Page<AuditEntry>> {
    return apiRequest<Page<AuditEntry>>(`${PANEL}/auditoria?pagina=${page}`);
  },
};
