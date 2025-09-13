import { 
  Controller, Get, Post, Put, Delete, Body, Param, Query, 
  UseGuards, Sse, Req, Res, HttpStatus, ParseIntPipe, HttpException 
} from '@nestjs/common';
import { ApiTags, ApiOperation, ApiResponse, ApiQuery } from '@nestjs/swagger';
import { Observable } from 'rxjs';
import { Request } from 'express';
import { AuthGuard } from '../auth/auth.guard';
import { RateLimitGuard } from '../../common/guards/rate-limit.guard';
import { RateLimit } from '../../common/decorators/rate-limit.decorator';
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
  @RateLimit({
    limitType: 'user',
    rate: 5,
    rateInterval: 60,
    message: 'AI 对话请求过于频繁，请稍后再试'
  })
  @UseGuards(RateLimitGuard)
  @Sse()
  async chatToGenCode(
    @Query('appId', ParseIntPipe) appId: number,
    @Query('message') message: string,
    @Req() request: any
  ): Promise<Observable<{ data: string }>> {
    // 参数校验
    if (!appId || appId <= 0) {
      throw new HttpException('应用 id 错误', HttpStatus.BAD_REQUEST);
    }
    if (!message?.trim()) {
      throw new HttpException('提示词不能为空', HttpStatus.BAD_REQUEST);
    }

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
          console.error('AI代码生成服务错误:', error);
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

  @Post('my/list/page/vo')
  @ApiOperation({ summary: '分页获取我的应用' })
  @ApiResponse({ status: 200, description: '应用列表' })
  async getMyApps(
    @Body() queryDto: AppQueryDto,
    @Req() request: any
  ): Promise<{ records: App[], total: number, current: number, size: number }> {
    const userId = request.user.id;
    
    // 限制每页最多 20 个
    if (queryDto.size && queryDto.size > 20) {
      throw new HttpException('每页最多查询 20 个应用', HttpStatus.BAD_REQUEST);
    }
    
    const [list, total] = await this.appService.findUserApps(queryDto, userId);
    
    return {
      records: list,
      total,
      current: queryDto.current || 1,
      size: queryDto.size || 10
    };
  }

  @Post('deploy')
  @ApiOperation({ summary: '应用部署' })
  @ApiResponse({ status: 200, description: '部署成功，返回部署URL' })
  async deployApp(
    @Body() deployRequest: { appId: number },
    @Req() request: any
  ): Promise<{ data: string }> {
    if (!deployRequest.appId || deployRequest.appId <= 0) {
      throw new HttpException('应用ID不能为空', HttpStatus.BAD_REQUEST);
    }

    const userId = request.user.id;
    const deployUrl = await this.appService.deployApp(deployRequest.appId, userId);
    
    return { data: deployUrl };
  }

  @Get('download/:appId')
  @ApiOperation({ summary: '下载应用代码' })
  @ApiResponse({ status: 200, description: '代码文件下载' })
  async downloadAppCode(
    @Param('appId', ParseIntPipe) appId: number,
    @Req() request: any,
    @Res() response: any
  ): Promise<void> {
    const userId = request.user.id;
    await this.appService.downloadAppCode(appId, userId, response);
  }

  @Post('good/list/page/vo')
  @ApiOperation({ summary: '分页获取精选应用列表' })
  @ApiResponse({ status: 200, description: '精选应用列表' })
  async listGoodApps(
    @Body() queryDto: AppQueryDto
  ): Promise<{ records: App[], total: number, current: number, size: number }> {
    // 限制每页最多 20 个
    if (queryDto.size && queryDto.size > 20) {
      throw new HttpException('每页最多查询 20 个应用', HttpStatus.BAD_REQUEST);
    }

    const [list, total] = await this.appService.findGoodApps(queryDto);
    
    return {
      records: list,
      total,
      current: queryDto.current || 1,
      size: queryDto.size || 10
    };
  }

  // 管理员接口
  @Post('admin/delete')
  @ApiOperation({ summary: '管理员删除应用' })
  @ApiResponse({ status: 200, description: '删除成功' })
  // @UseGuards(AdminGuard) // TODO: 实现管理员守卫
  async deleteAppByAdmin(
    @Body() deleteRequest: { id: number }
  ): Promise<{ success: boolean }> {
    if (!deleteRequest.id || deleteRequest.id <= 0) {
      throw new HttpException('应用ID不能为空', HttpStatus.BAD_REQUEST);
    }

    await this.appService.deleteAppByAdmin(deleteRequest.id);
    return { success: true };
  }

  @Post('admin/update')
  @ApiOperation({ summary: '管理员更新应用' })
  @ApiResponse({ status: 200, description: '更新成功' })
  // @UseGuards(AdminGuard) // TODO: 实现管理员守卫
  async updateAppByAdmin(
    @Body() updateRequest: AppUpdateDto & { id: number }
  ): Promise<{ success: boolean }> {
    if (!updateRequest.id) {
      throw new HttpException('应用ID不能为空', HttpStatus.BAD_REQUEST);
    }

    await this.appService.updateAppByAdmin(updateRequest.id, updateRequest);
    return { success: true };
  }

  @Post('admin/list/page/vo')
  @ApiOperation({ summary: '管理员分页获取应用列表' })
  @ApiResponse({ status: 200, description: '应用列表' })
  // @UseGuards(AdminGuard) // TODO: 实现管理员守卫
  async listAppsByAdmin(
    @Body() queryDto: AppQueryDto
  ): Promise<{ records: App[], total: number, current: number, size: number }> {
    const [list, total] = await this.appService.findAllApps(queryDto);
    
    return {
      records: list,
      total,
      current: queryDto.current || 1,
      size: queryDto.size || 10
    };
  }

  @Get('admin/get/vo')
  @ApiOperation({ summary: '管理员根据ID获取应用详情' })
  @ApiResponse({ status: 200, description: '应用详情' })
  // @UseGuards(AdminGuard) // TODO: 实现管理员守卫
  async getAppByAdmin(
    @Query('id', ParseIntPipe) id: number
  ): Promise<App> {
    const app = await this.appService.getAppById(id);
    if (!app) {
      throw new HttpException('应用不存在', HttpStatus.NOT_FOUND);
    }
    return app;
  }
}