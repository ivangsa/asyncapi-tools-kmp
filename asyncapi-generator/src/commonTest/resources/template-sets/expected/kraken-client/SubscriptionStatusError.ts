import {ReservedStatus} from './ReservedStatus';
import {AnonymousSchema_10} from './AnonymousSchema_10';
interface SubscriptionStatusError {
  errorMessage: string;
  reservedEvent: 'subscriptionStatus';
  reqid?: number;
  pair?: string[];
  reservedStatus?: ReservedStatus;
  subscription?: AnonymousSchema_10;
  additionalProperties?: Map<string, any>;
}
export { SubscriptionStatusError };