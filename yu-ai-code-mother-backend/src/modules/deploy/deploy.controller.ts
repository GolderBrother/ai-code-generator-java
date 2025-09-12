import { 
  Controller, Get, Post, Param, Delete, Req, Res, 
  UseGuards, ParseIntPipe, NotFoundException 
} from '@nestjs/common';
import { ApiTags, ApiOperation, ApiResponse, ApiBearerAuth } from '@nestjs/swagger';
import { Response } from 'express';
import { AuthGuard } from '../auth/auth.guard';
import { DeployService } from './deploy.service';

@ApiTags('应用部署')
@Controller('deploy')
export class DeployController {
  constructor(private readonly deployService: DeployService) {}

  @Post('app/:appId')
  @UseGuards(AuthGuard)
  @ApiOperation({ summary: '部署应用' })
  @ApiBearerAuth()
  @ApiResponse({ status: 200, description: '部署成功' })
  async deployApp(
    @Param('appId', ParseIntPipe) appId: number,
    @Req() request: any
  ): Promise<{ deployUrl: string }> {
    const userId = request.user.id;
    
    // 这里应该验证用户对应用的权限
    // 简化处理，直接部署
    
    const deployUrl = await this.deployService.deployApp(appId);
    return { deployUrl };
  }

  @Get('app/:appId/status')
  @UseGuards(AuthGuard)
  @ApiOperation({ summary: '获取应用部署状态' })
  @ApiBearerAuth()
  @ApiResponse({ status: 200, description: '部署状态' })
  async getDeployStatus(
    @Param('appId', ParseIntPipe) appId: number,
    @Req() request: any
  ) {
    const userId = request.user.id;
    
    // 这里应该验证用户对应用的权限
    
    return await this.deployService.getAppDeployStatus(appId);
  }

  @Delete('app/:appId')
  @UseGuards(AuthGuard)
  @ApiOperation({ summary: '撤销应用部署' })
  @ApiBearerAuth()
  @ApiResponse({ status: 200, description: '撤销成功' })
  async revokeDeployment(
    @Param('appId', ParseIntPipe) appId: number,
    @Req() request: any
  ): Promise<{ success: boolean }> {
    const userId = request.user.id;
    
    // 这里应该验证用户对应用的权限
    
    const success = await this.deployService.revokeDeployment(appId);
    return { success };
  }

  @Get(':deployKey/**')
  @ApiOperation({ summary: '访问部署的应用资源' })
  @ApiResponse({ status: 200, description: '资源内容' })
  async serveDeployResource(
    @Param('deployKey') deployKey: string,
    @Req() request: any,
    @Res() response: Response
  ) {
    try {
      // 验证部署密钥
      const app = await this.deployService.validateDeployKey(deployKey);
      if (!app) {
        throw new NotFoundException('部署不存在');
      }

      // 获取请求路径
      const fullPath = request.path;
      const resourcePath = fullPath.substring(`/deploy/${deployKey}`.length);
      
      // 处理根路径重定向
      if (resourcePath === '') {
        response.redirect(301, `${request.originalUrl}/`);
        return;
      }

      // 处理目录访问（以/结尾）
      let filePath = resourcePath;
      if (filePath === '/') {
        filePath = '/index.html';
      }

      // 获取资源内容
      const { content, contentType } = await this.deployService.getDeployResource(deployKey, filePath);
      
      // 设置响应头
      response.setHeader('Content-Type', contentType);
      response.setHeader('Content-Length', content.length);
      response.setHeader('Cache-Control', 'public, max-age=3600');
      
      response.send(content);
    } catch (error) {
      if (error instanceof NotFoundException) {
        response.status(404).send('Not Found');
      } else {
        console.error('部署资源服务错误:', error);
        response.status(500).send('Internal Server Error');
      }
    }
  }
}