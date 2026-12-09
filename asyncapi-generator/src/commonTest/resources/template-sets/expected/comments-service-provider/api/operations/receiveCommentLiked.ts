// AsyncAPI SDK: generated from 'Comments Service' 1.0.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { OperationInfo } from '../transport';

/** COMMAND_CONSUMER 'receiveCommentLiked' */
export const receiveCommentLikedOperation: OperationInfo = {
  id: 'receiveCommentLiked',
  action: 'receive',
  channel: 'commentLiked',
  address: 'comment/liked',
  messages: ['commentLiked'],
};
