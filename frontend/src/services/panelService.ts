import { AuditEntry, Page, PanelNumbers, PanelUser } from '../types/panel';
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

  audit(page: number): Promise<Page<AuditEntry>> {
    return apiRequest<Page<AuditEntry>>(`${PANEL}/auditoria?pagina=${page}`);
  },
};
