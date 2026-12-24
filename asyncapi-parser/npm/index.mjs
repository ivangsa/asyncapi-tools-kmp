// Public Node.js API of @asyncapi/parser-kmp. Method names follow the AsyncAPI Parser-API ("intent API",
// https://github.com/asyncapi/parser-api v3) as implemented by @asyncapi/parser 3.x; types and docs: index.d.ts.
import { readFile } from 'node:fs/promises';
import { resolve } from 'node:path';
import { pathToFileURL } from 'node:url';
import { parseDocument, validateDocument } from './lib/asyncapi-tools-kmp-asyncapi-parser.mjs';

const UNIQUE_ID = 'x-parser-unique-object-id';
const SCHEMA_ID = 'x-parser-schema-id';
const MESSAGE_NAME = 'x-parser-message-name';
const SEVERITY = { ERROR: 0, WARNING: 1 };

const entries = (value) => Object.entries(value ?? {});
const token = (key) => String(key).replace(/~/g, '~0').replace(/\//g, '~1');
const untoken = (key) => key.replace(/~1/g, '/').replace(/~0/g, '~');
const text = (input) => (typeof input === 'string' ? input : JSON.stringify(input));

function diagnostic({ code, severity, message, pointer, source, line, column }) {
  const out = {
    code,
    message,
    severity: SEVERITY[severity] ?? 0,
    path: pointer ? pointer.split('/').slice(1).map(untoken) : [],
  };
  if (source) out.source = source;
  if (line != null) out.range = { start: { line, character: column } };
  return out;
}

export class Parser {
  async parse(input, options = {}) {
    const { document, diagnostics } = await parseDocument(text(input), options.source);
    return {
      document: document ? new AsyncAPIDocument(document) : undefined,
      diagnostics: diagnostics.map(diagnostic),
    };
  }

  async validate(input, options = {}) {
    return (await validateDocument(text(input), options.source)).map(diagnostic);
  }
}

const shared = new Parser();
export const parse = (input, options) => shared.parse(input, options);
export const validate = (input, options) => shared.validate(input, options);

const from = (parser, source, load) => ({
  parse: async (options) => parser.parse(await load(), { source, ...options }),
  validate: async (options) => parser.validate(await load(), { source, ...options }),
});

export const fromFile = (parser, path) =>
  from(parser, pathToFileURL(resolve(path)).href, () => readFile(path, 'utf8'));

export const fromURL = (parser, url, init) =>
  from(parser, String(url), async () => {
    const response = await fetch(url, init);
    if (!response.ok) throw new Error(`GET ${url}: HTTP ${response.status}`);
    return response.text();
  });

// Collections ----------------------------------------------------------------------------------------------

/** Read-only list of models with lookup by id. */
class Collection {
  #items;

  constructor(items) { this.#items = items; }

  get length() { return this.#items.length; }
  all() { return [...this.#items]; }
  get(id) { return this.#items.find((item) => item.id() === id); }
  has(id) { return this.get(id) !== undefined; }
  isEmpty() { return this.length === 0; }
  filterBy(predicate) { return this.#items.filter(predicate); }
  map(fn) { return this.#items.map(fn); }
  forEach(fn) { this.#items.forEach(fn); }
  [Symbol.iterator]() { return this.#items[Symbol.iterator](); }
}

/** Channels, operations and messages: also by direction. */
class DirectedCollection extends Collection {
  filterBySend() { return this.filterBy((item) => actions(item).includes('send')); }
  filterByReceive() { return this.filterBy((item) => actions(item).includes('receive')); }
}

const actions = (item) => (item instanceof Operation ? [item.action()] : item.operations().map((o) => o.action()));

/** One model per JSON object. */
function distinct(models) {
  const seen = new Set();
  return models.filter((model) => !seen.has(model.json()) && seen.add(model.json()));
}

// Models: read-only views over the resolved document, no copies ---------------------------------------------

class Model {
  #json;
  #meta;

  constructor(json, meta = {}) {
    this.#json = json;
    this.#meta = { root: json, pointer: '', ...meta };
  }

  json(key) { return key === undefined ? this.#json : this.#json?.[key]; }
  jsonPath(field) { return field === undefined ? this.#meta.pointer : `${this.#meta.pointer}/${field}`; }
  id() { return this.#meta.id; }
  title() { return this.json('title'); }
  summary() { return this.json('summary'); }
  hasDescription() { return Boolean(this.description()); }
  description() { return this.json('description'); }
  tags() { return new Collection((this.json('tags') ?? []).map((tag, i) => this._child(Tag, tag, tag.name, `tags/${i}`))); }
  bindings() { return new Collection(this._children(Binding, 'bindings')); }
  extensions() {
    return new Collection(entries(this.json())
      .filter(([key]) => key.startsWith('x-') && !key.startsWith('x-parser-'))
      .map(([key, value]) => this._child(Extension, value, key, token(key))));
  }

  // internal: models of the same document
  get _root() { return this.#meta.root; }
  _child(Type, json, id, field) { return this._at(Type, json, id, this.jsonPath(field)); }
  _children(Type, field) { return entries(this.json(field)).map(([id, json]) => this._child(Type, json, id, `${field}/${token(id)}`)); }
  _at(Type, json, id, pointer) { return new Type(json, { root: this._root, id, pointer }); }
  _rootEntry(Type, field, id, json) { return this._at(Type, json, id, `/${field}/${token(id)}`); }
}

class Tag extends Model {
  name() { return this.id(); }
}

class Binding extends Model {
  protocol() { return this.id(); }
  version() { return this.json('bindingVersion') ?? 'latest'; }
  value() { const { bindingVersion, ...value } = this.json(); return value; }
}

class Extension extends Model {
  value() { return this.json(); }
}

class AsyncAPIDocument extends Model {
  version() { return this.json('asyncapi'); }
  defaultContentType() { return this.json('defaultContentType'); }
  hasDefaultContentType() { return Boolean(this.defaultContentType()); }
  info() { return this._child(Info, this.json('info'), this.json('id'), 'info'); }
  servers() { return new Collection(this._v3()._children(Server, 'servers')); }
  channels() { return new DirectedCollection(this._v3()._children(Channel, 'channels')); }
  operations() { return new DirectedCollection(this._v3()._children(Operation, 'operations')); }
  messages() { return new DirectedCollection(distinct(this.channels().map((channel) => channel.messages().all()).flat())); }
  components() { return this._v3()._child(Components, this.json('components') ?? {}, undefined, 'components'); }
  allChannels() { return new DirectedCollection(distinct([...this.channels(), ...this.components().channels()])); }
  allOperations() { return new DirectedCollection(distinct([...this.operations(), ...this.components().operations()])); }
  allMessages() { return new DirectedCollection(distinct([...this.messages(), ...this.components().messages()])); }

  /** The models describe the 3.x structure; 2.x documents are validated and resolved, read them through json(). */
  _v3() {
    if (this.version().startsWith('3.')) return this;
    throw new Error(`This model needs an AsyncAPI 3.x document (this one is ${this.version()}): use json()`);
  }
}

class Info extends Model {
  version() { return this.json('version'); }
  hasId() { return this.id() !== undefined; }
  termsOfService() { return this.json('termsOfService'); }
  contact() { return this.json('contact'); }
  license() { return this.json('license'); }
}

class Components extends Model {
  servers() { return new Collection(this._children(Server, 'servers')); }
  channels() { return new DirectedCollection(this._children(Channel, 'channels')); }
  operations() { return new DirectedCollection(this._children(Operation, 'operations')); }
  messages() { return new DirectedCollection(this._children(Message, 'messages')); }
  schemas() { return new Collection(this._children(Schema, 'schemas')); }
}

class Server extends Model {
  host() { return this.json('host'); }
  pathname() { return this.json('pathname'); }
  protocol() { return this.json('protocol'); }
  protocolVersion() { return this.json('protocolVersion'); }
  url() { return `${this.protocol()}://${this.host()}${this.pathname() ?? '/'}`; }
}

class Channel extends Model {
  address() { return this.json('address'); }
  /** A channel without `servers` is available on all of them. */
  servers() {
    const allowed = this.json('servers') ?? [];
    return new Collection(entries(this._root.servers)
      .filter(([, server]) => allowed.length === 0 || allowed.includes(server))
      .map(([id, server]) => this._rootEntry(Server, 'servers', id, server)));
  }
  messages() { return new DirectedCollection(this._children(Message, 'messages')); }
  operations() {
    return new DirectedCollection(entries(this._root.operations)
      .filter(([, operation]) => operation.channel?.[UNIQUE_ID] === this.json(UNIQUE_ID))
      .map(([id, operation]) => this._rootEntry(Operation, 'operations', id, operation)));
  }
  parameters() { return new Collection(this._children(Model, 'parameters')); }
}

/** What an operation and its reply have in common: a channel and a subset of its messages. */
class ChannelUser extends Model {
  _channel() {
    const channel = this.json('channel');
    return channel && this._rootEntry(Channel, 'channels', channel[UNIQUE_ID], channel);
  }
  messages() {
    const own = this.json('messages');
    return new DirectedCollection(Array.isArray(own)
      ? own.map((message, i) => this._child(Message, message, message[UNIQUE_ID], `messages/${i}`))
      : this._channel()?.messages().all() ?? []);
  }
}

class Operation extends ChannelUser {
  action() { return this.json('action'); }
  isSend() { return this.action() === 'send'; }
  isReceive() { return this.action() === 'receive'; }
  channels() { return new DirectedCollection([this._channel()].filter(Boolean)); }
  servers() { return new Collection(this._channel()?.servers().all() ?? []); }
  hasReply() { return Boolean(this.json('reply')); }
  reply() { return this.hasReply() ? this._child(OperationReply, this.json('reply'), undefined, 'reply') : undefined; }
}

class OperationReply extends ChannelUser {
  address() { return this.json('address'); }
  hasChannel() { return Boolean(this.json('channel')); }
  channel() { return this._channel(); }
}

class Message extends Model {
  name() { return this.json('name') ?? this.json(MESSAGE_NAME); }
  contentType() { return this.json('contentType') ?? this._root.defaultContentType; }
  hasPayload() { return this.json('payload') !== undefined; }
  payload() { return this._schemaOf('payload'); }
  hasHeaders() { return this.json('headers') !== undefined; }
  headers() { return this._schemaOf('headers'); }
  schemaFormat() { return this.payload()?.schemaFormat(); }
  operations() {
    return new DirectedCollection(entries(this._root.operations)
      .map(([id, operation]) => this._rootEntry(Operation, 'operations', id, operation))
      .filter((operation) => operation.messages().map((message) => message.json()).includes(this.json())));
  }
  channels() {
    return new DirectedCollection(entries(this._root.channels)
      .filter(([, channel]) => Object.values(channel.messages ?? {}).includes(this.json()))
      .map(([id, channel]) => this._rootEntry(Channel, 'channels', id, channel)));
  }
  _schemaOf(field) { return isSchema(this.json(field)) ? this._child(Schema, this.json(field), undefined, field) : undefined; }
}

const isSchema = (value) => typeof value === 'boolean' || (typeof value === 'object' && value !== null);

class Schema extends Model {
  // 3.x multi-format schema: { schemaFormat, schema }
  get _schema() { return this.json('schemaFormat') && isSchema(this.json('schema')) ? this.json('schema') : this.json(); }
  _sub(value, field) { return isSchema(value) ? this._child(Schema, value, undefined, field) : undefined; }
  _subList(name) { return this.keyword(name)?.map((schema, i) => this._sub(schema, `${name}/${i}`)); }

  id() { return this.keyword('$id') ?? super.id() ?? this.keyword(SCHEMA_ID); }
  schemaFormat() { return this.json('schemaFormat') ?? `application/vnd.aai.asyncapi;version=${this._root.asyncapi}`; }
  original() { return this.json('x-parser-original-payload'); }
  keyword(name) { return this._schema?.[name]; }
  isBooleanSchema() { return typeof this._schema === 'boolean'; }
  title() { return this.keyword('title'); }
  description() { return this.keyword('description'); }
  type() { return this.keyword('type'); }
  format() { return this.keyword('format'); }
  enum() { return this.keyword('enum'); }
  const() { return this.keyword('const'); }
  default() { return this.keyword('default'); }
  examples() { return this.keyword('examples'); }
  required() { return this.keyword('required'); }
  properties() {
    const properties = this.keyword('properties');
    return properties && Object.fromEntries(Object.keys(properties).map((name) => [name, this.property(name)]));
  }
  property(name) {
    const properties = this.keyword('properties') ?? {};
    return Object.hasOwn(properties, name) ? this._sub(properties[name], `properties/${token(name)}`) : undefined;
  }
  items() { return Array.isArray(this.keyword('items')) ? this._subList('items') : this._sub(this.keyword('items'), 'items'); }
  additionalProperties() {
    const value = this.keyword('additionalProperties') ?? true;
    return typeof value === 'boolean' ? value : this._sub(value, 'additionalProperties');
  }
  allOf() { return this._subList('allOf'); }
  anyOf() { return this._subList('anyOf'); }
  oneOf() { return this._subList('oneOf'); }
}
