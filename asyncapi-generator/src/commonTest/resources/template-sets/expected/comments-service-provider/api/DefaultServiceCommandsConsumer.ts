// AsyncAPI SDK: generated from 'Comments Service' 1.0.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders } from './transport';
import type { CommentLikedPayload } from '../CommentLikedPayload';

/** COMMAND_CONSUMER of service 'DefaultService': handles receiveCommentLiked. Implement it and register it with subscribeDefaultServiceCommandsConsumer. */
export interface DefaultServiceCommandsConsumer {
  receiveCommentLiked(payload: CommentLikedPayload, headers: MessageHeaders): Promise<void>;
}
