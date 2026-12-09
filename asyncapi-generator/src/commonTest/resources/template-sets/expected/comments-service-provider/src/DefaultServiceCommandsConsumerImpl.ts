// AsyncAPI SDK: generated once from 'Comments Service' 1.0.0 (role provider). Yours to edit: never overwritten.
import type { MessageHeaders } from '../api/transport';
import type { DefaultServiceCommandsConsumer } from '../api/DefaultServiceCommandsConsumer';
import type { CommentLikedPayload } from '../CommentLikedPayload';

export class DefaultServiceCommandsConsumerImpl implements DefaultServiceCommandsConsumer {
  async receiveCommentLiked(payload: CommentLikedPayload, headers: MessageHeaders): Promise<void> {
    throw new Error('DefaultServiceCommandsConsumerImpl.receiveCommentLiked: not implemented');
  }
}
