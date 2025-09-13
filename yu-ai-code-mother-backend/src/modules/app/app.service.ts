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
      const codeStream = await this.aiCodeGeneratorFacade.generateAndSaveCodeStream(
        message,
        codeGenType,
        appId
      );

      // 7. 包装流式响应，收集AI响应内容并在完成后保存到聊天历史
      return new Observable<string>(observer => {
        let aiResponseContent = '';

        codeStream.subscribe({
          next: (chunk) => {
            aiResponseContent += chunk;
            observer.next(chunk);
          },
          error: (error) => {
            console.error('AI代码生成流错误:', error);
            observer.error(error);
          },
          complete: async () => {
            try {
              // 保存AI响应到聊天历史
              if (aiResponseContent.trim()) {
                await this.chatHistoryService.addChatMessage(
                  appId,
                  aiResponseContent,
                  'ai',
                  userId
                );
              }
              observer.complete();
            } catch (error) {
              console.error('保存AI响应到聊天历史失败:', error);
              // 不阻断流程，只记录错误
              observer.complete();
            }
          }
        });
      });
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
   * 应用部署
   */
  async deployApp(appId: number, userId: number): Promise<string> {
    // 1. 查询应用信息
    const app = await this.getAppById(appId);
    if (!app) {
      throw new NotFoundException('应用不存在');
    }

    // 2. 权限校验，仅本人可以部署自己的应用
    if (app.userId !== userId) {
      throw new ForbiddenException('无权限部署该应用');
    }

    // 3. 检查是否已有 deployKey
    let deployKey = app.deployKey;
    if (!deployKey) {
      // 生成 6 位 deployKey（字母 + 数字）
      deployKey = this.generateRandomString(6);
    }

    // 4. 获取代码生成类型，获取原始代码生成路径
    const codeGenType = app.codeGenType;
    const sourceDirName = `${codeGenType}_${appId}`;
    const sourceDirPath = `./code-output/${sourceDirName}`;

    // 5. 检查路径是否存在
    const fs = require('fs');
    if (!fs.existsSync(sourceDirPath)) {
      throw new Error('应用代码路径不存在，请先生成应用');
    }

    // 6. 复制文件到部署目录
    const deployDirPath = `./deploy/${deployKey}`;
    
    try {
      // 确保部署目录存在
      await fs.promises.mkdir(deployDirPath, { recursive: true });
      
      // 复制文件
      await this.copyDirectory(sourceDirPath, deployDirPath);
      
      // 7. 更新数据库
      app.deployKey = deployKey;
      app.deployedTime = new Date();
      await this.appRepository.save(app);

      // 8. 构建应用访问 URL
      const deployHost = process.env.DEPLOY_BASE_URL || 'http://localhost:8123/api/deploy';
      const appDeployUrl = `${deployHost}/${deployKey}/`;

      return appDeployUrl;
    } catch (error) {
      throw new Error(`应用部署失败：${error.message}`);
    }
  }

  /**
   * 下载应用代码
   */
  async downloadAppCode(appId: number, userId: number, response: any): Promise<void> {
    // 1. 查询应用信息
    const app = await this.getAppById(appId);
    if (!app) {
      throw new NotFoundException('应用不存在');
    }

    // 2. 权限校验：只有应用创建者可以下载代码
    if (app.userId !== userId) {
      throw new ForbiddenException('无权限下载该应用代码');
    }

    // 3. 构建应用代码目录路径
    const codeGenType = app.codeGenType;
    const sourceDirName = `${codeGenType}_${appId}`;
    const sourceDirPath = `./code-output/${sourceDirName}`;

    // 4. 检查代码目录是否存在
    const fs = require('fs');
    if (!fs.existsSync(sourceDirPath)) {
      throw new NotFoundException('应用代码不存在，请先生成代码');
    }

    // 5. 创建ZIP文件并发送
    const archiver = require('archiver');
    const archive = archiver('zip', { zlib: { level: 9 } });

    response.setHeader('Content-Type', 'application/zip');
    response.setHeader('Content-Disposition', `attachment; filename="${appId}.zip"`);

    archive.pipe(response);
    archive.directory(sourceDirPath, false);
    await archive.finalize();
  }

  /**
   * 分页获取精选应用列表
   */
  async findGoodApps(query: AppQueryDto): Promise<[App[], number]> {
    const { current = 1, size = 10, appName } = query;
    
    const queryBuilder = this.appRepository.createQueryBuilder('app')
      .where('app.isDelete = :isDelete', { isDelete: 0 })
      .andWhere('app.priority > :priority', { priority: 0 }) // 精选应用优先级大于0
      .orderBy('app.priority', 'DESC')
      .addOrderBy('app.createTime', 'DESC');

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
   * 管理员删除应用
   */
  async deleteAppByAdmin(id: number): Promise<boolean> {
    const app = await this.getAppById(id);
    if (!app) {
      throw new NotFoundException('应用不存在');
    }

    // 逻辑删除
    app.isDelete = 1;
    await this.appRepository.save(app);
    return true;
  }

  /**
   * 管理员更新应用
   */
  async updateAppByAdmin(id: number, updateDto: AppUpdateDto & { priority?: number }): Promise<App> {
    const app = await this.getAppById(id);
    if (!app) {
      throw new NotFoundException('应用不存在');
    }

    if (updateDto.appName !== undefined) {
      app.appName = updateDto.appName;
    }
    if (updateDto.cover !== undefined) {
      app.cover = updateDto.cover;
    }
    if (updateDto.priority !== undefined) {
      app.priority = updateDto.priority;
    }

    app.editTime = new Date();
    return await this.appRepository.save(app);
  }

  /**
   * 管理员分页获取所有应用列表
   */
  async findAllApps(query: AppQueryDto): Promise<[App[], number]> {
    const { current = 1, size = 10, appName, userId } = query;
    
    const queryBuilder = this.appRepository.createQueryBuilder('app')
      .where('app.isDelete = :isDelete', { isDelete: 0 })
      .orderBy('app.createTime', 'DESC');

    if (appName) {
      queryBuilder.andWhere('app.appName LIKE :appName', { 
        appName: `%${appName}%` 
      });
    }

    if (userId) {
      queryBuilder.andWhere('app.userId = :userId', { userId });
    }

    return await queryBuilder
      .skip((current - 1) * size)
      .take(size)
      .getManyAndCount();
  }

  /**
   * 生成随机字符串
   */
  private generateRandomString(length: number): string {
    const chars = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789';
    let result = '';
    for (let i = 0; i < length; i++) {
      result += chars.charAt(Math.floor(Math.random() * chars.length));
    }
    return result;
  }

  /**
   * 复制目录
   */
  private async copyDirectory(src: string, dest: string): Promise<void> {
    const fs = require('fs').promises;
    const path = require('path');
    
    await fs.mkdir(dest, { recursive: true });
    
    const entries = await fs.readdir(src, { withFileTypes: true });
    
    for (const entry of entries) {
      const srcPath = path.join(src, entry.name);
      const destPath = path.join(dest, entry.name);
      
      if (entry.isDirectory()) {
        await this.copyDirectory(srcPath, destPath);
      } else {
        await fs.copyFile(srcPath, destPath);
      }
    }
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