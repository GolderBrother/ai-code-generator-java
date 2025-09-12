import { Module } from '@nestjs/common';
import { TypeOrmModule } from '@nestjs/typeorm';
import { AppController } from './app.controller';
import { AppService } from './app.service';
import { App } from '../../database/entities/app.entity';
import { UserModule } from '../user/user.module';
import { AuthModule } from '../auth/auth.module';
import { AiModule } from '../ai/ai.module';
import { ChatHistoryModule } from '../chat-history/chat-history.module';

@Module({
  imports: [
    TypeOrmModule.forFeature([App]),
    UserModule,
    AuthModule,
    AiModule,
    ChatHistoryModule,
  ],
  controllers: [AppController],
  providers: [AppService],
  exports: [AppService],
})
export class AppModule {}