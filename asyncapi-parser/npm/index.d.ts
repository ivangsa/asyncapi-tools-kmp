/** `@asyncapi/parser-kmp`: AsyncAPI parser and validator. Model method names follow the AsyncAPI Parser-API v3. */

/** YAML or JSON text, or a parsed object. */
export type Input = string | Record<string, unknown>;

export interface ParseOptions {
  /** URI of the document; relative `$ref`s resolve against it. */
  source?: string;
}

export interface Diagnostic {
  code: string;
  message: string;
  /** 0 = error, 1 = warning. */
  severity: 0 | 1;
  /** Location in the document, e.g. `['channels', 'orders']`. */
  path: string[];
  source?: string;
  /** Zero-based. */
  range?: { start: { line: number; character: number } };
}

export interface ParseOutput {
  /** `undefined` when a diagnostic is an error. */
  document: AsyncAPIDocument | undefined;
  diagnostics: Diagnostic[];
}

export class Parser {
  /** Validates, then resolves `$ref`s and traits and converts Avro/OpenAPI payloads to JSON Schema. */
  parse(input: Input, options?: ParseOptions): Promise<ParseOutput>;
  validate(input: Input, options?: ParseOptions): Promise<Diagnostic[]>;
}

export function parse(input: Input, options?: ParseOptions): Promise<ParseOutput>;
export function validate(input: Input, options?: ParseOptions): Promise<Diagnostic[]>;

export interface Source {
  parse(options?: ParseOptions): Promise<ParseOutput>;
  validate(options?: ParseOptions): Promise<Diagnostic[]>;
}

/** `fromFile(parser, path).parse()`: relative `$ref`s resolve against the file. */
export function fromFile(parser: Parser, path: string): Source;
/** `fromURL(parser, url).parse()`: relative `$ref`s resolve against the URL. */
export function fromURL(parser: Parser, url: string | URL, init?: RequestInit): Source;

export interface Collection<T> extends Iterable<T> {
  readonly length: number;
  all(): T[];
  get(id: string): T | undefined;
  has(id: string): boolean;
  isEmpty(): boolean;
  filterBy(predicate: (item: T) => boolean): T[];
  map<R>(fn: (item: T, index: number) => R): R[];
  forEach(fn: (item: T, index: number) => void): void;
}

export interface DirectedCollection<T> extends Collection<T> {
  filterBySend(): T[];
  filterByReceive(): T[];
}

export interface Model {
  /** The resolved plain object behind this model, or one of its fields. May be cyclic. */
  json(): any;
  json(key: string): any;
  /** JSON Pointer in the document. */
  jsonPath(field?: string): string;
  id(): string | undefined;
  title(): string | undefined;
  summary(): string | undefined;
  hasDescription(): boolean;
  description(): string | undefined;
  tags(): Collection<Tag>;
  bindings(): Collection<Binding>;
  /** `x-*` fields, without the parser's own `x-parser-*`. */
  extensions(): Collection<Extension>;
}

export interface Tag extends Model {
  name(): string;
}

export interface Binding extends Model {
  protocol(): string;
  version(): string;
  value(): any;
}

export interface Extension extends Model {
  value(): any;
}

/** With AsyncAPI 2.x documents only `version()`, `defaultContentType()`, `info()` and `json()` work; the rest throw. */
export interface AsyncAPIDocument extends Model {
  version(): string;
  defaultContentType(): string | undefined;
  hasDefaultContentType(): boolean;
  info(): Info;
  servers(): Collection<Server>;
  channels(): DirectedCollection<Channel>;
  operations(): DirectedCollection<Operation>;
  /** Messages of the document's channels, each once. */
  messages(): DirectedCollection<Message>;
  components(): Components;
  allChannels(): DirectedCollection<Channel>;
  allOperations(): DirectedCollection<Operation>;
  allMessages(): DirectedCollection<Message>;
}

export interface Info extends Model {
  version(): string;
  hasId(): boolean;
  termsOfService(): string | undefined;
  contact(): { name?: string; url?: string; email?: string } | undefined;
  license(): { name: string; url?: string } | undefined;
}

export interface Components extends Model {
  servers(): Collection<Server>;
  channels(): DirectedCollection<Channel>;
  operations(): DirectedCollection<Operation>;
  messages(): DirectedCollection<Message>;
  schemas(): Collection<Schema>;
}

export interface Server extends Model {
  host(): string;
  pathname(): string | undefined;
  protocol(): string;
  protocolVersion(): string | undefined;
  /** `protocol://host/pathname`. */
  url(): string;
}

export interface Channel extends Model {
  id(): string;
  address(): string | null | undefined;
  /** The channel's servers; all servers of the document when it declares none. */
  servers(): Collection<Server>;
  operations(): DirectedCollection<Operation>;
  messages(): DirectedCollection<Message>;
  parameters(): Collection<Model>;
}

export interface Operation extends Model {
  id(): string;
  action(): 'send' | 'receive';
  isSend(): boolean;
  isReceive(): boolean;
  servers(): Collection<Server>;
  channels(): DirectedCollection<Channel>;
  /** The operation's messages; all messages of its channel when it declares none. */
  messages(): DirectedCollection<Message>;
  hasReply(): boolean;
  reply(): OperationReply | undefined;
}

export interface OperationReply extends Model {
  address(): { location: string; description?: string } | undefined;
  hasChannel(): boolean;
  channel(): Channel | undefined;
  messages(): DirectedCollection<Message>;
}

export interface Message extends Model {
  id(): string;
  name(): string | undefined;
  contentType(): string | undefined;
  hasPayload(): boolean;
  payload(): Schema | undefined;
  hasHeaders(): boolean;
  headers(): Schema | undefined;
  schemaFormat(): string | undefined;
  operations(): DirectedCollection<Operation>;
  channels(): DirectedCollection<Channel>;
}

/** A JSON Schema. Avro and OpenAPI payloads are already converted; `original()` keeps the source schema. */
export interface Schema extends Model {
  id(): string | undefined;
  schemaFormat(): string;
  original(): any;
  /** Any keyword of the schema, e.g. `keyword('minLength')`. */
  keyword(name: string): any;
  isBooleanSchema(): boolean;
  type(): string | string[] | undefined;
  format(): string | undefined;
  enum(): any[] | undefined;
  const(): any;
  default(): any;
  examples(): any[] | undefined;
  required(): string[] | undefined;
  properties(): Record<string, Schema> | undefined;
  property(name: string): Schema | undefined;
  items(): Schema | Schema[] | undefined;
  additionalProperties(): boolean | Schema;
  allOf(): Schema[] | undefined;
  anyOf(): Schema[] | undefined;
  oneOf(): Schema[] | undefined;
}
