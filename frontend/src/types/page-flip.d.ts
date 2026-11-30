declare module 'page-flip' {
  export type FlipCorner = 'top' | 'bottom';
  export type FlipState = 'user_fold' | 'fold_corner' | 'flipping' | 'read';
  export type FlipOrientation = 'portrait' | 'landscape';

  export interface FlipSetting {
    width: number;
    height: number;
    size?: 'fixed' | 'stretch';
    minWidth?: number;
    maxWidth?: number;
    minHeight?: number;
    maxHeight?: number;
    drawShadow?: boolean;
    flippingTime?: number;
    usePortrait?: boolean;
    startZIndex?: number;
    autoSize?: boolean;
    maxShadowOpacity?: number;
    showCover?: boolean;
    mobileScrollSupport?: boolean;
    swipeDistance?: number;
    clickEventForward?: boolean;
    useMouseEvents?: boolean;
    showPageCorners?: boolean;
    disableFlipByClick?: boolean;
    startPage?: number;
  }

  export interface WidgetEvent<T> {
    data: T;
    object: PageFlip;
  }

  export class PageFlip {
    constructor(element: HTMLElement, setting: FlipSetting);
    loadFromHTML(items: HTMLElement[]): void;
    on(event: 'flip', callback: (event: WidgetEvent<number>) => void): PageFlip;
    on(event: 'changeState', callback: (event: WidgetEvent<FlipState>) => void): PageFlip;
    on(event: 'init', callback: (event: WidgetEvent<{ page: number; mode: FlipOrientation }>) => void): PageFlip;
    flipNext(corner?: FlipCorner): void;
    flipPrev(corner?: FlipCorner): void;
    flip(page: number, corner?: FlipCorner): void;
    turnToPage(page: number): void;
    getCurrentPageIndex(): number;
    getPageCount(): number;
    destroy(): void;
  }
}
