// AsyncAPI SDK: generated from 'Comments Service' 1.0.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders, Transport } from './transport';
import type { DefaultServiceCommandsConsumer } from './DefaultServiceCommandsConsumer';
import { receiveCommentLikedOperation } from './operations/receiveCommentLiked';
import type { CommentLikedPayload } from '../CommentLikedPayload';

/** Subscribes [handler] to every operation of DefaultServiceCommandsConsumer. */
export async function subscribeDefaultServiceCommandsConsumer(transport: Transport, handler: DefaultServiceCommandsConsumer): Promise<void> {
  await transport.subscribe(receiveCommentLikedOperation, async (payload, headers) => {
    await handler.receiveCommentLiked(payload as CommentLikedPayload, headers as MessageHeaders);
  });
}
