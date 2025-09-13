import { Injectable } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import NodeCache from 'node-cache';
import { AiCodeGeneratorService } from './ai-code-generator.service';

export enum CodeGenTypeEnum {
  HTML = 'html',
  MULTI_FILE = 'multi_file',
  VUE_PROJECT = 'vue_project'
}

@Injectable()
export class AiCodeGeneratorServiceFactory {
  private serviceCache: NodeCache;

  constructor(private configService: ConfigService) {
    this.serviceCache = new NodeCache({
      stdTTL: 1800, // 30分钟
      maxKeys: 1000
    });
  }

  /**
   * 获取AI代码生成服务实例
   */
  async getAiCodeGeneratorService(appId: number, codeGenType: CodeGenTypeEnum): Promise<AiCodeGeneratorService> {
    const cacheKey = `${appId}_${codeGenType}`;
    let service = this.serviceCache.get<AiCodeGeneratorService>(cacheKey);
    
    if (!service) {
      service = await this.createAiCodeGeneratorService(appId, codeGenType);
      this.serviceCache.set(cacheKey, service);
    }
    
    return service;
  }

  /**
   * 创建AI代码生成服务实例
   */
  private async createAiCodeGeneratorService(appId: number, codeGenType: CodeGenTypeEnum): Promise<AiCodeGeneratorService> {
    const modelProvider = this.configService.get('AI_MODEL_PROVIDER', 'deepseek');
    let apiKey: string;
    let modelName: string;
    let baseUrl: string | undefined;
    let maxTokens: number;
    let temperature: number;

    switch (modelProvider) {
      case 'deepseek':
        apiKey = this.configService.get('DEEPSEEK_API_KEY');
        modelName = this.configService.get('DEEPSEEK_MODEL', 'deepseek-chat');
        baseUrl = this.configService.get('DEEPSEEK_BASE_URL', 'https://api.deepseek.com');
        maxTokens = this.configService.get('DEEPSEEK_MAX_TOKENS', 8192);
        temperature = this.configService.get('DEEPSEEK_TEMPERATURE', 0.1);
        break;
      
      case 'openai':
        apiKey = this.configService.get('OPENAI_API_KEY');
        modelName = this.configService.get('OPENAI_MODEL', 'gpt-4-turbo-preview');
        baseUrl = this.configService.get('OPENAI_BASE_URL');
        maxTokens = this.configService.get('OPENAI_MAX_TOKENS', 4096);
        temperature = this.configService.get('OPENAI_TEMPERATURE', 0.1);
        break;
      
      case 'anthropic':
        apiKey = this.configService.get('ANTHROPIC_API_KEY');
        modelName = this.configService.get('ANTHROPIC_MODEL', 'claude-3-sonnet-20240229');
        maxTokens = this.configService.get('ANTHROPIC_MAX_TOKENS', 4096);
        temperature = this.configService.get('ANTHROPIC_TEMPERATURE', 0.1);
        break;
      
      case 'azure':
        apiKey = this.configService.get('AZURE_OPENAI_API_KEY');
        modelName = this.configService.get('AZURE_OPENAI_MODEL', 'gpt-4');
        baseUrl = this.configService.get('AZURE_OPENAI_ENDPOINT');
        maxTokens = this.configService.get('AZURE_MAX_TOKENS', 4096);
        temperature = this.configService.get('AZURE_TEMPERATURE', 0.1);
        break;
      
      case 'ollama':
        apiKey = ''; // Ollama不需要API Key
        modelName = this.configService.get('OLLAMA_MODEL', 'llama2');
        baseUrl = this.configService.get('OLLAMA_BASE_URL', 'http://localhost:11434');
        maxTokens = this.configService.get('OLLAMA_MAX_TOKENS', 2048);
        temperature = this.configService.get('OLLAMA_TEMPERATURE', 0.1);
        break;
      
      case 'aliyun':
        apiKey = this.configService.get('ALIYUN_DASHSCOPE_API_KEY');
        modelName = this.configService.get('ALIYUN_DASHSCOPE_MODEL', 'qwen-turbo');
        baseUrl = this.configService.get('ALIYUN_DASHSCOPE_BASE_URL', 'https://dashscope.aliyuncs.com/compatible-mode/v1');
        maxTokens = this.configService.get('ALIYUN_MAX_TOKENS', 100);
        temperature = this.configService.get('ALIYUN_TEMPERATURE', 0.1);
        break;
      
      default:
        throw new Error(`不支持的模型提供商: ${modelProvider}`);
    }

    if (!apiKey && modelProvider !== 'ollama') {
      throw new Error(`${modelProvider} API key not configured`);
    }

    const service = new AiCodeGeneratorService(
      apiKey, 
      modelName, 
      codeGenType, 
      appId, 
      modelProvider, 
      baseUrl,
      maxTokens,
      temperature
    );
    
    // 根据代码生成类型加载不同的系统提示词
    const systemPrompt = await this.loadSystemPrompt(codeGenType);
    await service.initialize(systemPrompt);
    
    return service;
  }

  /**
   * 加载系统提示词
   */
  private async loadSystemPrompt(codeGenType: CodeGenTypeEnum): Promise<string> {
    const fs = require('fs').promises;
    const path = require('path');
    
    try {
      let promptFileName: string;
      
      switch (codeGenType) {
        case CodeGenTypeEnum.HTML:
          promptFileName = 'codegen-html-system-prompt.txt';
          break;
        case CodeGenTypeEnum.MULTI_FILE:
          promptFileName = 'codegen-multi-file-system-prompt.txt';
          break;
        case CodeGenTypeEnum.VUE_PROJECT:
          promptFileName = 'codegen-vue-project-system-prompt.txt';
          break;
        default:
          // 默认提示词
          return '你是一个专业的代码生成助手，请根据用户需求生成高质量的代码。';
      }
      
      const promptPath = path.join(__dirname, '../../assets/prompts', promptFileName);
      const promptContent = await fs.readFile(promptPath, 'utf-8');
      return promptContent;
    } catch (error) {
      console.warn(`Failed to load system prompt for ${codeGenType}, using default:`, error.message);
      
      // 如果文件读取失败，使用内置的默认提示词
      switch (codeGenType) {
        case CodeGenTypeEnum.HTML:
          return `你是一个专业的HTML/CSS/JavaScript开发助手。请根据用户需求生成美观、响应式的网页代码。
          生成要求：
          1. 使用现代HTML5和CSS3语法
          2. 确保响应式设计
          3. 代码结构清晰，有适当注释
          4. 使用语义化标签
          5. 避免使用外部库，使用原生JavaScript`;
          
        case CodeGenTypeEnum.MULTI_FILE:
          return `你是一个全栈开发助手，能够生成多文件的项目代码。请根据用户需求生成完整的项目结构。
          生成要求：
          1. 提供完整的项目文件结构
          2. 每个文件都要有清晰的代码组织
          3. 包含必要的配置文件和文档
          4. 代码要符合最佳实践`;
          
        case CodeGenTypeEnum.VUE_PROJECT:
          return `你是一个Vue.js专家，能够生成完整的Vue项目代码。请根据用户需求生成Vue 3项目。
          生成要求：
          1. 使用Vue 3 Composition API
          2. 使用TypeScript
          3. 包含必要的Vue Router和Pinia配置
          4. 代码结构符合Vue官方风格指南`;
          
        default:
          return '你是一个专业的代码生成助手，请根据用户需求生成高质量的代码。';
      }
    }
  }
}