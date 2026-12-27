interface SrdAttributionProps {
  conteudo: string;
}

export default function SrdAttribution({ conteudo }: SrdAttributionProps) {
  return (
    <div className="muted-hint srd-attribution">
      <p>
        Ao digitar o nome, o app sugere {conteudo} do SRD 5.2, traduzidos para o português pelo Arcana. Todos os
        campos podem ser editados, e as alterações ficam só nesta ficha.
      </p>
      <p lang="en">
        This work includes material from the System Reference Document 5.2 (&quot;SRD 5.2&quot;) by Wizards of the
        Coast LLC, available at{' '}
        <a href="https://www.dndbeyond.com/srd" target="_blank" rel="noreferrer">
          https://www.dndbeyond.com/srd
        </a>
        . The SRD 5.2 is licensed under the Creative Commons Attribution 4.0 International License, available at{' '}
        <a href="https://creativecommons.org/licenses/by/4.0/legalcode" target="_blank" rel="noreferrer">
          https://creativecommons.org/licenses/by/4.0/legalcode
        </a>
        .
      </p>
    </div>
  );
}
