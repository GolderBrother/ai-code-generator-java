import { 
  Controller, Get, Post, Put, Delete, Body, Param, Query, 
  UseGuards, Sse, Req, HttpStatus, ParseIntPipe 
} from '@nestjs/common';
import { ApiTags, ApiOperation, ApiResponse, ApiQuery } from '@nestjs/swagger';
import { Observable } from 'rxjs';
import { Request } from 'express';
import { AuthGuard } from '../auth/auth.guard';
import { AppService, AppCreateDto, AppUpdateDto, AppQueryDto } from './app.service';
import { App } from '../../database/entities/app.entity';

@ApiTags('应用管理')
@Controller('app')
@UseGuards(AuthGuard)
export class AppController {
  constructor(private readonly appService: AppService) {}

  @Get('chat/gen/code')
  @ApiOperation({ summary: 'AI代码生成（流式）' })
  @ApiQuery({ name: 'appId', description: '应用ID', type: Number })
  @ApiQuery({ name: 'message', description: '提示词消息', type: String })
  @ApiResponse({ status: 200, description: '代码生成流式响应' })
  @Sse()
  async chatToGenCode(
    @Query('appId', ParseIntPipe) appId: number,
    @Query('message') message: string,
    @Req() request: any
  ): Promise<Observable<{ data: string }>> {
    const userId = request.user.id;
    
    return new Observable(observer => {
      this.appService.chatToGenCode(appId, message, userId)
        .then(stream => {
          stream.subscribe({
            next: (chunk) => {
              observer.next({ data: JSON.stringify({ d: chunk }) });
            },
            error: (error) => {
              console.error('AI代码生成错误:', error);
              observer.error(error);
            },
            complete: () => {
              // 发送结束事件
              observer.next({ 
                data: '', 
                type: 'done' 
              } as any);
              observer.complete();
            }
          });
        })
        .catch(error => {
          observer.error(error);
        });
    });
  }

  @Post()
  @ApiOperation({ summary: '创建应用' })
  @ApiResponse({ status: 201, description: '创建成功', type: App })
  async createApp(
    @Body() createDto: AppCreateDto,
    @Req() request: any
  ): Promise<App> {
    const userId = request.user.id;
    return await this.appService.createApp({ ...createDto, userId });
  }

  @Get(':id')
  @ApiOperation({ summary: '获取应用详情' })
  @ApiResponse({ status: 200, description: '应用详情', type: App })
  async getApp(
    @Param('id', ParseIntPipe) id: number
  ): Promise<App> {
    const app = await this.appService.getAppById(id);
    if (!app) {
      throw new Error('应用不存在');
    }
    return app;
  }

  @Put(':id')
  @ApiOperation({ summary: '更新应用' })
  @ApiResponse({ status: 200, description: '更新成功', type: App })
  async updateApp(
    @Param('id', ParseIntPipe) id: number,
    @Body() updateDto: AppUpdateDto,
    @Req() request: any
  ): Promise<App> {
    const userId = request.user.id;
    return await this.appService.updateApp(id, updateDto, userId);
  }

  @Delete(':id')
  @ApiOperation({ summary: '删除应用' })
  @ApiResponse({ status: 200, description: '删除成功' })
  async deleteApp(
    @Param('id', ParseIntPipe) id: number,
    @Req() request: any
  ): Promise<{ success: boolean }> {
    const userId = request.user.id;
    await this.appService.deleteApp(id, userId);
    return { success: true };
  }

  @Post('my/list/page')
  @ApiOperation({ summary: '分页获取我的应用' })
  @ApiResponse({ status: 200, description: '应用列表' })
  async getMyApps(
    @Body() queryDto: AppQueryDto,
    @Req() request: any
  ): Promise<{ list: App[], total: number, current: number, size: number }> {
    const userId = request.user.id;
    const [list, total] = await this.appService.findUserApps(queryDto, userId);
    
    return {
      list,
      total,
      current: queryDto.current || 1,
      size: queryDto.size || 10
    };
  }
}