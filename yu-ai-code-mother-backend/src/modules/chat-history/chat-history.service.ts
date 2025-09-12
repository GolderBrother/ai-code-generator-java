import { Injectable, ForbiddenException, NotFoundException } from '@nestjs/common';
import { InjectRepository } from '@nestjs/typeorm';
import { Repository, MoreThanOrEqual } from 'typeorm';
import { ChatHistory } from '../../database/entities/chat-history.entity';
import { AppService } from '../app/app.service';

export interface ChatHistoryQueryDto {
  pageSize?: number;
  lastCreateTime?: Date;
}

@Injectable()
export class ChatHistoryService {
  constructor(
    @InjectRepository(ChatHistory)
    private readonly chatHistoryRepository: Repository<ChatHistory>,
    private readonly appService: AppService,
  ) {}

  /**
   * 添加聊天消息
   */
  async addChatMessage(appId: number, message: string, messageType: string, userId: number): Promise<boolean> {
    // 基础校验
    if (!appId || appId <= 0) {
      throw new Error('应用ID不能为空');
    }
    if (!message?.trim()) {
      throw new Error('消息内容不能为空');
    }
    if (!messageType) {
      throw new Error('消息类型不能为空');
    }
    if (!userId || userId <= 0) {
      throw new Error('用户ID不能为空');
    }

    // 验证消息类型是否有效
    const validMessageTypes = ['user', 'ai'];
    if (!validMessageTypes.includes(messageType)) {
      throw new Error('不支持的消息类型');
    }

    // 插入数据库
    const chatHistory = new ChatHistory();
    chatHistory.appId = appId;
    chatHistory.message = message;
    chatHistory.messageType = messageType;
    chatHistory.userId = userId;
    chatHistory.isDelete = 0;

    const result = await this.chatHistoryRepository.save(chatHistory);
    return !!result;
  }

  /**
   * 根据应用ID删除聊天历史
   */
  async deleteByAppId(appId: number, userId: number): Promise<boolean> {
    if (!appId || appId <= 0) {
      throw new Error('应用ID不能为空');
    }

    // 验证权限：只有应用创建者可以删除
    const app = await this.appService.getAppById(appId);
    if (!app) {
      throw new NotFoundException('应用不存在');
    }
    if (app.userId !== userId) {
      throw new ForbiddenException('无权限删除该应用的聊天历史');
    }

    // 逻辑删除
    await this.chatHistoryRepository.update(
      { appId },
      { isDelete: 1 }
    );

    return true;
  }

  /**
   * 分页获取应用的聊天历史
   */
  async listAppChatHistoryByPage(
    appId: number,
    query: ChatHistoryQueryDto,
    userId: number
  ): Promise<{ list: ChatHistory[], total: number }> {
    const { pageSize = 20, lastCreateTime } = query;

    if (!appId || appId <= 0) {
      throw new Error('应用ID不能为空');
    }
    if (pageSize <= 0 || pageSize > 50) {
      throw new Error('页面大小必须在1-50之间');
    }

    // 验证权限：只有应用创建者可以查看
    const app = await this.appService.getAppById(appId);
    if (!app) {
      throw new NotFoundException('应用不存在');
    }
    if (app.userId !== userId) {
      throw new ForbiddenException('无权限查看该应用的聊天历史');
    }

    // 构建查询条件
    const where: any = { 
      appId, 
      isDelete: 0 
    };

    if (lastCreateTime) {
      where.createTime = MoreThanOrEqual(lastCreateTime);
    }

    const [list, total] = await this.chatHistoryRepository.findAndCount({
      where,
      order: { createTime: 'DESC' },
      take: pageSize,
    });

    return { list, total };
  }

  /**
   * 获取应用的最近聊天历史
   */
  async getRecentChatHistory(appId: number, limit: number = 10): Promise<ChatHistory[]> {
    return await this.chatHistoryRepository.find({
      where: { 
        appId, 
        isDelete: 0 
      },
      order: { createTime: 'DESC' },
      take: limit,
    });
  }

  /**
   * 根据ID获取聊天记录
   */
  async getChatHistoryById(id: number): Promise<ChatHistory | null> {
    return await this.chatHistoryRepository.findOne({
      where: { id, isDelete: 0 }
    });
  }

  /**
   * 删除单条聊天记录
   */
  async deleteChatHistory(id: number, userId: number): Promise<boolean> {
    const chatHistory = await this.getChatHistoryById(id);
    if (!chatHistory) {
      throw new NotFoundException('聊天记录不存在');
    }

    // 验证权限：只有消息创建者可以删除
    if (chatHistory.userId !== userId) {
      throw new ForbiddenException('无权限删除该聊天记录');
    }

    // 逻辑删除
    await this.chatHistoryRepository.update(
      { id },
      { isDelete: 1 }
    );

    return true;
  }
}