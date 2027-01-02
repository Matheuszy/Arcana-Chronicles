import {
  CoverDecision,
  NewSupportTicket,
  SupportCategory,
  SupportStatus,
  SupportTicket,
  SupportTicketDetail,
} from '../types/support';
import { ApiError, apiRequest } from './httpClient';

const TICKETS = '/suporte/chamados';
const PANEL = '/painel';

export const supportService = {
  myTickets(): Promise<SupportTicket[]> {
    return apiRequest<SupportTicket[]>(TICKETS);
  },

  open(ticket: NewSupportTicket): Promise<SupportTicketDetail> {
    return apiRequest<SupportTicketDetail>(TICKETS, { method: 'POST', body: JSON.stringify(ticket) });
  },

  detail(ticketId: number): Promise<SupportTicketDetail> {
    return apiRequest<SupportTicketDetail>(`${TICKETS}/${ticketId}`);
  },

  reply(ticketId: number, texto: string): Promise<SupportTicketDetail> {
    return apiRequest<SupportTicketDetail>(`${TICKETS}/${ticketId}/mensagens`, {
      method: 'POST',
      body: JSON.stringify({ texto }),
    });
  },

  reportCover(tableId: string, motivo: string): Promise<SupportTicket> {
    return apiRequest<SupportTicket>(`/tables/${tableId}/capa/denuncia`, {
      method: 'POST',
      body: JSON.stringify({ motivo }),
    });
  },

  async hasPanelAccess(): Promise<boolean> {
    try {
      await apiRequest<void>(`${PANEL}/acesso`);
      return true;
    } catch (e: unknown) {
      if (e instanceof ApiError && e.status === 404) return false;
      throw e;
    }
  },

  panelTickets(status?: SupportStatus, categoria?: SupportCategory): Promise<SupportTicket[]> {
    const filters = new URLSearchParams();
    if (status) filters.set('status', status);
    if (categoria) filters.set('categoria', categoria);
    const query = filters.toString();
    return apiRequest<SupportTicket[]>(`${PANEL}/chamados${query ? `?${query}` : ''}`);
  },

  openCount(): Promise<number> {
    return apiRequest<{ abertos: number }>(`${PANEL}/chamados/contagem`).then((result) => result.abertos);
  },

  changeStatus(ticketId: number, status: SupportStatus): Promise<SupportTicketDetail> {
    return apiRequest<SupportTicketDetail>(`${PANEL}/chamados/${ticketId}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status }),
    });
  },

  decideCover(ticketId: number, decisao: CoverDecision): Promise<SupportTicketDetail> {
    return apiRequest<SupportTicketDetail>(`${PANEL}/chamados/${ticketId}/decisao-da-capa`, {
      method: 'POST',
      body: JSON.stringify({ decisao }),
    });
  },
};
