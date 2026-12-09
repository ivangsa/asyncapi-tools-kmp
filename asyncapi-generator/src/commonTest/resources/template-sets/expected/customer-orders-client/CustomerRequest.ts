import {AnonymousSchema_4} from './AnonymousSchema_4';
import {Customer} from './Customer';
interface CustomerRequest {
  action: AnonymousSchema_4;
  customer: Customer;
  additionalProperties?: Map<string, any>;
}
export { CustomerRequest };