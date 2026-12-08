import AnonymousSchema_8 from './AnonymousSchema_8';
class TurnOnOffPayload {
  private _command?: AnonymousSchema_8;
  private _sentAt?: string;
  private _additionalProperties?: Map<string, any>;

  constructor(input: {
    command?: AnonymousSchema_8,
    sentAt?: string,
    additionalProperties?: Map<string, any>,
  }) {
    this._command = input.command;
    this._sentAt = input.sentAt;
    this._additionalProperties = input.additionalProperties;
  }

  get command(): AnonymousSchema_8 | undefined { return this._command; }
  set command(command: AnonymousSchema_8 | undefined) { this._command = command; }

  get sentAt(): string | undefined { return this._sentAt; }
  set sentAt(sentAt: string | undefined) { this._sentAt = sentAt; }

  get additionalProperties(): Map<string, any> | undefined { return this._additionalProperties; }
  set additionalProperties(additionalProperties: Map<string, any> | undefined) { this._additionalProperties = additionalProperties; }
}
export default TurnOnOffPayload;
