import { CSSProperties, Fragment, ReactNode, RefObject, useEffect, useLayoutEffect, useRef, useState } from 'react';
import Book, { BookOrigin, leatherForVolume, toRoman } from '../../components/releaseNotes/Book';
import { RELEASE_NOTES } from '../../releaseNotes';
import { releaseNotesService } from '../../services/releaseNotesService';
import './ReleaseNotes.css';

const POST_WIDTH = 22;
const BOARD_HEIGHT = 16;
const GREY_TONES = [
  '#2c2e31', '#3a3d42', '#4b4f55', '#5e6268', '#73777c', '#8b8e91',
  '#a3a5a7', '#bfbfbd', '#d6d3cc', '#686460', '#9a958d', '#c9c4b8',
];

interface ShelfSpine {
  kind: 'spine';
  width: number;
  heightRatio: number;
  tone: string;
  variant: number;
}

interface ShelfStack {
  kind: 'stack';
  width: number;
  layers: { tone: string; height: number; inset: number }[];
}

type ShelfItem = ShelfSpine | ShelfStack;

interface OpenedBook {
  index: number;
  origin: BookOrigin;
}

const pseudoRandom = (seed: number) => {
  const value = Math.sin(seed * 12.9898 + 78.233) * 43758.5453;
  return value - Math.floor(value);
};

const pick = <T,>(list: T[], seed: number) => list[Math.floor(pseudoRandom(seed) * list.length)];

const shelfItems = (bay: number, row: number, rowWidth: number): ShelfItem[] => {
  const items: ShelfItem[] = [];
  let used = 0;
  let index = 0;
  while (used < rowWidth + 40) {
    const seed = bay * 7919 + row * 613 + index * 31;
    if (pseudoRandom(seed + 3) < 0.06) {
      const width = 70 + pseudoRandom(seed + 5) * 45;
      const count = 3 + Math.floor(pseudoRandom(seed + 7) * 2);
      items.push({
        kind: 'stack',
        width,
        layers: Array.from({ length: count }, (_, layer) => ({
          tone: pick(GREY_TONES, seed + 11 + layer),
          height: 10 + pseudoRandom(seed + 13 + layer) * 6,
          inset: pseudoRandom(seed + 17 + layer) * 10,
        })),
      });
      used += width + 2;
    } else {
      const width = 16 + pseudoRandom(seed + 19) * 22;
      items.push({
        kind: 'spine',
        width,
        heightRatio: 0.66 + pseudoRandom(seed + 23) * 0.3,
        tone: pick(GREY_TONES, seed + 29),
        variant: Math.floor(pseudoRandom(seed + 37) * 5),
      });
      used += width + 1;
    }
    index += 1;
  }
  return items;
};

const useElementSize = (ref: RefObject<HTMLElement>) => {
  const [size, setSize] = useState({ width: 0, height: 0 });
  useLayoutEffect(() => {
    const element = ref.current;
    if (!element) return;
    const update = () => setSize({ width: element.clientWidth, height: element.clientHeight });
    update();
    const observer = new ResizeObserver(update);
    observer.observe(element);
    return () => observer.disconnect();
  }, [ref]);
  return size;
};

function UnavailableItem({ item }: { item: ShelfItem }) {
  if (item.kind === 'stack') {
    return (
      <span className="shelf-stack" style={{ width: item.width }} aria-hidden="true">
        {item.layers.map((layer, index) => (
          <span
            key={index}
            className="shelf-stack-book"
            style={{ '--tone': layer.tone, height: layer.height, marginLeft: layer.inset, marginRight: 8 - layer.inset / 2 } as CSSProperties}
          />
        ))}
      </span>
    );
  }
  return (
    <span
      className={`shelf-spine shelf-spine--v${item.variant}`}
      style={{ '--tone': item.tone, width: item.width, height: `${(item.heightRatio * 100).toFixed(1)}%` } as CSSProperties}
      aria-hidden="true"
    />
  );
}

export default function ReleaseNotesPage() {
  const [seenVersion, setSeenVersion] = useState<string | null>(null);
  const [loaded, setLoaded] = useState(false);
  const [opened, setOpened] = useState<OpenedBook | null>(null);
  const caseRef = useRef<HTMLDivElement>(null);
  const size = useElementSize(caseRef);

  useEffect(() => {
    releaseNotesService
      .lastSeen()
      .then(setSeenVersion)
      .catch(() => undefined)
      .finally(() => setLoaded(true));
  }, []);

  const seenIndex = seenVersion === null ? -1 : RELEASE_NOTES.findIndex((notes) => notes.version === seenVersion);
  const isUnread = (index: number) => loaded && (seenIndex === -1 || index < seenIndex);
  const volumeOf = (index: number) => RELEASE_NOTES.length - index;

  const openBook = (index: number, spine: HTMLElement) => {
    const rect = spine.getBoundingClientRect();
    setOpened({ index, origin: { left: rect.left, top: rect.top, width: rect.width, height: rect.height } });
    if (isUnread(index)) {
      const version = RELEASE_NOTES[index].version;
      setSeenVersion(version);
      releaseNotesService.markSeen(version).catch(() => undefined);
    }
  };

  const bays = Math.min(5, Math.max(1, Math.round(size.width / 460)));
  const rows = Math.min(6, Math.max(2, Math.round(size.height / 215)));
  const bayWidth = Math.max(0, (size.width - POST_WIDTH * (bays + 1)) / bays);
  const rowHeight = size.height / rows;
  const featuredBay = Math.floor(bays / 2);
  const featuredRow = Math.min(1, rows - 1);

  const availableBooks = RELEASE_NOTES.map((_, index) => index)
    .reverse()
    .map((index) => {
      const notes = RELEASE_NOTES[index];
      const volume = volumeOf(index);
      const unread = isUnread(index);
      return (
        <button
          key={notes.version}
          type="button"
          className={`library-book ${unread ? 'is-unread' : ''} ${opened?.index === index ? 'is-out' : ''}`}
          style={{ '--spine': leatherForVolume(volume) } as CSSProperties}
          onClick={(event) => openBook(index, event.currentTarget)}
          aria-label={`Abrir ${notes.capa}, volume ${toRoman(volume)}, versão ${notes.version}${unread ? ', com novidades' : ''}`}
        >
          <span className="library-book-band" aria-hidden="true" />
          <span className="library-book-title">{notes.capa}</span>
          <span className="library-book-volume" aria-hidden="true">
            {toRoman(volume)}
          </span>
          <span className="library-book-band" aria-hidden="true" />
          {unread && <span className="library-book-ribbon" aria-hidden="true" />}
        </button>
      );
    });

  const rowContent = (bay: number, row: number): ReactNode => {
    const items = shelfItems(bay, row, bayWidth).map((item, index) => (
      <UnavailableItem key={`${bay}-${row}-${index}`} item={item} />
    ));
    if (bay === featuredBay && row === featuredRow) {
      return [...items.slice(0, 3), ...availableBooks, ...items.slice(3)];
    }
    return items;
  };

  return (
    <section className="library" aria-labelledby="library-title">
      <header className="library-crown">
        <div className="library-plaque">
          <h1 id="library-title">Notas de atualização</h1>
          <p>Os livros coloridos podem ser lidos. Os cinzentos ainda não foram escritos.</p>
        </div>
      </header>

      <div ref={caseRef} className="library-case">
        {size.width > 0 && size.height > 0 && (
          <div
            className="library-frame"
            style={{ '--row-h': `${rowHeight}px`, '--post-w': `${POST_WIDTH}px`, '--board-h': `${BOARD_HEIGHT}px` } as CSSProperties}
          >
            {Array.from({ length: bays }, (_, bay) => (
              <Fragment key={bay}>
                <div className="library-post" aria-hidden="true" />
                <div className="library-bay" style={{ width: bayWidth }}>
                  {Array.from({ length: rows }, (_, row) => (
                    <div className="library-row" key={row}>
                      <div className="library-row-books">{rowContent(bay, row)}</div>
                      <div className="library-board" aria-hidden="true" />
                    </div>
                  ))}
                </div>
              </Fragment>
            ))}
            <div className="library-post" aria-hidden="true" />
          </div>
        )}
      </div>

      {opened && (
        <Book
          notes={RELEASE_NOTES[opened.index]}
          volume={volumeOf(opened.index)}
          origin={opened.origin}
          onClose={() => setOpened(null)}
        />
      )}
    </section>
  );
}
