// AsyncAPI SDK: generated from 'Comments Service' 1.0.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { OperationInfo } from '../transport';

/** EVENT_PRODUCER 'sendCommentChange' */
export const sendCommentChangeOperation: OperationInfo = {
  id: 'sendCommentChange',
  action: 'send',
  channel: 'commentCountChange',
  address: 'comment/{commentId}/changed',
  messages: ['commentChanged'],
};
