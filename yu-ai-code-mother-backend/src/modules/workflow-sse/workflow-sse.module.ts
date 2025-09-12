import { Module } from '@nestjs/common';
import { WorkflowSseController } from './workflow-sse.controller';
import { WorkflowSseService } from './workflow-sse.service';

@Module({
  controllers: [WorkflowSseController],
  providers: [WorkflowSseService],
  exports: [WorkflowSseService],
})
export class WorkflowSseModule {}