import test from 'node:test';
import assert from 'node:assert/strict';
import { createSseParser } from '../src/app/core/sse-parser.mjs';

test('reconstitue des événements fragmentés à chaque caractère, y compris CRLF', () => {
  const events = []; const parser = createSseParser(event => events.push(event));
  for (const char of ': heartbeat\r\nevent: token\r\ndata: {"token":"Révision "}\r\n\r\nevent: done\ndata: {}\n\n') parser.feed(char);
  parser.finish();
  assert.deepEqual(events, [{ event: 'token', data: '{"token":"Révision "}' }, { event: 'done', data: '{}' }]);
});
test('regroupe les lignes data et ne livre pas un événement tronqué', () => {
  const events = []; const parser = createSseParser(event => events.push(event));
  parser.feed('data: première\ndata: seconde\n\nevent: token\ndata: incomplète'); parser.finish();
  assert.deepEqual(events, [{ event: 'message', data: 'première\nseconde' }]);
});
test('conserve les espaces faisant partie du token', () => {
  const events = []; const parser = createSseParser(event => events.push(event));
  parser.feed('event: token\ndata: {"token":"mot "}\n\n');
  assert.equal(JSON.parse(events[0].data).token, 'mot ');
});
