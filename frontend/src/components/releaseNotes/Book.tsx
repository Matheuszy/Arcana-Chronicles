import { CSSProperties, ReactNode, useEffect, useLayoutEffect, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { FlipState, PageFlip } from 'page-flip';
import { ReleaseNotes } from '../../releaseNotes';
import './Book.css';

export interface BookOrigin {
  left: number;
  top: number;
  width: number;
  height: number;
}

interface BookProps {
  notes: ReleaseNotes;
  volume: number;
  origin?: BookOrigin | null;
  closeLabel?: string;
  onClose: () => void;
}

type TomePage =
  | { kind: 'title' }
  | { kind: 'prologue'; paragraphs: string[] }
  | { kind: 'chapter'; numeral: string; title: string; paragraphs: string[] }
  | { kind: 'epilogue'; text: string }
  | { kind: 'blank' };

interface Sheet {
  key: string;
  hard: boolean;
  content: ReactNode;
}

const LEATHERS = ['#7a2318', '#1f4d3a', '#3a2a6b', '#6b4a12', '#1d3f5c'];
const ARRIVAL_MS = 1500;
const LEAVING_MS = 320;
const PAGE_RATIO = 1.42;

const ROMAN: [number, string][] = [
  [1000, 'M'], [900, 'CM'], [500, 'D'], [400, 'CD'], [100, 'C'], [90, 'XC'],
  [50, 'L'], [40, 'XL'], [10, 'X'], [9, 'IX'], [5, 'V'], [4, 'IV'], [1, 'I'],
];

export const toRoman = (value: number) => {
  let rest = value;
  return ROMAN.reduce((text, [amount, symbol]) => {
    let result = text;
    while (rest >= amount) {
      result += symbol;
      rest -= amount;
    }
    return result;
  }, '');
};

export const leatherForVolume = (volume: number) => LEATHERS[(volume - 1) % LEATHERS.length];

const formatDate = (date: string) =>
  new Date(`${date}T12:00:00`).toLocaleDateString('pt-BR', { day: 'numeric', month: 'long', year: 'numeric' });

const prefersReducedMotion = () => window.matchMedia('(prefers-reduced-motion: reduce)').matches;

const isSingleColumn = () => window.matchMedia('(max-width: 720px)').matches;

const computePageSize = (singleColumn: boolean) => {
  const maxHeight = Math.min(window.innerHeight * 0.74, 620);
  const maxWidth = singleColumn ? window.innerWidth * 0.9 : Math.min(window.innerWidth * 0.44, 430);
  const width = Math.floor(Math.min(maxWidth, maxHeight / PAGE_RATIO));
  return { width, height: Math.floor(width * PAGE_RATIO) };
};

const buildPages = (notes: ReleaseNotes): TomePage[] => [
  { kind: 'title' },
  { kind: 'prologue', paragraphs: notes.prologue },
  ...notes.chapters.map((chapter, index): TomePage => ({
    kind: 'chapter',
    numeral: toRoman(index + 1),
    title: chapter.title,
    paragraphs: chapter.paragraphs,
  })),
  { kind: 'epilogue', text: notes.epilogue },
];

function Paragraphs({ paragraphs }: { paragraphs: string[] }) {
  return (
    <>
      {paragraphs.map((text, index) => (
        <p key={index} className={`tome-paragraph ${index === 0 ? 'tome-paragraph--lead' : ''}`}>
          {text}
        </p>
      ))}
    </>
  );
}

function PageContent({ page, notes, volume }: { page: TomePage; notes: ReleaseNotes; volume: number }) {
  switch (page.kind) {
    case 'title':
      return (
        <div className="tome-title-page">
          <p className="tome-kicker">Crônicas da Guilda Arcana</p>
          <span className="tome-flourish" aria-hidden="true">❦</span>
          <h2 className="tome-book-title">{notes.capa}</h2>
          <p className="tome-subtitle">{notes.title}</p>
          <span className="tome-rule" aria-hidden="true" />
          <p className="tome-imprint">
            Volume {toRoman(volume)} · Versão {notes.version}
          </p>
          <p className="tome-imprint">{formatDate(notes.date)}</p>
        </div>
      );
    case 'prologue':
      return (
        <article className="tome-text">
          <p className="tome-chapter-label">Prólogo</p>
          <Paragraphs paragraphs={page.paragraphs} />
        </article>
      );
    case 'chapter':
      return (
        <article className="tome-text">
          <p className="tome-chapter-label">Capítulo {page.numeral}</p>
          <h3 className="tome-chapter-title">{page.title}</h3>
          <Paragraphs paragraphs={page.paragraphs} />
        </article>
      );
    case 'epilogue':
      return (
        <div className="tome-epilogue">
          <p className="tome-chapter-label">Epílogo</p>
          <p className="tome-paragraph tome-paragraph--closing">{page.text}</p>
          <p className="tome-signature">— O mestre da Guilda Arcana</p>
          <span className="tome-seal" aria-hidden="true">✦</span>
        </div>
      );
    default:
      return (
        <span className="tome-blank" aria-hidden="true">
          ❦
        </span>
      );
  }
}

function Cover({ notes, volume }: { notes: ReleaseNotes; volume: number }) {
  return (
    <div className="tome-cover-art">
      <span className="tome-cover-corner tome-cover-corner--tl" aria-hidden="true" />
      <span className="tome-cover-corner tome-cover-corner--tr" aria-hidden="true" />
      <span className="tome-cover-corner tome-cover-corner--bl" aria-hidden="true" />
      <span className="tome-cover-corner tome-cover-corner--br" aria-hidden="true" />
      <p className="tome-cover-kicker">Volume {toRoman(volume)}</p>
      <span className="tome-cover-emblem" aria-hidden="true">✦</span>
      <p className="tome-cover-title">{notes.capa}</p>
      <span className="tome-cover-rule" aria-hidden="true" />
      <p className="tome-cover-footer">Guilda Arcana</p>
    </div>
  );
}

function BackCover() {
  return (
    <div className="tome-cover-art tome-cover-art--back">
      <span className="tome-cover-emblem" aria-hidden="true">✦</span>
    </div>
  );
}

function Endpaper({ side }: { side: 'left' | 'right' }) {
  return (
    <div className={`tome-endpaper-page tome-endpaper-page--${side}`}>
      <div className="tome-endpaper" />
    </div>
  );
}

const buildSheets = (notes: ReleaseNotes, volume: number, singleColumn: boolean): Sheet[] => {
  const pages = buildPages(notes);
  if (!singleColumn && pages.length % 2 === 1) pages.push({ kind: 'blank' });
  const content = pages.map((page, index): Sheet => {
    const side = !singleColumn && index % 2 === 1 ? 'left' : 'right';
    return {
      key: `pagina-${index}`,
      hard: false,
      content: (
        <div className={`tome-page tome-page--${side}`}>
          <div className="tome-page-body">
            <PageContent page={page} notes={notes} volume={volume} />
          </div>
          {page.kind !== 'title' && page.kind !== 'blank' && <span className="tome-folio">{index + 1}</span>}
        </div>
      ),
    };
  });
  const front: Sheet = { key: 'capa', hard: true, content: <Cover notes={notes} volume={volume} /> };
  const back: Sheet = { key: 'contracapa', hard: true, content: <BackCover /> };
  if (singleColumn) return [front, ...content, back];
  return [
    front,
    { key: 'guarda-inicial', hard: true, content: <Endpaper side="left" /> },
    ...content,
    { key: 'guarda-final', hard: true, content: <Endpaper side="right" /> },
    back,
  ];
};

export default function Book({ notes, volume, origin = null, closeLabel = 'Fechar livro', onClose }: BookProps) {
  const [singleColumn] = useState(isSingleColumn);
  const [reducedMotion] = useState(prefersReducedMotion);
  const [pageSize] = useState(() => computePageSize(singleColumn));
  const [sheets] = useState(() => buildSheets(notes, volume, singleColumn));
  const [sheetNodes] = useState(() =>
    sheets.map((sheet) => {
      const node = document.createElement('div');
      node.className = sheet.hard ? 'tome-sheet tome-sheet--hard' : 'tome-sheet';
      if (sheet.hard) node.dataset.density = 'hard';
      return node;
    }),
  );
  const [pageIndex, setPageIndex] = useState(0);
  const [flipState, setFlipState] = useState<FlipState>('read');
  const [arrived, setArrived] = useState(reducedMotion);
  const [leaving, setLeaving] = useState(false);
  const flightRef = useRef<HTMLDivElement>(null);
  const mountRef = useRef<HTMLDivElement>(null);
  const dialogRef = useRef<HTMLDivElement>(null);
  const pageFlipRef = useRef<PageFlip | null>(null);

  const lastIndex = sheets.length - 1;
  const contentCount = sheets.filter((sheet) => !sheet.hard).length;
  const bookWidth = singleColumn ? pageSize.width : pageSize.width * 2;
  const resting = flipState === 'read';
  const closedFront = !singleColumn && pageIndex === 0 && resting;
  const closedBack = !singleColumn && pageIndex === lastIndex && resting;

  useEffect(() => {
    const mount = mountRef.current;
    if (!mount) return;
    const host = document.createElement('div');
    host.style.width = `${bookWidth}px`;
    host.style.height = `${pageSize.height}px`;
    mount.appendChild(host);
    const pageFlip = new PageFlip(host, {
      width: pageSize.width,
      height: pageSize.height,
      size: 'fixed',
      showCover: true,
      usePortrait: true,
      autoSize: false,
      drawShadow: true,
      maxShadowOpacity: 0.6,
      flippingTime: 1000,
      showPageCorners: true,
      mobileScrollSupport: false,
      startZIndex: 0,
      startPage: 0,
    });
    pageFlip.loadFromHTML(sheetNodes);
    pageFlip.on('flip', (event) => setPageIndex(event.data));
    pageFlip.on('changeState', (event) => setFlipState(event.data));
    pageFlipRef.current = pageFlip;
    return () => {
      pageFlipRef.current = null;
      pageFlip.destroy();
    };
  }, [sheetNodes, bookWidth, pageSize]);

  useLayoutEffect(() => {
    if (arrived) return;
    const flight = flightRef.current;
    if (!flight) return;
    const target = flight.getBoundingClientRect();
    const centerX = target.left + target.width / 2;
    const centerY = target.top + target.height / 2;
    let start: Keyframe[];
    if (origin) {
      const dx = origin.left + origin.width / 2 - centerX;
      const dy = origin.top + origin.height / 2 - centerY;
      const scale = Math.max(origin.height / pageSize.height, 0.2);
      start = [
        { transform: `translate3d(${dx}px, ${dy}px, 0) scale(${scale}) rotateY(82deg)`, opacity: 1 },
        {
          transform: `translate3d(${dx * 0.5}px, ${dy * 0.5 - 40}px, 240px) scale(${(scale + 1) / 2}) rotateY(64deg) rotateX(10deg)`,
          opacity: 1,
          offset: 0.35,
        },
      ];
    } else {
      start = [
        { transform: 'translate3d(0, 60vh, -900px) rotateX(55deg) rotateY(-50deg) rotateZ(-10deg)', opacity: 0 },
        { transform: 'translate3d(0, 10vh, 160px) rotateX(22deg) rotateY(-34deg) rotateZ(-4deg)', opacity: 1, offset: 0.5 },
      ];
    }
    const animation = flight.animate(
      [
        ...start,
        { transform: 'translate3d(0, -14px, 70px) rotateX(8deg) rotateY(-20deg)', opacity: 1, offset: 0.8 },
        { transform: 'none', opacity: 1 },
      ],
      { duration: ARRIVAL_MS, easing: 'cubic-bezier(0.22, 0.7, 0.2, 1)', fill: 'both' },
    );
    animation.onfinish = () => setArrived(true);
    return () => animation.cancel();
  }, [arrived, origin, pageSize]);

  useEffect(() => {
    if (!arrived) return;
    if (reducedMotion) {
      pageFlipRef.current?.turnToPage(1);
      setPageIndex(1);
      return;
    }
    const timer = window.setTimeout(() => pageFlipRef.current?.flipNext('bottom'), 250);
    return () => window.clearTimeout(timer);
  }, [arrived, reducedMotion]);

  useEffect(() => {
    if (!leaving) return;
    const timer = window.setTimeout(onClose, reducedMotion ? 0 : LEAVING_MS);
    return () => window.clearTimeout(timer);
  }, [leaving, onClose, reducedMotion]);

  useEffect(() => {
    dialogRef.current?.focus({ preventScroll: true });
    const overflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    return () => {
      document.body.style.overflow = overflow;
    };
  }, []);

  const next = () => pageFlipRef.current?.flipNext('bottom');
  const prev = () => pageFlipRef.current?.flipPrev('bottom');
  const close = () => setLeaving(true);

  useEffect(() => {
    const onKey = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setLeaving(true);
      if (event.key === 'ArrowRight') pageFlipRef.current?.flipNext('bottom');
      if (event.key === 'ArrowLeft') pageFlipRef.current?.flipPrev('bottom');
    };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, []);

  const visibleNumbers = (singleColumn ? [pageIndex] : [pageIndex - 1, pageIndex]).filter(
    (number) => number >= 1 && number <= contentCount,
  );
  const counter =
    pageIndex === 0
      ? 'Capa'
      : pageIndex >= lastIndex
        ? 'Contracapa'
        : visibleNumbers.length === 0
          ? 'Guarda'
          : `${visibleNumbers.length > 1 ? 'Páginas' : 'Página'} ${visibleNumbers.join('–')} de ${contentCount}`;

  const mountClass = ['tome-mount', closedFront ? 'is-closed-front' : '', closedBack ? 'is-closed-back' : ''].join(' ');

  return (
    <div
      ref={dialogRef}
      className={`tome-overlay ${leaving ? 'is-leaving' : ''}`}
      style={
        {
          '--leather': leatherForVolume(volume),
          '--page-w': `${pageSize.width}px`,
          '--page-h': `${pageSize.height}px`,
        } as CSSProperties
      }
      role="dialog"
      aria-modal="true"
      aria-label={`${notes.capa}, versão ${notes.version}`}
      tabIndex={-1}
    >
      <div className="tome-stage">
        <div ref={flightRef} className={`tome-flight ${singleColumn ? 'tome-flight--single' : ''}`} style={{ width: bookWidth }}>
          <div ref={mountRef} className={mountClass} style={{ width: bookWidth, height: pageSize.height }} />
          {!arrived && (
            <>
              <div className="tome-thickness tome-thickness--spine" aria-hidden="true" />
              <div className="tome-thickness tome-thickness--edge" aria-hidden="true" />
            </>
          )}
        </div>
      </div>

      <div className={`tome-controls ${arrived ? 'is-visible' : ''}`}>
        <button type="button" className="btn btn-ghost tome-nav" onClick={prev} disabled={pageIndex === 0}>
          ◂ Anterior
        </button>
        <span className="tome-counter" aria-live="polite">
          {counter}
        </span>
        <button type="button" className="btn btn-ghost tome-nav" onClick={next} disabled={pageIndex >= lastIndex}>
          Próxima ▸
        </button>
        <button type="button" className="btn btn-primary" onClick={close}>
          {closeLabel}
        </button>
      </div>

      {sheetNodes.map((node, index) => createPortal(sheets[index].content, node, sheets[index].key))}
    </div>
  );
}
