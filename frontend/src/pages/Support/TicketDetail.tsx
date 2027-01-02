import { FormEvent, useCallback, useEffect, useState } from 'react';
import Badge from '../../components/ui/Badge';
import { useConfirm } from '../../components/ui/Confirm';
import { ErrorState, LoadingState } from '../../components/ui/States';
import { supportService } from '../../services/supportService';
import {
  COVER_DECISION_LABEL,
  CoverDecision,
  SUPPORT_CATEGORY_LABEL,
  SUPPORT_STATUS_LABEL,
  SupportStatus,
  SupportTicketDetail,
} from '../../types/support';
import { STATUS_TONE } from './TicketList';
import { formatDate } from './formatDate';

const STATUSES: SupportStatus[] = ['ABERTO', 'EM_ANDAMENTO', 'RESOLVIDO'];
const MESSAGE_LIMIT = 2000;

interface TicketDetailProps {
  ticketId: number;
  central: boolean;
  onChanged: () => void;
}

const errorMessage = (e: unknown, fallback: string) => (e instanceof Error ? e.message : fallback);

export default function TicketDetail({ ticketId, central, onChanged }: TicketDetailProps) {
  const confirm = useConfirm();
  const [detail, setDetail] = useState<SupportTicketDetail | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [reply, setReply] = useState('');
  const [busy, setBusy] = useState(false);
  const [actionError, setActionError] = useState<string | null>(null);

  const load = useCallback(() => {
    setLoadError(null);
    supportService
      .detail(ticketId)
      .then(setDetail)
      .catch((e: unknown) => setLoadError(errorMessage(e, 'Não foi possível abrir o chamado.')));
  }, [ticketId]);

  useEffect(() => {
    setDetail(null);
    setReply('');
    setActionError(null);
    load();
  }, [load]);

  const act = async (action: () => Promise<SupportTicketDetail>, fallback: string) => {
    setBusy(true);
    setActionError(null);
    try {
      setDetail(await action());
      onChanged();
      return true;
    } catch (e: unknown) {
      setActionError(errorMessage(e, fallback));
      return false;
    } finally {
      setBusy(false);
    }
  };

  const sendReply = async (event: FormEvent) => {
    event.preventDefault();
    const texto = reply.trim();
    if (!texto) return;
    const sent = await act(() => supportService.reply(ticketId, texto), 'Não foi possível enviar a mensagem.');
    if (sent) setReply('');
  };

  const decideCover = async (decisao: CoverDecision) => {
    const removing = decisao === 'REMOVIDA';
    const confirmed = await confirm({
      title: removing ? 'Remover a capa?' : 'Manter a capa?',
      message: removing
        ? 'A capa será apagada e todas as denúncias dela serão encerradas.'
        : 'A capa volta a aparecer para todos e todas as denúncias dela serão encerradas.',
      confirmLabel: removing ? 'Remover capa' : 'Manter capa',
      danger: removing,
    });
    if (!confirmed) return;
    await act(() => supportService.decideCover(ticketId, decisao), 'Não foi possível registrar a decisão.');
  };

  if (loadError) return <ErrorState title="Chamado indisponível" message={loadError} onRetry={load} />;
  if (!detail) return <LoadingState label="Abrindo chamado..." />;

  const { chamado, mensagens } = detail;

  return (
    <article className="support-detail">
      <header className="support-detail-head">
        <h2>{chamado.assunto}</h2>
        <p className="support-detail-meta">
          {SUPPORT_CATEGORY_LABEL[chamado.categoria]}
          {central && ` · aberto por ${chamado.autorNome}`}
          {` · ${formatDate(chamado.criadoEm)}`}
        </p>
        <div className="support-list-badges">
          <Badge tone={STATUS_TONE[chamado.status]}>{SUPPORT_STATUS_LABEL[chamado.status]}</Badge>
          {chamado.decisaoCapa && <Badge tone="neutral">{COVER_DECISION_LABEL[chamado.decisaoCapa]}</Badge>}
          {chamado.aguardandoDecisaoDaCapa && <Badge tone="danger">Capa oculta até a decisão</Badge>}
        </div>
      </header>

      {central && (
        <section className="support-actions" aria-label="Ações da equipe">
          {chamado.aguardandoDecisaoDaCapa && (
            <div className="support-actions-row">
              <span className="support-actions-label">Capa da mesa #{chamado.mesaId}</span>
              <button type="button" className="btn btn-primary" disabled={busy} onClick={() => decideCover('MANTIDA')}>
                Manter capa
              </button>
              <button type="button" className="btn btn-danger" disabled={busy} onClick={() => decideCover('REMOVIDA')}>
                Remover capa
              </button>
            </div>
          )}
          <div className="support-actions-row" role="group" aria-label="Status do chamado">
            <span className="support-actions-label">Status</span>
            {STATUSES.map((status) => (
              <button
                key={status}
                type="button"
                className={`chip ${chamado.status === status ? 'active' : ''}`}
                aria-pressed={chamado.status === status}
                disabled={busy || chamado.status === status}
                onClick={() =>
                  act(() => supportService.changeStatus(ticketId, status), 'Não foi possível mudar o status.')
                }
              >
                {SUPPORT_STATUS_LABEL[status]}
              </button>
            ))}
          </div>
        </section>
      )}

      <ol className="support-thread">
        {mensagens.map((mensagem) => (
          <li
            key={mensagem.id}
            className={`support-message ${mensagem.doSuporte ? 'support-message--team' : ''} ${
              mensagem.minha ? 'support-message--mine' : ''
            }`}
          >
            <p className="support-message-author">
              {mensagem.autorNome}
              <span className="support-message-date">{formatDate(mensagem.criadaEm)}</span>
            </p>
            <p className="support-message-text">{mensagem.texto}</p>
          </li>
        ))}
      </ol>

      <form className="support-reply" onSubmit={sendReply}>
        <label htmlFor={`supportReply${ticketId}`}>{central ? 'Responder como Equipe Arcana' : 'Responder'}</label>
        <textarea
          id={`supportReply${ticketId}`}
          rows={3}
          value={reply}
          maxLength={MESSAGE_LIMIT}
          onChange={(e) => setReply(e.target.value)}
          placeholder={
            chamado.status === 'RESOLVIDO' && !central
              ? 'Escrever de novo reabre o chamado.'
              : 'Escreva sua mensagem...'
          }
        />
        {actionError && (
          <p className="form-error" role="alert">
            {actionError}
          </p>
        )}
        <button type="submit" className="btn btn-primary" disabled={busy || !reply.trim()}>
          {busy ? 'Enviando...' : 'Enviar'}
        </button>
      </form>
    </article>
  );
}
