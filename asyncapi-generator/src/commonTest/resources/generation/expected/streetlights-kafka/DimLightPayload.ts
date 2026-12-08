
class DimLightPayload {
  private _percentage?: number;
  private _sentAt?: string;
  private _additionalProperties?: Map<string, any>;

  constructor(input: {
    percentage?: number,
    sentAt?: string,
    additionalProperties?: Map<string, any>,
  }) {
    this._percentage = input.percentage;
    this._sentAt = input.sentAt;
    this._additionalProperties = input.additionalProperties;
  }

  get percentage(): number | undefined { return this._percentage; }
  set percentage(percentage: number | undefined) { this._percentage = percentage; }

  get sentAt(): string | undefined { return this._sentAt; }
  set sentAt(sentAt: string | undefined) { this._sentAt = sentAt; }

  get additionalProperties(): Map<string, any> | undefined { return this._additionalProperties; }
  set additionalProperties(additionalProperties: Map<string, any> | undefined) { this._additionalProperties = additionalProperties; }
}
export default DimLightPayload;
