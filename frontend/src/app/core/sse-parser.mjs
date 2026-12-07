/** Parses event-stream chunks without assuming that a network chunk ends on a line. */
export function createSseParser(onEvent) {
  let buffer = '';
  let event = 'message';
  let lines = [];
  let skipLf = false;
  const line = value => {
    if (value === '') {
      if (lines.length) onEvent({ event, data: lines.join('\n') });
      event = 'message'; lines = [];
      return;
    }
    if (value.startsWith(':')) return;
    const colon = value.indexOf(':');
    const field = colon < 0 ? value : value.slice(0, colon);
    let content = colon < 0 ? '' : value.slice(colon + 1);
    if (content.startsWith(' ')) content = content.slice(1);
    if (field === 'event') event = content || 'message';
    if (field === 'data') lines.push(content);
  };
  return {
    feed(chunk) {
      for (const character of chunk) {
        if (skipLf) { skipLf = false; if (character === '\n') continue; }
        if (character === '\r' || character === '\n') {
          line(buffer); buffer = ''; skipLf = character === '\r';
        } else buffer += character;
      }
    },
    finish() { if (buffer) { line(buffer); buffer = ''; } }
  };
}
