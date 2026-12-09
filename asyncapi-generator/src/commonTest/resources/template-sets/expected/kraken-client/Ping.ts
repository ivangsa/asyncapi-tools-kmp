
interface Ping {
  reservedEvent: 'ping';
  reqid?: number;
  additionalProperties?: Map<string, any>;
}
export { Ping };