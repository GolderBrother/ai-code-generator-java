import { Injectable, NotFoundException } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { InjectRepository } from '@nestjs/typeorm';
import { Repository } from 'typeorm';
import { Observable } from 'rxjs';
import { AiCodeGeneratorServiceFactory } from './ai-code-generator-service.factory';
import { App } from '../../database/entities/app.entity';

export enum CodeGenTypeEnum {
  HTML = 'html',
  MULTI_FILE = 'multi_file',
  VUE_PROJECT = 'vue_project'
}

@Injectable()
export class AiCodeGeneratorFacade {
  constructor(
    private readonly aiCodeGeneratorServiceFactory: AiCodeGeneratorServiceFactory,
    private readonly configService: ConfigService,
    @InjectRepository(App)
    private readonly appRepository: Repository<App>,
  ) {}

  /**
   * 统一入口：根据类型生成并保存代码（流式）
   */
  async generateAndSaveCodeStream(
    userMessage: string,
    codeGenType: CodeGenTypeEnum,
    appId: number
  ): Promise<Observable<string>> {
    if (!codeGenType) {
      throw new Error('生成类型不能为空');
    }

    // 根据 appId 获取相应的 AI 服务实例
    const aiCodeGeneratorService = await this.aiCodeGeneratorServiceFactory.getAiCodeGeneratorService(appId, codeGenType);
    
    switch (codeGenType) {
      case CodeGenTypeEnum.HTML:
        const htmlCodeStream = await aiCodeGeneratorService.generateHtmlCodeStream(userMessage);
        return this.processCodeStream(htmlCodeStream, CodeGenTypeEnum.HTML, appId);
        
      case CodeGenTypeEnum.MULTI_FILE:
        const multiFileCodeStream = await aiCodeGeneratorService.generateMultiFileCodeStream(userMessage);
        return this.processCodeStream(multiFileCodeStream, CodeGenTypeEnum.MULTI_FILE, appId);
        
      case CodeGenTypeEnum.VUE_PROJECT:
        const vueCodeStream = await aiCodeGeneratorService.generateVueProjectCodeStream(appId, userMessage);
        return this.processCodeStream(vueCodeStream, CodeGenTypeEnum.VUE_PROJECT, appId);
        
      default:
        throw new Error(`不支持的生成类型：${codeGenType}`);
    }
  }

  /**
   * 通用流式代码处理方法
   */
  private processCodeStream(
    codeStream: Observable<string>,
    codeGenType: CodeGenTypeEnum,
    appId: number
  ): Observable<string> {
    let codeBuilder = '';
    
    return new Observable<string>(observer => {
      codeStream.subscribe({
        next: (chunk) => {
          // 实时收集代码片段
          codeBuilder += chunk;
          observer.next(chunk);
        },
        error: (error) => {
          observer.error(error);
        },
        complete: async () => {
          try {
            // 流式返回完成后，保存代码
            const completeCode = codeBuilder;
            // TODO: 实现代码解析和保存逻辑
            console.log(`代码生成完成，类型: ${codeGenType}, 应用ID: ${appId}`);
            console.log(`生成的代码长度: ${completeCode.length} 字符`);
            observer.complete();
          } catch (error) {
            console.error('保存失败:', error);
            observer.error(error);
          }
        }
      });
    });
  }
}