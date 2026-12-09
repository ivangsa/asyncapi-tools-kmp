import {ReservedStatus} from './ReservedStatus';
interface SystemStatus {
  reservedEvent?: 'systemStatus';
  connectionId?: number;
  reservedStatus?: ReservedStatus;
  version?: string;
  additionalProperties?: Map<string, any>;
}
export { SystemStatus };