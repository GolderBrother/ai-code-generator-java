import { Injectable, Logger } from '@nestjs/common';
import { ChatOpenAI } from '@langchain/openai';
import { ChatAnthropic } from '@langchain/community/chat_models/anthropic';
import { ChatOllama } from '@langchain/community/chat_models/ollama';
import { HumanMessage, SystemMessage } from '@langchain/core/messages';
import { RunnableSequence } from '@langchain/core/runnables';
import { StringOutputParser } from '@langchain/core/output_parsers';
import { Observable } from 'rxjs';
import { ToolManager } from './tool-manager.service';
import { CodeGenTypeEnum } from './ai-code-generator-service.factory';

export interface AiCodeGenerationResult {
  success: boolean;
  code?: string;
  error?: string;
  files?: Record<string, string>;
  metadata?: {
    model: string;
    tokensUsed: number;
    generationTime: number;
    cost?: number;
  };
}

@Injectable()
export class AiCodeGeneratorService {
  private readonly logger = new Logger(AiCodeGeneratorService.name);
  private chatModel: any;
  private toolManager: ToolManager;
  private codeGenType: CodeGenTypeEnum;
  private appId: number;
  private isInitialized: boolean = false;
  private modelProvider: string;
  private modelName: string;
  private baseUrl?: string;
  private maxTokens: number;
  private temperature: number;
  private systemPrompt: string;

  constructor(
    private apiKey: string,
    modelName: string,
    codeGenType: CodeGenTypeEnum,
    appId: number,
    provider: string = 'deepseek',
    baseUrl?: string,
    maxTokens: number = 8192,
    temperature: number = 0.1
  ) {
    this.codeGenType = codeGenType;
    this.appId = appId;
    this.modelProvider = provider;
    this.modelName = modelName;
    this.baseUrl = baseUrl;
    this.maxTokens = maxTokens;
    this.temperature = temperature;
    this.toolManager = new ToolManager();
  }

  /**
   * 初始化AI服务
   */
  async initialize(systemPrompt: string): Promise<void> {
    const maxRetries = 3;
    let lastError: Error;

    for (let attempt = 1; attempt <= maxRetries; attempt++) {
      try {
        this.logger.log(`Initializing AI service (attempt ${attempt}/${maxRetries}) for ${this.codeGenType}`);
        
        // 根据不同的模型提供商初始化不同的聊天模型
        this.chatModel = await this.createChatModel();

        // 保存系统提示词
        this.systemPrompt = systemPrompt;

        // 对于Vue项目类型，需要绑定工具
        if (this.codeGenType === CodeGenTypeEnum.VUE_PROJECT) {
          const tools = this.toolManager.getAllTools();
          this.chatModel = this.chatModel.bind({
            tools: tools,
            tool_choice: 'auto',
          });
          this.logger.log(`Bound ${tools.length} tools for Vue project generation`);
        }

        // 测试连接
        await this.withTimeout(
          this.chatModel.invoke([new HumanMessage('ping')]),
          10000,
          'AI service connection timeout'
        );

        this.isInitialized = true;
        this.logger.log(`AI service initialized successfully for ${this.codeGenType}`);
        return;
      } catch (error) {
        lastError = error;
        this.logger.warn(`AI service initialization failed (attempt ${attempt}): ${error.message}`);
        
        if (attempt === maxRetries) {
          break;
        }
        
        // 指数退避重试
        await this.delay(1000 * Math.pow(2, attempt));
      }
    }

    throw new Error(`AI service initialization failed after ${maxRetries} attempts: ${lastError.message}`);
  }

  /**
   * 根据提供商创建聊天模型
   */
  private async createChatModel(): Promise<any> {
    switch (this.modelProvider) {
      case 'deepseek':
      case 'openai':
        return new ChatOpenAI({
          modelName: this.modelName,
          temperature: this.temperature,
          maxTokens: this.maxTokens,
          streaming: true,
          openAIApiKey: this.apiKey,
          configuration: {
            baseURL: this.baseUrl,
          },
        });
      
      case 'anthropic':
        return new ChatAnthropic({
          modelName: this.modelName,
          temperature: this.temperature,
          maxTokens: this.maxTokens,
          streaming: true,
          anthropicApiKey: this.apiKey,
        });
      
      case 'azure':
        return new ChatOpenAI({
          modelName: this.modelName,
          temperature: this.temperature,
          maxTokens: this.maxTokens,
          streaming: true,
          azureOpenAIApiKey: this.apiKey,
          azureOpenAIApiInstanceName: this.baseUrl?.split('/').pop(),
          azureOpenAIApiDeploymentName: this.modelName,
        });
      
      case 'ollama':
        return new ChatOllama({
          model: this.modelName,
          temperature: this.temperature,
          baseUrl: this.baseUrl || 'http://localhost:11434',
        });
      
      case 'aliyun':
        return new ChatOpenAI({
          modelName: this.modelName,
          temperature: this.temperature,
          maxTokens: this.maxTokens,
          streaming: true,
          openAIApiKey: this.apiKey,
          configuration: {
            baseURL: this.baseUrl,
          },
        });
      
      default:
        throw new Error(`不支持的模型提供商: ${this.modelProvider}`);
    }
  }

  /**
   * 生成HTML代码（流式）
   */
  async generateHtmlCodeStream(userMessage: string): Promise<Observable<string>> {
    await this.ensureInitialized();
    
    return new Observable<string>(observer => {
      this.executeWithRetry(
        () => this.chatModel.stream([
          new SystemMessage(this.systemPrompt),
          new HumanMessage(userMessage)
        ]),
        'generateHtmlCodeStream'
      ).then(async responseStream => {
        try {
          for await (const chunk of responseStream) {
            if (chunk.content) {
              observer.next(chunk.content.toString());
            }
          }
          observer.complete();
        } catch (error) {
          this.logger.error(`Stream processing error: ${error.message}`);
          observer.error(error);
        }
      }).catch(error => {
        this.logger.error(`AI generation error: ${error.message}`);
        observer.error(error);
      });
    });
  }

  /**
   * 生成多文件代码（流式）
   */
  async generateMultiFileCodeStream(userMessage: string): Promise<Observable<string>> {
    await this.ensureInitialized();
    
    return new Observable<string>(observer => {
      this.executeWithRetry(
        () => this.chatModel.stream([
          new SystemMessage(this.systemPrompt),
          new HumanMessage(userMessage)
        ]),
        'generateMultiFileCodeStream'
      ).then(async responseStream => {
        try {
          for await (const chunk of responseStream) {
            if (chunk.content) {
              observer.next(chunk.content.toString());
            }
          }
          observer.complete();
        } catch (error) {
          this.logger.error(`Stream processing error: ${error.message}`);
          observer.error(error);
        }
      }).catch(error => {
        this.logger.error(`AI generation error: ${error.message}`);
        observer.error(error);
      });
    });
  }

  /**
   * 生成Vue项目代码（流式）
   */
  async generateVueProjectCodeStream(appId: number, userMessage: string): Promise<Observable<string>> {
    await this.ensureInitialized();
    
    return new Observable<string>(observer => {
      this.executeWithRetry(
        () => this.chatModel.stream([
          new SystemMessage(this.systemPrompt),
          new HumanMessage(userMessage)
        ]),
        'generateVueProjectCodeStream'
      ).then(async responseStream => {
        try {
          for await (const chunk of responseStream) {
            if (chunk.content) {
              observer.next(chunk.content.toString());
            }
          }
          observer.complete();
        } catch (error) {
          this.logger.error(`Stream processing error: ${error.message}`);
          observer.error(error);
        }
      }).catch(error => {
        this.logger.error(`AI generation error: ${error.message}`);
        observer.error(error);
      });
    });
  }

  /**
   * 生成HTML代码（同步）
   */
  async generateHtmlCode(userMessage: string): Promise<AiCodeGenerationResult> {
    await this.ensureInitialized();
    
    try {
      const response = await this.executeWithRetry(
        () => this.chatModel.invoke([
          new SystemMessage(this.systemPrompt),
          new HumanMessage(userMessage)
        ]),
        'generateHtmlCode'
      );
      
      return {
        success: true,
        code: response.content.toString()
      };
    } catch (error) {
      return {
        success: false,
        error: error.message
      };
    }
  }

  /**
   * 生成多文件代码（同步）
   */
  async generateMultiFileCode(userMessage: string): Promise<AiCodeGenerationResult> {
    await this.ensureInitialized();
    
    try {
      const response = await this.executeWithRetry(
        () => this.chatModel.invoke([
          new SystemMessage(this.systemPrompt),
          new HumanMessage(userMessage)
        ]),
        'generateMultiFileCode'
      );
      
      // 这里可以解析响应为多个文件
      const files = this.parseMultiFileResponse(response.content.toString());
      
      return {
        success: true,
        files: files
      };
    } catch (error) {
      return {
        success: false,
        error: error.message
      };
    }
  }

  /**
   * 确保服务已初始化
   */
  private async ensureInitialized(): Promise<void> {
    if (!this.isInitialized) {
      throw new Error('AI service not initialized. Call initialize() first.');
    }
  }

  /**
   * 解析多文件响应
   */
  private parseMultiFileResponse(response: string): Record<string, string> {
    // 简单的多文件解析逻辑
    const files: Record<string, string> = {};
    const lines = response.split('\n');
    let currentFile = '';
    let currentContent = '';
    
    for (const line of lines) {
      if (line.startsWith('// File: ') || line.startsWith('# File: ')) {
        if (currentFile) {
          files[currentFile] = currentContent.trim();
        }
        currentFile = line.replace('// File: ', '').replace('# File: ', '').trim();
        currentContent = '';
      } else {
        currentContent += line + '\n';
      }
    }
    
    if (currentFile) {
      files[currentFile] = currentContent.trim();
    }
    
    return files;
  }

  /**
   * 获取所有可用工具
   */
  getAvailableTools(): any[] {
    return this.toolManager.getAllTools();
  }

  /**
   * 带重试的执行方法
   */
  private async executeWithRetry<T>(
    operation: () => Promise<T>,
    operationName: string,
    maxRetries: number = 3,
    initialDelay: number = 1000
  ): Promise<T> {
    let lastError: Error;

    for (let attempt = 1; attempt <= maxRetries; attempt++) {
      try {
        this.logger.debug(`Executing ${operationName} (attempt ${attempt}/${maxRetries})`);
        return await this.withTimeout(operation(), 30000, `${operationName} timeout`);
      } catch (error) {
        lastError = error;
        this.logger.warn(`${operationName} failed (attempt ${attempt}): ${error.message}`);

        if (attempt === maxRetries) {
          break;
        }

        // 指数退避重试
        await this.delay(initialDelay * Math.pow(2, attempt - 1));
      }
    }

    throw new Error(`${operationName} failed after ${maxRetries} attempts: ${lastError.message}`);
  }

  /**
   * 带超时的执行方法
   */
  private async withTimeout<T>(
    promise: Promise<T>,
    timeoutMs: number,
    timeoutMessage: string = 'Operation timeout'
  ): Promise<T> {
    const timeoutPromise = new Promise<never>((_, reject) => {
      setTimeout(() => reject(new Error(timeoutMessage)), timeoutMs);
    });

    return Promise.race([promise, timeoutPromise]);
  }

  /**
   * 延迟方法
   */
  private async delay(ms: number): Promise<void> {
    return new Promise(resolve => setTimeout(resolve, ms));
  }

  /**
   * 错误处理封装
   */
  private handleError(error: any, context: string): never {
    this.logger.error(`Error in ${context}: ${error.message}`);
    
    // 根据错误类型提供更友好的错误信息
    if (error.message.includes('timeout')) {
      throw new Error(`AI服务响应超时，请稍后重试`);
    } else if (error.message.includes('API key')) {
      throw new Error(`AI服务配置错误，请检查API密钥`);
    } else if (error.message.includes('quota')) {
      throw new Error(`API额度不足，请检查账户余额`);
    } else if (error.message.includes('network')) {
      throw new Error(`网络连接问题，请检查网络设置`);
    }

    throw new Error(`AI服务处理失败: ${error.message}`);
  }
}