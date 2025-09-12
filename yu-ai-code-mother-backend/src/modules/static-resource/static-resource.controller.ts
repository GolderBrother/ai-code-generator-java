import { Controller, Post, Get, Delete, Param, Body, UseInterceptors, UploadedFile, StreamableFile, Res } from '@nestjs/common';
import { FileInterceptor } from '@nestjs/platform-express';
import { ApiTags, ApiOperation, ApiResponse, ApiConsumes, ApiBody } from '@nestjs/swagger';
import { Response } from 'express';
import { StaticResourceService } from './static-resource.service';
import { AuthGuard } from '../auth/auth.guard';
import { UseGuards } from '@nestjs/common';

@ApiTags('静态资源管理')
@Controller('static-resource')
@UseGuards(AuthGuard)
export class StaticResourceController {
  constructor(private readonly staticResourceService: StaticResourceService) {}

  @Post('upload')
  @ApiOperation({ summary: '上传文件' })
  @ApiConsumes('multipart/form-data')
  @ApiBody({
    schema: {
      type: 'object',
      properties: {
        file: {
          type: 'string',
          format: 'binary',
        },
        bucket: {
          type: 'string',
          description: '存储桶名称',
        },
      },
    },
  })
  @UseInterceptors(FileInterceptor('file'))
  async uploadFile(
    @UploadedFile() file: Express.Multer.File,
    @Body('bucket') bucket?: string,
  ) {
    return await this.staticResourceService.uploadFile(file, bucket);
  }

  @Get('download/:key')
  @ApiOperation({ summary: '下载文件' })
  async downloadFile(
    @Param('key') key: string,
    @Res({ passthrough: true }) res: Response,
  ) {
    const fileInfo = await this.staticResourceService.downloadFile(key);
    
    res.set({
      'Content-Type': fileInfo.contentType,
      'Content-Disposition': `attachment; filename="${fileInfo.filename}"`,
      'Content-Length': fileInfo.contentLength,
    });

    return new StreamableFile(fileInfo.stream);
  }

  @Get('info/:key')
  @ApiOperation({ summary: '获取文件信息' })
  async getFileInfo(@Param('key') key: string) {
    return await this.staticResourceService.getFileInfo(key);
  }

  @Delete(':key')
  @ApiOperation({ summary: '删除文件' })
  async deleteFile(@Param('key') key: string) {
    return await this.staticResourceService.deleteFile(key);
  }

  @Get('list')
  @ApiOperation({ summary: '获取文件列表' })
  async listFiles(@Body('bucket') bucket?: string) {
    return await this.staticResourceService.listFiles(bucket);
  }
}