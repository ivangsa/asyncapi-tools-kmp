import {Address} from './Address';
interface Customer {
  id: string;
  reservedName: string;
  email?: string;
  address?: Address;
  additionalProperties?: Map<string, any>;
}
export { Customer };