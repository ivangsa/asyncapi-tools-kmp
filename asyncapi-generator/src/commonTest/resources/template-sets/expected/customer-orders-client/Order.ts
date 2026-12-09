import {OrderLine} from './OrderLine';
interface Order {
  orderId: string;
  customerId: string;
  total: number;
  lines?: OrderLine[];
  additionalProperties?: Map<string, any>;
}
export { Order };