import { FormEvent, useState } from 'react';
import Select from '../../components/ui/Select';
import { supportService } from '../../services/supportService';
import { NewSupportTicket, SUPPORT_CATEGORY_LABEL, SupportTicketDetail } from '../../types/support';

type FormCategory = NewSupportTicket['categoria'];

const CATEGORIES: FormCategory[] = ['BUG', 'DENUNCIA_USUARIO', 'SUGESTAO', 'OUTRO'];
const SUBJECT_LIMIT = 120;
const MESSAGE_LIMIT = 2000;

interface NewTicketFormProps {
  onCreated: (ticket: SupportTicketDetail) => void;
  onCancel: () => void;
}

export default function NewTicketForm({ onCreated, onCancel }: NewTicketFormProps) {
  const [categoria, setCategoria] = useState<FormCategory | ''>('');
  const [assunto, setAssunto] = useState('');
  const [mensagem, setMensagem] = useState('');
  const [sending, setSending] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const ready = categoria !== '' && assunto.trim() !== '' && mensagem.trim() !== '';

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    if (categoria === '' || !ready) return;
    setSending(true);
    setError(null);
    try {
      onCreated(await supportService.open({ categoria, assunto: assunto.trim(), mensagem: mensagem.trim() }));
    } catch (e: unknown) {
      setError(e instanceof Error ? e.message : 'Não foi possível abrir o chamado.');
    } finally {
      setSending(false);
    }
  };

  return (
    <form className="support-new contract" onSubmit={submit}>
      <h2>Novo chamado</h2>
      <Select
        label="Categoria"
        value={categoria}
        placeholder="Escolha o tipo de chamado"
        options={CATEGORIES.map((value) => ({ value, label: SUPPORT_CATEGORY_LABEL[value] }))}
        onChange={setCategoria}
        required
      />
      <div className="field">
        <label htmlFor="supportSubject">Assunto</label>
        <input
          id="supportSubject"
          type="text"
          value={assunto}
          maxLength={SUBJECT_LIMIT}
          onChange={(e) => setAssunto(e.target.value)}
          placeholder="Resuma em poucas palavras"
        />
      </div>
      <div className="field">
        <label htmlFor="supportMessage">Mensagem</label>
        <textarea
          id="supportMessage"
          rows={5}
          value={mensagem}
          maxLength={MESSAGE_LIMIT}
          onChange={(e) => setMensagem(e.target.value)}
          placeholder="Conte o que aconteceu, onde e, se der, como repetir."
        />
        <span className="support-counter">{mensagem.length}/{MESSAGE_LIMIT}</span>
      </div>
      {error && (
        <p className="form-error" role="alert">
          {error}
        </p>
      )}
      <div className="support-form-actions">
        <button type="submit" className="btn btn-primary" disabled={!ready || sending}>
          {sending ? 'Enviando...' : 'Enviar chamado'}
        </button>
        <button type="button" className="btn btn-ghost" onClick={onCancel} disabled={sending}>
          Cancelar
        </button>
      </div>
    </form>
  );
}
