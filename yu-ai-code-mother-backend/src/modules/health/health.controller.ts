import { Controller, Get } from '@nestjs/common';
import { ApiTags, ApiOperation, ApiResponse } from '@nestjs/swagger';
import * as os from 'os';

@ApiTags('健康检查')
@Controller('health')
export class HealthController {
  
  @Get()
  @ApiOperation({ summary: '健康检查' })
  @ApiResponse({ status: 200, description: '服务正常' })
  checkHealth(): { status: string; timestamp: string; uptime: number } {
    return {
      status: 'OK',
      timestamp: new Date().toISOString(),
      uptime: process.uptime()
    };
  }

  @Get('system')
  @ApiOperation({ summary: '系统信息' })
  @ApiResponse({ status: 200, description: '系统状态' })
  getSystemInfo(): {
    platform: string;
    arch: string;
    freemem: number;
    totalmem: number;
    loadavg: number[];
    cpus: number;
  } {
    return {
      platform: process.platform,
      arch: process.arch,
      freemem: os.freemem(),
      totalmem: os.totalmem(),
      loadavg: os.loadavg(),
      cpus: os.cpus().length
    };
  }

  @Get('version')
  @ApiOperation({ summary: '版本信息' })
  @ApiResponse({ status: 200, description: '版本信息' })
  getVersion(): {
    node: string;
    nest: string;
    env: string;
  } {
    return {
      node: process.version,
      nest: require('@nestjs/core/package.json').version,
      env: process.env.NODE_ENV || 'development'
    };
  }
}