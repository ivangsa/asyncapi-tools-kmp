import {AnonymousSchema_18} from './AnonymousSchema_18';
interface Unsubscribe {
  reservedEvent: 'unsubscribe';
  reqid?: number;
  pair?: string[];
  subscription?: AnonymousSchema_18;
  additionalProperties?: Map<string, any>;
}
export { Unsubscribe };