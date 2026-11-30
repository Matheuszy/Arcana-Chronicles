import { AccountRole, LoginResponse } from './authService';
import { apiBlobRequest, apiRequest } from './httpClient';

export interface AccountProfile {
  id: number;
  username: string;
  email: string;
  papel: AccountRole;
  codigoAmigo: string;
}

export interface AccountUpdate {
  username: string;
  email: string;
  password?: string;
}

export const MIN_PASSWORD_LENGTH = 6;

export interface MergeAccount {
  username: string;
  papel: AccountRole;
}

export interface PendingMerge {
  contaAtual: MergeAccount;
  outraConta: MergeAccount;
}

export interface MergeRequest {
  senhaDaOutraConta: string;
  username: string;
  novaSenha: string;
}

export const accountService = {
  get(id: number): Promise<AccountProfile> {
    return apiRequest<AccountProfile>(`/users/${id}`);
  },

  update(id: number, data: AccountUpdate): Promise<LoginResponse> {
    return apiRequest<LoginResponse>(`/users/${id}`, {
      method: 'PUT',
      body: JSON.stringify(data),
    });
  },

  regenerateFriendCode(id: number): Promise<AccountProfile> {
    return apiRequest<AccountProfile>(`/users/${id}/codigo-amigo`, { method: 'POST' });
  },

  switchRole(papel: AccountRole): Promise<LoginResponse> {
    return apiRequest<LoginResponse>('/users/papel-ativo', { method: 'PUT', body: JSON.stringify({ papel }) });
  },

  pendingMerge(): Promise<PendingMerge | null> {
    return apiRequest<PendingMerge | undefined>('/users/unificacao').then((pending) => pending ?? null);
  },

  merge(request: MergeRequest): Promise<LoginResponse> {
    return apiRequest<LoginResponse>('/users/unificacao', { method: 'POST', body: JSON.stringify(request) });
  },

  deletionSummary(id: number): Promise<{ fichas: number; mesas: number }> {
    return apiRequest<{ fichas: number; mesas: number }>(`/users/${id}/exclusao`);
  },

  photo(id: number): Promise<Blob | null> {
    return apiBlobRequest(`/users/${id}/foto`);
  },

  savePhoto(id: number, photo: Blob): Promise<void> {
    return apiRequest<void>(`/users/${id}/foto`, { method: 'PUT', body: photo });
  },

  removePhoto(id: number): Promise<void> {
    return apiRequest<void>(`/users/${id}/foto`, { method: 'DELETE' });
  },

  delete(id: number): Promise<void> {
    return apiRequest<void>(`/users/${id}`, { method: 'DELETE' });
  },
};
