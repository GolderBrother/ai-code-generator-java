import { Controller, Get } from '@nestjs/common';
import { VersionService, AppVersionInfo } from './version.service';

@Controller('version')
export class VersionController {
  constructor(private readonly versionService: VersionService) {}

  @Get()
  getVersion(): AppVersionInfo {
    return this.versionService.getVersionInfo();
  }
}


