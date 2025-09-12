import { Injectable, NotFoundException, ForbiddenException } from '@nestjs/common';
import { InjectRepository } from '@nestjs/typeorm';
import { Repository } from 'typeorm';
import { App } from '../../database/entities/app.entity';
import { User } from '../../database/entities/user.entity';
import { AiCodeGeneratorFacade, CodeGenTypeEnum } from '../ai/ai-code-generator.facade';
import { ChatHistoryService } from '../chat-history/chat-history.service';
import { Observable } from 'rxjs';

export interface AppCreateDto {
  appName: string;
  cover?: string;
  initPrompt?: string;
  codeGenType: string;
  userId: number;
}

export interface AppUpdateDto {
  appName?: string;
  cover?: string;
}

export interface AppQueryDto {
  current?: number;
  size?: number;
  appName?: string;
  userId?: number;
}

@Injectable()
export class AppService {
  constructor(
    @InjectRepository(App)
    private readonly appRepository: Repository<App>,
    private readonly aiCodeGeneratorFacade: AiCodeGeneratorFacade,
    private readonly chatHistoryService: ChatHistoryService,
  ) {}

  /**
   * AI代码生成（流式）- 核心功能
   */
  async chatToGenCode(appId: number, message: string, userId: number): Promise<Observable<string>> {
    // 1. 参数校验
    if (!appId || appId <= 0) {
      throw new Error('应用ID错误');
    }
    if (!message?.trim()) {
      throw new Error('提示词不能为空');
    }

    // 2. 查询应用信息
    const app = await this.appRepository.findOne({ 
      where: { 
        id: appId, 
        isDelete: 0 
      } 
    });
    
    if (!app) {
      throw new NotFoundException('应用不存在');
    }

    // 3. 权限校验，仅本人可以和自己的应用对话
    if (app.userId !== userId) {
      throw new ForbiddenException('无权限访问该应用');
    }

    // 4. 获取应用的代码生成类型
    const codeGenType = this.mapCodeGenType(app.codeGenType);
    if (!codeGenType) {
      throw new Error('应用代码生成类型错误');
    }

    // 5. 在调用 AI 前，先保存用户消息到数据库中
    await this.chatHistoryService.addChatMessage(
      appId,
      message,
      'user',
      userId
    );

    try {
      // 6. 调用 AI 生成代码（流式）
      return await this.aiCodeGeneratorFacade.generateAndSaveCodeStream(
        message,
        codeGenType,
        appId
      );
    } catch (error) {
      console.error('AI代码生成失败:', error);
      throw new Error(`AI代码生成失败: ${error.message}`);
    }
  }

  /**
   * 创建应用
   */
  async createApp(createDto: AppCreateDto): Promise<App> {
    const { appName, cover, initPrompt, codeGenType, userId } = createDto;

    if (!initPrompt?.trim()) {
      throw new Error('初始化prompt不能为空');
    }

    // 构造入库对象
    const app = new App();
    app.appName = appName || initPrompt.substring(0, Math.min(initPrompt.length, 12));
    app.cover = cover;
    app.initPrompt = initPrompt;
    app.codeGenType = codeGenType;
    app.userId = userId;
    app.priority = 0;
    app.isDelete = 0;

    return await this.appRepository.save(app);
  }

  /**
   * 根据ID获取应用
   */
  async getAppById(id: number): Promise<App | null> {
    return await this.appRepository.findOne({ 
      where: { 
        id, 
        isDelete: 0 
      } 
    });
  }

  /**
   * 更新应用
   */
  async updateApp(id: number, updateDto: AppUpdateDto, userId: number): Promise<App> {
    const app = await this.getAppById(id);
    if (!app) {
      throw new NotFoundException('应用不存在');
    }

    // 权限校验
    if (app.userId !== userId) {
      throw new ForbiddenException('无权限更新该应用');
    }

    if (updateDto.appName) {
      app.appName = updateDto.appName;
    }
    if (updateDto.cover !== undefined) {
      app.cover = updateDto.cover;
    }

    app.editTime = new Date();
    return await this.appRepository.save(app);
  }

  /**
   * 删除应用
   */
  async deleteApp(id: number, userId: number): Promise<boolean> {
    const app = await this.getAppById(id);
    if (!app) {
      throw new NotFoundException('应用不存在');
    }

    // 权限校验
    if (app.userId !== userId) {
      throw new ForbiddenException('无权限删除该应用');
    }

    // 逻辑删除
    app.isDelete = 1;
    await this.appRepository.save(app);
    return true;
  }

  /**
   * 分页查询用户的应用列表
   */
  async findUserApps(query: AppQueryDto, userId: number): Promise<[App[], number]> {
    const { current = 1, size = 10, appName } = query;
    
    const queryBuilder = this.appRepository.createQueryBuilder('app')
      .where('app.userId = :userId', { userId })
      .andWhere('app.isDelete = :isDelete', { isDelete: 0 })
      .orderBy('app.createTime', 'DESC');

    if (appName) {
      queryBuilder.andWhere('app.appName LIKE :appName', { 
        appName: `%${appName}%` 
      });
    }

    return await queryBuilder
      .skip((current - 1) * size)
      .take(size)
      .getManyAndCount();
  }

  /**
   * 映射代码生成类型
   */
  private mapCodeGenType(type: string): CodeGenTypeEnum | null {
    switch (type) {
      case 'html':
        return CodeGenTypeEnum.HTML;
      case 'multi_file':
        return CodeGenTypeEnum.MULTI_FILE;
      case 'vue_project':
        return CodeGenTypeEnum.VUE_PROJECT;
      default:
        return null;
    }
  }
}