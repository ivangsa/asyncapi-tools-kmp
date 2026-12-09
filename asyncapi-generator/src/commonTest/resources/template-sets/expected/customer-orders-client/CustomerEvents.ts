import {Customer} from './Customer';
import {CustomerDeleted} from './CustomerDeleted';
type CustomerEvents = Customer | CustomerDeleted;
export { CustomerEvents };