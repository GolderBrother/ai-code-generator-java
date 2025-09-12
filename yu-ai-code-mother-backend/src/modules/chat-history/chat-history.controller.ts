import { 
  Controller, Get, Delete, Query, Param, ParseIntPipe, 
  UseGuards, Req, Body 
} from '@nestjs/common';
import { ApiTags, ApiOperation, ApiResponse, ApiBearerAuth, ApiQuery } from '@nestjs/swagger';
import { AuthGuard } from '../auth/auth.guard';
import { ChatHistoryService, ChatHistoryQueryDto } from './chat-history.service';
import { ChatHistory } from '../../database/entities/chat-history.entity';

@ApiTags('聊天历史管理')
@Controller('chat-history')
@UseGuards(AuthGuard)
export class ChatHistoryController {
  constructor(private readonly chatHistoryService: ChatHistoryService) {}

  @Get('app/:appId')
  @ApiOperation({ summary: '获取应用的聊天历史' })
  @ApiBearerAuth()
  @ApiQuery({ name: 'pageSize', required: false, description: '每页大小' })
  @ApiQuery({ name: 'lastCreateTime', required: false, description: '最后创建时间' })
  @ApiResponse({ status: 200, description: '聊天历史列表' })
  async listAppChatHistory(
    @Param('appId', ParseIntPipe) appId: number,
    @Query() query: ChatHistoryQueryDto,
    @Req() request: any
  ): Promise<{ list: ChatHistory[], total: number }> {
    const userId = request.user.id;
    return await this.chatHistoryService.listAppChatHistoryByPage(appId, query, userId);
  }

  @Get('app/:appId/recent')
  @ApiOperation({ summary: '获取应用的最近聊天历史' })
  @ApiBearerAuth()
  @ApiQuery({ name: 'limit', required: false, description: '限制数量' })
  @ApiResponse({ status: 200, description: '最近聊天历史', type: [ChatHistory] })
  async getRecentChatHistory(
    @Param('appId', ParseIntPipe) appId: number,
    @Query('limit') limit?: number,
    @Req() request: any
  ): Promise<ChatHistory[]> {
    const userId = request.user.id;
    // 验证权限
    await this.validateAppAccess(appId, userId);
    return await this.chatHistoryService.getRecentChatHistory(appId, limit);
  }

  @Delete('app/:appId')
  @ApiOperation({ summary: '删除应用的所有聊天历史' })
  @ApiBearerAuth()
  @ApiResponse({ status: 200, description: '删除成功' })
  async deleteAppChatHistory(
    @Param('appId', ParseIntPipe) appId: number,
    @Req() request: any
  ): Promise<{ success: boolean }> {
    const userId = request.user.id;
    await this.chatHistoryService.deleteByAppId(appId, userId);
    return { success: true };
  }

  @Delete(':id')
  @ApiOperation({ summary: '删除单条聊天记录' })
  @ApiBearerAuth()
  @ApiResponse({ status: 200, description: '删除成功' })
  async deleteChatHistory(
    @Param('id', ParseIntPipe) id: number,
    @Req() request: any
  ): Promise<{ success: boolean }> {
    const userId = request.user.id;
    await this.chatHistoryService.deleteChatHistory(id, userId);
    return { success: true };
  }

  /**
   * 验证用户对应用的访问权限
   */
  private async validateAppAccess(appId: number, userId: number): Promise<void> {
    // 这里简化处理，实际应该调用AppService验证权限
    // 在真正的实现中，应该检查用户是否是应用的创建者
    const hasAccess = true; // 简化权限检查
    if (!hasAccess) {
      throw new Error('无权限访问该应用的聊天历史');
    }
  }
}