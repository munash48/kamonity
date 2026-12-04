import { describe, expect, it } from 'vitest';
import { insertTextAtSelection } from './PostComposer';

describe('insertTextAtSelection', () => {
  it('inserts an emoji at the selected cursor position and returns the new caret', () => {
    expect(insertTextAtSelection('Hi', 1, 1, '😀')).toEqual({ text: 'H😀i', caret: 3 });
  });

  it('replaces selected text with inserted text', () => {
    expect(insertTextAtSelection('Hello world', 6, 11, '🌍')).toEqual({ text: 'Hello 🌍', caret: 8 });
  });

  it('rejects an insertion that exceeds the composer limit', () => {
    expect(insertTextAtSelection('post', 4, 4, '!', 4)).toBeNull();
  });
});
