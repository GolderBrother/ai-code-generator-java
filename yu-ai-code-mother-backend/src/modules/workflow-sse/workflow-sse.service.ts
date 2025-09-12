import { Injectable } from '@nestjs/common';
import { Observable, Subject, interval, map } from 'rxjs';
import { MessageEvent } from '@nestjs/common';

export interface WorkflowEvent {
  type: string;
  data: any;
  timestamp: number;
  workflowId?: string;
  userId?: string;
  sessionId?: string;
}

export interface WorkflowProgress {
  workflowId: string;
  status: 'pending' | 'running' | 'completed' | 'failed';
  progress: number;
  currentStep: string;
  totalSteps: number;
  message?: string;
  result?: any;
  error?: string;
}

@Injectable()
export class WorkflowSseService {
  private eventSubject = new Subject<WorkflowEvent>();
  private workflowStreams = new Map<string, Subject<WorkflowEvent>>();
  private aiCodeGenStreams = new Map<string, Subject<WorkflowEvent>>();

  createEventStream(): Observable<MessageEvent> {
    return this.eventSubject.pipe(
      map(event => ({
        data: JSON.stringify(event),
        type: event.type,
      }))
    );
  }

  createWorkflowStream(workflowId: string, userId?: string): Observable<MessageEvent> {
    const streamKey = this.getWorkflowStreamKey(workflowId, userId);
    
    if (!this.workflowStreams.has(streamKey)) {
      this.workflowStreams.set(streamKey, new Subject<WorkflowEvent>());
    }

    const stream = this.workflowStreams.get(streamKey)!;
    
    return stream.pipe(
      map(event => ({
        data: JSON.stringify(event),
        type: event.type,
      }))
    );
  }

  createAiCodeGenStream(appId: string, sessionId: string, userId?: string): Observable<MessageEvent> {
    const streamKey = this.getAiCodeGenStreamKey(appId, sessionId, userId);
    
    if (!this.aiCodeGenStreams.has(streamKey)) {
      this.aiCodeGenStreams.set(streamKey, new Subject<WorkflowEvent>());
      
      // 模拟AI代码生成进度（实际项目中应该与真实的AI服务集成）
      this.simulateAiCodeGenProgress(appId, sessionId, userId);
    }

    const stream = this.aiCodeGenStreams.get(streamKey)!;
    
    return stream.pipe(
      map(event => ({
        data: JSON.stringify(event),
        type: event.type,
      }))
    );
  }

  emitEvent(event: WorkflowEvent): void {
    this.eventSubject.next(event);
  }

  emitWorkflowEvent(workflowId: string, event: WorkflowEvent, userId?: string): void {
    const streamKey = this.getWorkflowStreamKey(workflowId, userId);
    
    if (this.workflowStreams.has(streamKey)) {
      this.workflowStreams.get(streamKey)!.next(event);
    }
    
    // 同时发送到全局事件流
    this.eventSubject.next(event);
  }

  emitAiCodeGenEvent(appId: string, sessionId: string, event: WorkflowEvent, userId?: string): void {
    const streamKey = this.getAiCodeGenStreamKey(appId, sessionId, userId);
    
    if (this.aiCodeGenStreams.has(streamKey)) {
      this.aiCodeGenStreams.get(streamKey)!.next(event);
    }
    
    // 同时发送到全局事件流
    this.eventSubject.next(event);
  }

  completeWorkflowStream(workflowId: string, userId?: string): void {
    const streamKey = this.getWorkflowStreamKey(workflowId, userId);
    
    if (this.workflowStreams.has(streamKey)) {
      this.workflowStreams.get(streamKey)!.complete();
      this.workflowStreams.delete(streamKey);
    }
  }

  completeAiCodeGenStream(appId: string, sessionId: string, userId?: string): void {
    const streamKey = this.getAiCodeGenStreamKey(appId, sessionId, userId);
    
    if (this.aiCodeGenStreams.has(streamKey)) {
      this.aiCodeGenStreams.get(streamKey)!.complete();
      this.aiCodeGenStreams.delete(streamKey);
    }
  }

  // 模拟AI代码生成进度（实际项目中应该与真实的AI服务集成）
  private simulateAiCodeGenProgress(appId: string, sessionId: string, userId?: string): void {
    const steps = [
      { progress: 10, step: '初始化AI模型', message: '正在加载AI模型...' },
      { progress: 30, step: '分析需求', message: '正在分析您的需求...' },
      { progress: 50, step: '生成代码架构', message: '正在设计代码架构...' },
      { progress: 70, step: '编写代码', message: '正在生成代码...' },
      { progress: 90, step: '代码优化', message: '正在优化代码质量...' },
      { progress: 100, step: '完成', message: '代码生成完成！' }
    ];

    let currentStep = 0;
    
    const intervalId = setInterval(() => {
      if (currentStep < steps.length) {
        const step = steps[currentStep];
        
        const event: WorkflowEvent = {
          type: 'ai_code_gen_progress',
          data: {
            appId,
            sessionId,
            progress: step.progress,
            currentStep: step.step,
            message: step.message,
            totalSteps: steps.length,
            status: step.progress === 100 ? 'completed' : 'running'
          },
          timestamp: Date.now(),
          workflowId: `ai_code_gen_${appId}_${sessionId}`,
          userId,
          sessionId
        };

        this.emitAiCodeGenEvent(appId, sessionId, event, userId);
        
        if (step.progress === 100) {
          // 生成完成后发送最终结果
          setTimeout(() => {
            const completeEvent: WorkflowEvent = {
              type: 'ai_code_gen_completed',
              data: {
                appId,
                sessionId,
                progress: 100,
                status: 'completed',
                result: {
                  code: '// 生成的代码示例\nfunction helloWorld() {\n  return "Hello, World!";\n}',
                  language: 'javascript',
                  fileName: 'helloWorld.js'
                },
                message: '代码生成成功！'
              },
              timestamp: Date.now(),
              workflowId: `ai_code_gen_${appId}_${sessionId}`,
              userId,
              sessionId
            };
            
            this.emitAiCodeGenEvent(appId, sessionId, completeEvent, userId);
            this.completeAiCodeGenStream(appId, sessionId, userId);
          }, 1000);
        }
        
        currentStep++;
      }
    }, 2000);

    // 10秒后自动清理
    setTimeout(() => {
      clearInterval(intervalId);
    }, 15000);
  }

  private getWorkflowStreamKey(workflowId: string, userId?: string): string {
    return userId ? `${workflowId}_${userId}` : workflowId;
  }

  private getAiCodeGenStreamKey(appId: string, sessionId: string, userId?: string): string {
    return userId ? `${appId}_${sessionId}_${userId}` : `${appId}_${sessionId}`;
  }

  // 工具方法：创建工作流进度事件
  createWorkflowProgressEvent(progress: WorkflowProgress): WorkflowEvent {
    return {
      type: 'workflow_progress',
      data: progress,
      timestamp: Date.now(),
      workflowId: progress.workflowId
    };
  }

  // 工具方法：创建工作流完成事件
  createWorkflowCompletedEvent(workflowId: string, result: any): WorkflowEvent {
    return {
      type: 'workflow_completed',
      data: {
        workflowId,
        status: 'completed',
        result,
        message: '工作流执行完成'
      },
      timestamp: Date.now(),
      workflowId
    };
  }

  // 工具方法：创建工作流失败事件
  createWorkflowFailedEvent(workflowId: string, error: string): WorkflowEvent {
    return {
      type: 'workflow_failed',
      data: {
        workflowId,
        status: 'failed',
        error,
        message: '工作流执行失败'
      },
      timestamp: Date.now(),
      workflowId
    };
  }
}