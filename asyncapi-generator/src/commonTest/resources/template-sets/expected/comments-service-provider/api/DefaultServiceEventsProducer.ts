// AsyncAPI SDK: generated from 'Comments Service' 1.0.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders } from './transport';
import type { CommentChangedPayload } from '../CommentChangedPayload';

/** EVENT_PRODUCER of service 'DefaultService': sends sendCommentChange. */
export interface DefaultServiceEventsProducer {
  sendCommentChange(payload: CommentChangedPayload, params: { 'commentId': string }, headers?: MessageHeaders): Promise<void>;
}
