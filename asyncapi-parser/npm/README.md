# @asyncapi/parser-kmp

Parses, validates and navigates AsyncAPI documents. ES module for Node.js 18+, TypeScript types included, no dependencies.

```sh
npm install @asyncapi/parser-kmp
```

```js
import { Parser, fromFile } from '@asyncapi/parser-kmp';

const { document, diagnostics } = await fromFile(new Parser(), 'asyncapi.yml').parse();

for (const channel of document?.channels() ?? []) {
  console.log(channel.address(), channel.messages().map((message) => message.name()));
}
```

Same model methods as `@asyncapi/parser` 3 (AsyncAPI Parser-API). Differences and more examples:
[Node.js guide](https://github.com/asyncapi/asyncapi-tools-kmp/blob/main/docs/guides/nodejs.md).
