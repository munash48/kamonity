import type { ReactNode } from 'react';

type TextSegment = { text: string; hashtag: boolean };

export function splitHashtags(text: string): TextSegment[] {
  const segments: TextSegment[] = [];
  const expression = /(^|[^\p{L}\p{N}_])(#[\p{L}\p{N}_-]+)/gu;
  let cursor = 0;
  for (const match of text.matchAll(expression)) {
    const start = match.index ?? 0;
    const prefix = match[1] ?? '';
    const hashtag = match[2] ?? '';
    const hashtagStart = start + prefix.length;
    if (hashtagStart > cursor) segments.push({ text: text.slice(cursor, hashtagStart), hashtag: false });
    segments.push({ text: hashtag, hashtag: true });
    cursor = hashtagStart + hashtag.length;
  }
  if (cursor < text.length) segments.push({ text: text.slice(cursor), hashtag: false });
  return segments.length ? segments : [{ text, hashtag: false }];
}

function highlightSearch(text: string, query: string): ReactNode[] {
  const term = query.trim();
  if (!term) return [text];
  const escaped = term.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const expression = new RegExp(`(${escaped})`, 'giu');
  return text.split(expression).map((part, index) =>
    part.toLowerCase() === term.toLowerCase()
      ? <mark key={index} className="search-highlight">{part}</mark>
      : part,
  );
}

export function HighlightedText({ text, query = '' }: { text: string; query?: string }) {
  return <>{splitHashtags(text).map((segment, index) =>
    segment.hashtag
      ? <mark key={index} className="hashtag-highlight">{segment.text}</mark>
      : <span key={index}>{highlightSearch(segment.text, query)}</span>,
  )}</>;
}
