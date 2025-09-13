import { Module } from '@nestjs/common';
import { TypeOrmModule } from '@nestjs/typeorm';
import { ConfigModule } from '@nestjs/config';
import { AiCodeGeneratorFacade } from './ai-code-generator.facade';
import { AiCodeGeneratorService } from './ai-code-generator.service';
import { AiCodeGeneratorServiceFactory } from './ai-code-generator-service.factory';
import { CodeParserService } from './code-parser.service';
import { CodeFileSaverService } from './code-file-saver.service';
import { ToolManager } from './tool-manager.service';
import { App } from '../../database/entities/app.entity';

@Module({
  imports: [
    TypeOrmModule.forFeature([App]),
    ConfigModule,
  ],
  providers: [
    AiCodeGeneratorFacade,
    AiCodeGeneratorService,
    AiCodeGeneratorServiceFactory,
    CodeParserService,
    CodeFileSaverService,
    ToolManager,
  ],
  exports: [
    AiCodeGeneratorFacade,
    AiCodeGeneratorServiceFactory,
    CodeParserService,
    CodeFileSaverService,
  ],
})
export class AiModule {}