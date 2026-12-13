export interface ShrinkOptions {
  maxSide: number;
  maxBytes: number;
  background?: string;
}

const QUALITY_STEPS = [0.85, 0.7, 0.55];

const toBlob = (canvas: HTMLCanvasElement, type: string, quality: number) =>
  new Promise<Blob | null>((resolve) => canvas.toBlob(resolve, type, quality));

export async function shrinkImage(file: File, { maxSide, maxBytes, background }: ShrinkOptions): Promise<Blob> {
  if (!file.type.startsWith('image/')) {
    throw new Error('Escolha um arquivo de imagem.');
  }
  let bitmap: ImageBitmap;
  try {
    bitmap = await createImageBitmap(file);
  } catch {
    throw new Error('Não foi possível ler esta imagem. Tente uma em JPEG, PNG ou WebP.');
  }
  const scale = Math.min(1, maxSide / Math.max(bitmap.width, bitmap.height));
  const canvas = document.createElement('canvas');
  canvas.width = Math.max(1, Math.round(bitmap.width * scale));
  canvas.height = Math.max(1, Math.round(bitmap.height * scale));
  const context = canvas.getContext('2d');
  if (!context) {
    bitmap.close();
    throw new Error('Seu navegador não conseguiu preparar a imagem.');
  }
  if (background) {
    context.fillStyle = background;
    context.fillRect(0, 0, canvas.width, canvas.height);
  }
  context.drawImage(bitmap, 0, 0, canvas.width, canvas.height);
  bitmap.close();
  for (const quality of QUALITY_STEPS) {
    const webp = await toBlob(canvas, 'image/webp', quality);
    const image = webp?.type === 'image/webp' ? webp : await toBlob(canvas, 'image/jpeg', quality);
    if (image && image.size <= maxBytes) return image;
  }
  throw new Error('A imagem continuou grande demais mesmo reduzida. Tente outra.');
}
