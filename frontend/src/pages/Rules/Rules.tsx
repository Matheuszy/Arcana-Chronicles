import { Link } from 'react-router-dom';
import { useSession } from '../../context/SessionContext';
import { CONSEQUENCES, REPORTING_STEPS, RULE_SECTIONS, RULES_UPDATED_AT } from './rulesContent';
import './Rules.css';

export default function Rules() {
  const { userId } = useSession();

  return (
    <section className="page rules-page">
      <header className="page-head">
        <div>
          <p className="eyebrow">Código de conduta</p>
          <h1>Regras da estalagem</h1>
          <p className="muted rules-intro">
            O Arcana é um lugar para contar histórias juntos. Estas regras valem para todo mundo e para tudo o que
            aparece no app: chat, nomes, fichas, mesas, capas e imagens.
          </p>
        </div>
      </header>

      <ol className="rules-list">
        {RULE_SECTIONS.map((section) => (
          <li key={section.title} className="card rules-card">
            <h2>{section.title}</h2>
            <ul>
              {section.items.map((item) => (
                <li key={item}>{item}</li>
              ))}
            </ul>
          </li>
        ))}
      </ol>

      <section className="card rules-card" aria-labelledby="rulesReporting">
        <h2 id="rulesReporting">Como denunciar</h2>
        <ul>
          {REPORTING_STEPS.map((step) => (
            <li key={step}>{step}</li>
          ))}
        </ul>
        {userId && (
          <Link to="/suporte" className="btn btn-ghost rules-support">
            Abrir o Suporte
          </Link>
        )}
      </section>

      <p className="rules-caution" role="note">
        {CONSEQUENCES}
      </p>
      <p className="muted rules-updated">Atualizadas em {RULES_UPDATED_AT}.</p>
    </section>
  );
}
