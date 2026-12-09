import {ReservedStatus} from './ReservedStatus';
import {AnonymousSchema_10} from './AnonymousSchema_10';
interface SubscriptionStatusSuccess {
  channelId: number;
  channelName: string;
  reservedEvent: 'subscriptionStatus';
  reqid?: number;
  pair?: string[];
  reservedStatus?: ReservedStatus;
  subscription?: AnonymousSchema_10;
  additionalProperties?: Map<string, any>;
}
export { SubscriptionStatusSuccess };