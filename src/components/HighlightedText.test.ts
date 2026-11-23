import { describe, expect, it } from 'vitest';
import { splitHashtags } from './HighlightedText';

describe('splitHashtags', () => {
  it('marks ASCII hashtags in any text position', () => {
    expect(splitHashtags('Hello #KOMMUNITY, welcome to #community!')).toEqual([
      { text: 'Hello ', hashtag: false },
      { text: '#KOMMUNITY', hashtag: true },
      { text: ', welcome to ', hashtag: false },
      { text: '#community', hashtag: true },
      { text: '!', hashtag: false },
    ]);
  });

  it('supports Unicode hashtag words and keeps email fragments unmarked', () => {
    expect(splitHashtags('Kampala #Uganda🇺🇬 café#not-a-tag name#tag')).toEqual([
      { text: 'Kampala ', hashtag: false },
      { text: '#Uganda', hashtag: true },
      { text: '🇺🇬 café#not-a-tag name#tag', hashtag: false },
    ]);
  });

  it('leaves text unchanged when no hashtag exists', () => {
    expect(splitHashtags('No tags here')).toEqual([{ text: 'No tags here', hashtag: false }]);
  });
});
