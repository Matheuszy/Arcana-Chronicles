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

  audit(page: number): Promise<Page<AuditEntry>> {
    return apiRequest<Page<AuditEntry>>(`${PANEL}/auditoria?pagina=${page}`);
  },
};
