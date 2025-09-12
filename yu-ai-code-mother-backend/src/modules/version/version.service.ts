import { Injectable } from '@nestjs/common';
import * as fs from 'fs';
import * as path from 'path';

export interface AppVersionInfo {
  name: string;
  version: string;
  buildTime?: string;
  gitCommit?: string;
  env: string;
}

@Injectable()
export class VersionService {
  getVersionInfo(): AppVersionInfo {
    const pkgPath = path.join(process.cwd(), 'package.json');
    let name = 'app';
    let version = '0.0.0';
    try {
      const content = fs.readFileSync(pkgPath, 'utf8');
      const pkg = JSON.parse(content);
      name = pkg.name || name;
      version = pkg.version || version;
    } catch {
      // ignore file read errors and use defaults
    }
    return {
      name,
      version,
      buildTime: process.env.BUILD_TIME,
      gitCommit: process.env.GIT_COMMIT,
      env: process.env.NODE_ENV || 'development',
    };
  }
}


