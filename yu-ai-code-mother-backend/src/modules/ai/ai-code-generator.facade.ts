import { Injectable, NotFoundException, Logger } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { InjectRepository } from '@nestjs/typeorm';
import { Repository } from 'typeorm';
import { Observable } from 'rxjs';
import { AiCodeGeneratorServiceFactory } from './ai-code-generator-service.factory';
import { CodeParserService } from './code-parser.service';
import { CodeFileSaverService } from './code-file-saver.service';
import { App } from '../../database/entities/app.entity';

export enum CodeGenTypeEnum {
  HTML = 'html',
  MULTI_FILE = 'multi_file',
  VUE_PROJECT = 'vue_project'
}

@Injectable()
export class AiCodeGeneratorFacade {
  private readonly logger = new Logger(AiCodeGeneratorFacade.name);

  constructor(
    private readonly aiCodeGeneratorServiceFactory: AiCodeGeneratorServiceFactory,
    private readonly codeParserService: CodeParserService,
    private readonly codeFileSaverService: CodeFileSaverService,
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

    this.logger.log(`开始生成代码，类型: ${codeGenType}, 应用ID: ${appId}`);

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
          this.logger.error(`代码生成流错误: ${error.message}`, error.stack);
          observer.error(error);
        },
        complete: async () => {
          try {
            // 流式返回完成后，解析和保存代码
            const completeCode = codeBuilder;
            this.logger.log(`代码生成完成，类型: ${codeGenType}, 应用ID: ${appId}, 代码长度: ${completeCode.length} 字符`);
            
            if (completeCode.trim().length === 0) {
              this.logger.warn('生成的代码为空');
              observer.complete();
              return;
            }

            // 解析代码
            const parsedResult = this.codeParserService.parseCode(completeCode, codeGenType);
            this.logger.log('代码解析完成');

            // 验证解析结果
            if (!this.codeParserService.validateParseResult(parsedResult, codeGenType)) {
              throw new Error('代码解析结果验证失败');
            }

            // 保存代码文件
            const outputDir = await this.codeFileSaverService.saveCode(parsedResult, codeGenType, appId);
            this.logger.log(`代码保存完成，输出目录: ${outputDir}`);

            // 获取保存的文件列表
            const savedFiles = await this.codeFileSaverService.getOutputFiles(outputDir);
            this.logger.log(`共保存 ${savedFiles.length} 个文件: ${savedFiles.join(', ')}`);

            observer.complete();
          } catch (error) {
            this.logger.error(`代码处理失败: ${error.message}`, error.stack);
            observer.error(error);
          }
        }
      });
    });
  }

  /**
   * 同步生成代码（非流式）
   */
  async generateAndSaveCode(
    userMessage: string,
    codeGenType: CodeGenTypeEnum,
    appId: number
  ): Promise<string> {
    if (!codeGenType) {
      throw new Error('生成类型不能为空');
    }

    this.logger.log(`开始同步生成代码，类型: ${codeGenType}, 应用ID: ${appId}`);

    try {
      // 根据 appId 获取相应的 AI 服务实例
      const aiCodeGeneratorService = await this.aiCodeGeneratorServiceFactory.getAiCodeGeneratorService(appId, codeGenType);
      
      let result: any;
      
      switch (codeGenType) {
        case CodeGenTypeEnum.HTML:
          result = await aiCodeGeneratorService.generateHtmlCode(userMessage);
          break;
        case CodeGenTypeEnum.MULTI_FILE:
          result = await aiCodeGeneratorService.generateMultiFileCode(userMessage);
          break;
        default:
          throw new Error(`同步模式不支持的生成类型：${codeGenType}`);
      }

      if (!result.success) {
        throw new Error(result.error || '代码生成失败');
      }

      // 解析代码
      const parsedResult = this.codeParserService.parseCode(result.code || result.files, codeGenType);
      
      // 验证解析结果
      if (!this.codeParserService.validateParseResult(parsedResult, codeGenType)) {
        throw new Error('代码解析结果验证失败');
      }

      // 保存代码文件
      const outputDir = await this.codeFileSaverService.saveCode(parsedResult, codeGenType, appId);
      this.logger.log(`同步代码生成完成，输出目录: ${outputDir}`);

      return outputDir;
    } catch (error) {
      this.logger.error(`同步代码生成失败: ${error.message}`, error.stack);
      throw error;
    }
  }
}