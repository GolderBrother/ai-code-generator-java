import { Controller, Sse, MessageEvent, Param, Query, Req } from '@nestjs/common';
import { ApiTags, ApiOperation, ApiResponse } from '@nestjs/swagger';
import { Observable, interval, map } from 'rxjs';
import { WorkflowSseService } from './workflow-sse.service';
import { AuthGuard } from '../auth/auth.guard';
import { UseGuards } from '@nestjs/common';

@ApiTags('工作流SSE')
@Controller('workflow-sse')
@UseGuards(AuthGuard)
export class WorkflowSseController {
  constructor(private readonly workflowSseService: WorkflowSseService) {}

  @Sse('events')
  @ApiOperation({ summary: 'SSE事件流' })
  @ApiResponse({ status: 200, description: '事件流连接成功' })
  sseEvents(): Observable<MessageEvent> {
    return this.workflowSseService.createEventStream();
  }

  @Sse('workflow/:workflowId')
  @ApiOperation({ summary: '工作流进度事件流' })
  @ApiResponse({ status: 200, description: '工作流事件流连接成功' })
  workflowProgress(
    @Param('workflowId') workflowId: string,
    @Req() request: any,
  ): Observable<MessageEvent> {
    const userId = request.user?.id;
    return this.workflowSseService.createWorkflowStream(workflowId, userId);
  }

  @Sse('ai-code-gen/:appId')
  @ApiOperation({ summary: 'AI代码生成进度事件流' })
  @ApiResponse({ status: 200, description: '代码生成事件流连接成功' })
  aiCodeGenProgress(
    @Param('appId') appId: string,
    @Query('sessionId') sessionId: string,
    @Req() request: any,
  ): Observable<MessageEvent> {
    const userId = request.user?.id;
    return this.workflowSseService.createAiCodeGenStream(appId, sessionId, userId);
  }
}