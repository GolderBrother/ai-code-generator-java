import { Module } from '@nestjs/common';
import { TypeOrmModule } from '@nestjs/typeorm';
import { ChatHistoryController } from './chat-history.controller';
import { ChatHistoryService } from './chat-history.service';
import { ChatHistory } from '../../database/entities/chat-history.entity';
import { AppModule } from '../app/app.module';

@Module({
  imports: [
    TypeOrmModule.forFeature([ChatHistory]),
    AppModule,
  ],
  controllers: [ChatHistoryController],
  providers: [ChatHistoryService],
  exports: [ChatHistoryService],
})
export class ChatHistoryModule {}