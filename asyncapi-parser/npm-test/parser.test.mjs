// Public API of @asyncapi/parser-kmp, on the assembled package (`:asyncapi-parser:npmTest`).
import assert from 'node:assert/strict';
import { createServer } from 'node:http';
import { dirname, join } from 'node:path';
import { test } from 'node:test';
import { fileURLToPath } from 'node:url';
import { Parser, fromFile, fromURL, parse, validate } from '../build/npm/index.mjs';

const inputs = join(dirname(fileURLToPath(import.meta.url)), '../../testing/oracle/inputs/asyncapi');
const ids = (items) => [...items].map((item) => item.id());

const orders = `
asyncapi: 3.0.0
info: { title: Orders, version: 1.0.0, tags: [{ name: shop }], x-owner: team-a }
defaultContentType: application/json
servers:
  kafka: { host: 'broker:9092', protocol: kafka }
  ws: { host: example.com, pathname: /ws, protocol: wss }
channels:
  orders:
    address: orders.{region}
    servers: [{ $ref: '#/servers/kafka' }]
    parameters: { region: { description: Region } }
    bindings: { kafka: { partitions: 3, bindingVersion: 0.5.0 } }
    messages:
      OrderCreated: { $ref: '#/components/messages/OrderCreated' }
      OrderCancelled: { payload: { type: string } }
  replies:
    messages: { Ack: { payload: { type: string } } }
operations:
  publishOrder:
    action: send
    channel: { $ref: '#/channels/orders' }
    messages: [{ $ref: '#/channels/orders/messages/OrderCreated' }]
    reply: { channel: { $ref: '#/channels/replies' } }
  onOrder:
    action: receive
    channel: { $ref: '#/channels/orders' }
components:
  messages:
    OrderCreated:
      name: order-created
      payload: { $ref: '#/components/schemas/Order' }
  schemas:
    Order:
      type: object
      required: [id]
      properties:
        id: { type: string, minLength: 3 }
        parent: { $ref: '#/components/schemas/Order' }
        constructor: { type: array, items: { type: number } }
`;

test('navigates a 3.x document', async () => {
  const { document, diagnostics } = await new Parser().parse(orders);
  assert.deepEqual(diagnostics.filter((d) => d.severity === 0), []);
  assert.equal(document.version(), '3.0.0');
  assert.equal(document.info().title(), 'Orders');
  assert.equal(document.info().tags().get('shop').name(), 'shop');
  assert.equal(document.info().extensions().get('x-owner').value(), 'team-a');
  assert.deepEqual(ids(document.servers()), ['kafka', 'ws']);
  assert.equal(document.servers().get('ws').url(), 'wss://example.com/ws');
  assert.deepEqual(ids(document.channels()), ['orders', 'replies']);

  const channel = document.channels().get('orders');
  assert.equal(channel.address(), 'orders.{region}');
  assert.equal(channel.jsonPath(), '/channels/orders');
  assert.deepEqual(ids(channel.servers()), ['kafka']);
  assert.deepEqual(ids(document.channels().get('replies').servers()), ['kafka', 'ws']);
  assert.deepEqual(ids(channel.operations()), ['publishOrder', 'onOrder']);
  assert.equal(channel.parameters().get('region').description(), 'Region');
  const binding = channel.bindings().get('kafka');
  assert.deepEqual([binding.protocol(), binding.version(), binding.value()], ['kafka', '0.5.0', { partitions: 3 }]);
});

test('follows operations, messages and replies in both directions', async () => {
  const { document } = await parse(orders);
  const [send] = document.operations().filterBySend();
  assert.equal(send.id(), 'publishOrder');
  assert.ok(send.isSend() && !send.isReceive());
  assert.deepEqual(ids(send.channels()), ['orders']);
  assert.deepEqual(ids(send.messages()), ['OrderCreated']);
  assert.equal(send.reply().channel().id(), 'replies');
  assert.deepEqual(ids(send.reply().messages()), ['Ack']);
  assert.deepEqual(ids(document.operations().filterByReceive()[0].messages()), ['OrderCreated', 'OrderCancelled']);

  const created = document.messages().get('OrderCreated');
  assert.equal(created.name(), 'order-created');
  assert.equal(created.contentType(), 'application/json');
  assert.deepEqual(ids(created.operations()), ['publishOrder', 'onOrder']);
  assert.deepEqual(ids(created.channels()), ['orders']);
  assert.deepEqual(ids(document.messages().filterBySend()), ['OrderCreated']);
  assert.equal(document.allMessages().length, 3, 'a component message used by a channel counts once');
});

test('exposes payloads as schemas, circular ones included', async () => {
  const { document } = await parse(orders);
  const order = document.messages().get('OrderCreated').payload();
  assert.equal(order.type(), 'object');
  assert.deepEqual(order.required(), ['id']);
  assert.deepEqual(Object.keys(order.properties()), ['id', 'parent', 'constructor']);
  assert.equal(order.property('id').keyword('minLength'), 3);
  assert.equal(order.property('constructor').items().type(), 'number');
  assert.equal(order.property('toString'), undefined);
  assert.equal(order.property('parent').json(), order.json());
  assert.equal(document.components().schemas().get('Order').json(), order.json());
  assert.ok(!order.isBooleanSchema());
});

test('converts Avro payloads and keeps the original', async () => {
  const { document, diagnostics } = await parse({
    asyncapi: '3.0.0',
    info: { title: 'Avro', version: '1.0.0' },
    channels: { users: { messages: { User: { payload: {
      schemaFormat: 'application/vnd.apache.avro;version=1.9.0',
      schema: { type: 'record', name: 'User', namespace: 'com.acme', fields: [{ name: 'age', type: 'int' }] },
    } } } } },
  });
  assert.deepEqual(diagnostics, []);
  const message = document.messages().get('User');
  assert.equal(message.schemaFormat(), 'application/vnd.apache.avro;version=1.9.0');
  assert.equal(message.payload().property('age').type(), 'integer');
  assert.equal(message.payload().original().namespace, 'com.acme');
});

test('reports located diagnostics and no document for an invalid input', async () => {
  const { document, diagnostics } = await parse('asyncapi: 3.0.0\ninfo:\n  title: 1\n  version: 1.0.0\n');
  assert.equal(document, undefined);
  const error = diagnostics.find((d) => d.path.join('/') === 'info/title');
  assert.equal(error.severity, 0);
  assert.equal(error.range.start.line, 2);
  assert.deepEqual(await validate('asyncapi: 3.0.0\ninfo:\n  title: 1\n  version: 1.0.0\n'), diagnostics);
  assert.equal((await parse('a: [')).diagnostics[0].severity, 0);
});

test('2.x documents: version, info and json only', async () => {
  const { document } = await parse({ asyncapi: '2.6.0', id: 'urn:x', info: { title: 'Old', version: '1' }, channels: { a: {} } });
  assert.equal(document.info().title(), 'Old');
  assert.equal(document.info().id(), 'urn:x');
  assert.deepEqual(Object.keys(document.json('channels')), ['a']);
  assert.throws(() => document.channels(), /3\.x/);
});

test('reads files and URLs', async () => {
  const file = join(inputs, 'streetlights-kafka.yml');
  const fromDisk = await fromFile(new Parser(), file).parse();
  assert.equal(fromDisk.document.info().title(), 'Streetlights Kafka API');

  const server = createServer((request, response) => {
    if (request.url === '/asyncapi.yml') response.end(orders.replaceAll("'#/components/schemas/Order'", "'schemas/order.yml'"));
    else if (request.url === '/schemas/order.yml') response.end('type: object\ntitle: Remote');
    else response.writeHead(404).end();
  });
  await new Promise((done) => server.listen(0, '127.0.0.1', done));
  try {
    const base = `http://127.0.0.1:${server.address().port}`;
    const { document } = await fromURL(new Parser(), `${base}/asyncapi.yml`).parse();
    assert.equal(document.messages().get('OrderCreated').payload().title(), 'Remote');
    await assert.rejects(fromURL(new Parser(), `${base}/nope`).parse(), /HTTP 404/);
  } finally {
    server.close();
    server.closeAllConnections();
  }
});
