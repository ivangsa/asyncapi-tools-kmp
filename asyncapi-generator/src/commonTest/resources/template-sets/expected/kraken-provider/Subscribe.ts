import {AnonymousSchema_16} from './AnonymousSchema_16';
interface Subscribe {
  reservedEvent: 'subscribe';
  reqid?: number;
  pair?: string[];
  subscription?: AnonymousSchema_16;
  additionalProperties?: Map<string, any>;
}
export { Subscribe };