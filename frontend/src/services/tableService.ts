import { Character, SheetRoll } from '../types/character';
import { GameTable, JoinRequest } from '../types/table';
import { apiBlobRequest, apiRequest } from './httpClient';

const BASE_PATH = '/tables';

export const tableService = {
  list(): Promise<GameTable[]> {
    return apiRequest<GameTable[]>(BASE_PATH);
  },

  getById(id: string): Promise<GameTable> {
    return apiRequest<GameTable>(`${BASE_PATH}/${id}`);
  },

  create(table: Partial<GameTable>): Promise<GameTable> {
    return apiRequest<GameTable>(BASE_PATH, {
      method: 'POST',
      body: JSON.stringify(table),
    });
  },

  cover(tableId: string): Promise<Blob | null> {
    return apiBlobRequest(`${BASE_PATH}/${tableId}/capa`);
  },

  saveCover(tableId: string, image: Blob): Promise<void> {
    return apiRequest<void>(`${BASE_PATH}/${tableId}/capa`, { method: 'PUT', body: image });
  },

  removeCover(tableId: string): Promise<void> {
    return apiRequest<void>(`${BASE_PATH}/${tableId}/capa`, { method: 'DELETE' });
  },

  pendingRequestsForMaster(): Promise<JoinRequest[]> {
    return apiRequest<JoinRequest[]>(`${BASE_PATH}/solicitacoes/pendentes`);
  },

  requestJoin(tableId: string, characterId: string): Promise<JoinRequest> {
    return apiRequest<JoinRequest>(`${BASE_PATH}/${tableId}/solicitacoes`, {
      method: 'POST',
      body: JSON.stringify({ characterId }),
    });
  },

  myJoinRequest(tableId: string): Promise<JoinRequest> {
    return apiRequest<JoinRequest>(`${BASE_PATH}/${tableId}/solicitacoes/minha`);
  },

  pendingJoinRequests(tableId: string): Promise<JoinRequest[]> {
    return apiRequest<JoinRequest[]>(`${BASE_PATH}/${tableId}/solicitacoes`);
  },

  acceptJoinRequest(tableId: string, requestId: number): Promise<JoinRequest> {
    return apiRequest<JoinRequest>(`${BASE_PATH}/${tableId}/solicitacoes/${requestId}/aceitar`, {
      method: 'POST',
    });
  },

  rejectJoinRequest(tableId: string, requestId: number): Promise<JoinRequest> {
    return apiRequest<JoinRequest>(`${BASE_PATH}/${tableId}/solicitacoes/${requestId}/recusar`, {
      method: 'POST',
    });
  },

  participantSheet(tableId: string, characterId: string): Promise<Character> {
    return apiRequest<Character>(`${BASE_PATH}/${tableId}/fichas/${characterId}`);
  },

  participantSheetRolls(tableId: string, characterId: string): Promise<SheetRoll[]> {
    return apiRequest<SheetRoll[]>(`${BASE_PATH}/${tableId}/fichas/${characterId}/rolagens`);
  },

  participantSheetPhoto(tableId: string, characterId: string): Promise<Blob | null> {
    return apiBlobRequest(`${BASE_PATH}/${tableId}/fichas/${characterId}/foto`);
  },

  arenaBackground(tableId: string, combatId: string): Promise<Blob | null> {
    return apiBlobRequest(`${BASE_PATH}/${tableId}/combates/${encodeURIComponent(combatId)}/arena/fundo`);
  },

  saveArenaBackground(tableId: string, combatId: string, image: Blob, prepare: boolean): Promise<void> {
    const preparation = prepare ? '?preparar=true' : '';
    return apiRequest<void>(`${BASE_PATH}/${tableId}/combates/${encodeURIComponent(combatId)}/arena/fundo${preparation}`, {
      method: 'PUT',
      body: image,
    });
  },

  removeArenaBackground(tableId: string, combatId: string): Promise<void> {
    return apiRequest<void>(`${BASE_PATH}/${tableId}/combates/${encodeURIComponent(combatId)}/arena/fundo`, {
      method: 'DELETE',
    });
  },

  tokenPhoto(tableId: string, combatId: string, entryId: string): Promise<Blob | null> {
    return apiBlobRequest(
      `${BASE_PATH}/${tableId}/combates/${encodeURIComponent(combatId)}/tokens/${encodeURIComponent(entryId)}/foto`,
    );
  },

  changeCharacter(tableId: string, characterId?: string): Promise<GameTable> {
    return apiRequest<GameTable>(`${BASE_PATH}/${tableId}/personagem`, {
      method: 'PATCH',
      body: JSON.stringify({ characterId }),
    });
  },

  leave(tableId: string): Promise<GameTable> {
    return apiRequest<GameTable>(`${BASE_PATH}/${tableId}/sair`, {
      method: 'POST',
    });
  },

  removeParticipant(tableId: string, userId: string): Promise<GameTable> {
    return apiRequest<GameTable>(`${BASE_PATH}/${tableId}/participantes/${userId}`, {
      method: 'DELETE',
    });
  },

  updateStatus(tableId: string, status: GameTable['status']): Promise<GameTable> {
    return apiRequest<GameTable>(`${BASE_PATH}/${tableId}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status }),
    });
  },

  linkNpc(tableId: string, npcId: string): Promise<GameTable> {
    return apiRequest<GameTable>(`${BASE_PATH}/${tableId}/npcs/${npcId}`, { method: 'POST' });
  },

  unlinkNpc(tableId: string, npcId: string): Promise<GameTable> {
    return apiRequest<GameTable>(`${BASE_PATH}/${tableId}/npcs/${npcId}`, { method: 'DELETE' });
  },

  delete(tableId: string): Promise<void> {
    return apiRequest<void>(`${BASE_PATH}/${tableId}`, {
      method: 'DELETE',
    });
  },
};

