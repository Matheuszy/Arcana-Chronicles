import { useCallback, useEffect, useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { useSession } from '../context/SessionContext';
import { useUserChannel } from '../context/UserChannelContext';
import { useRoleSwitch } from '../hooks/useRoleSwitch';
import { tableService } from '../services/tableService';
import { JoinRequest } from '../types/table';
import { UserChannelMessage } from '../types/userChannel';
import Modal from './ui/Modal';

export default function MasterRequestNotices() {
  const navigate = useNavigate();
  const { pathname } = useLocation();
  const { role } = useSession();
  const { switchTo, switching } = useRoleSwitch();
  const [requests, setRequests] = useState<JoinRequest[]>([]);
  const [postponed, setPostponed] = useState<number[]>([]);
  const openRoomId = /^\/mesas\/(\d+)/.exec(pathname)?.[1] ?? null;

  useEffect(() => {
    tableService
      .pendingRequestsForMaster()
      .then(setRequests)
      .catch(() => setRequests([]));
  }, [openRoomId]);

  const handleChannelMessage = useCallback((message: UserChannelMessage) => {
    if (message.type !== 'SOLICITACAO_ENTRADA_RECEBIDA') return;
    const request = message.payload;
    setRequests((current) => (current.some((r) => r.id === request.id) ? current : [...current, request]));
  }, []);

  useUserChannel(handleChannelMessage);

  const current =
    requests.find((request) => !postponed.includes(request.id) && String(request.mesaId) !== openRoomId) ?? null;
  if (current === null) return null;

  const postpone = () => setPostponed((list) => [...list, current.id]);

  const openTable = () => {
    setRequests((list) => list.filter((r) => r.id !== current.id));
    navigate(`/mesas/${current.mesaId}`);
  };

  return (
    <Modal
      title="Pedido de entrada"
      size="sm"
      onClose={postpone}
      footer={
        <>
          <button type="button" className="btn btn-ghost" onClick={postpone}>
            Depois
          </button>
          {role === 'MESTRE' ? (
            <button type="button" className="btn btn-primary" onClick={openTable}>
              Ver mesa
            </button>
          ) : (
            <button type="button" className="btn btn-primary" onClick={() => switchTo('MESTRE')} disabled={switching}>
              Trocar para Mestre
            </button>
          )}
        </>
      }
    >
      <p>
        <strong>{current.displayName}</strong> pediu para entrar em uma de suas mesas.
      </p>
      {role !== 'MESTRE' && <p className="muted">Para aprovar o pedido, troque para o papel Mestre.</p>}
    </Modal>
  );
}
