import { Injectable, NotFoundException } from '@nestjs/common';
import { InjectRepository } from '@nestjs/typeorm';
import { Repository } from 'typeorm';
import * as fs from 'fs/promises';
import * as path from 'path';
import { App } from '../../database/entities/app.entity';

export interface DeployConfig {
  deployRootDir: string;
  codeOutputDir: string;
}

@Injectable()
export class DeployService {
  private readonly deployConfig: DeployConfig;

  constructor(
    @InjectRepository(App)
    private readonly appRepository: Repository<App>,
  ) {
    this.deployConfig = {
      deployRootDir: process.env.DEPLOY_ROOT_DIR || './deploy',
      codeOutputDir: process.env.CODE_OUTPUT_DIR || './code-output'
    };
  }

  /**
   * 部署应用
   */
  async deployApp(appId: number): Promise<string> {
    const app = await this.appRepository.findOne({
      where: { id: appId, isDelete: 0 }
    });

    if (!app) {
      throw new NotFoundException('应用不存在');
    }

    // 生成部署密钥
    const deployKey = this.generateDeployKey();
    
    // 更新应用的部署信息
    app.deployKey = deployKey;
    app.deployedTime = new Date();
    await this.appRepository.save(app);

    // 创建部署目录
    const deployDir = path.join(this.deployConfig.deployRootDir, deployKey);
    await fs.mkdir(deployDir, { recursive: true });

    // 复制生成的代码到部署目录
    const sourceDir = this.getAppCodeDir(appId, app.codeGenType);
    await this.copyDirectory(sourceDir, deployDir);

    // 生成部署URL
    const deployUrl = this.generateDeployUrl(deployKey);
    
    return deployUrl;
  }

  /**
   * 获取部署的静态资源
   */
  async getDeployResource(deployKey: string, filePath: string): Promise<{ 
    content: Buffer; 
    contentType: string 
  }> {
    const deployDir = path.join(this.deployConfig.deployRootDir, deployKey);
    const fullPath = path.join(deployDir, filePath);

    // 安全检查：防止目录遍历攻击
    if (!this.isSafePath(deployDir, fullPath)) {
      throw new Error('非法路径访问');
    }

    try {
      const content = await fs.readFile(fullPath);
      const contentType = this.getContentType(filePath);
      
      return { content, contentType };
    } catch (error) {
      if (error.code === 'ENOENT') {
        // 如果文件不存在，尝试返回index.html（SPA支持）
        const indexPath = path.join(deployDir, 'index.html');
        try {
          const content = await fs.readFile(indexPath);
          return { content, contentType: 'text/html' };
        } catch {
          throw new NotFoundException('资源不存在');
        }
      }
      throw error;
    }
  }

  /**
   * 验证部署密钥
   */
  async validateDeployKey(deployKey: string): Promise<App | null> {
    return await this.appRepository.findOne({
      where: { deployKey, isDelete: 0 }
    });
  }

  /**
   * 获取应用的部署状态
   */
  async getAppDeployStatus(appId: number): Promise<{
    deployed: boolean;
    deployKey?: string;
    deployedTime?: Date;
    deployUrl?: string;
  }> {
    const app = await this.appRepository.findOne({
      where: { id: appId, isDelete: 0 }
    });

    if (!app || !app.deployKey) {
      return { deployed: false };
    }

    return {
      deployed: true,
      deployKey: app.deployKey,
      deployedTime: app.deployedTime,
      deployUrl: this.generateDeployUrl(app.deployKey)
    };
  }

  /**
   * 撤销部署
   */
  async revokeDeployment(appId: number): Promise<boolean> {
    const app = await this.appRepository.findOne({
      where: { id: appId, isDelete: 0 }
    });

    if (!app || !app.deployKey) {
      return false;
    }

    // 清理部署目录
    const deployDir = path.join(this.deployConfig.deployRootDir, app.deployKey);
    try {
      await fs.rm(deployDir, { recursive: true, force: true });
    } catch (error) {
      console.error('清理部署目录失败:', error);
    }

    // 清除部署信息
    app.deployKey = null;
    app.deployedTime = null;
    await this.appRepository.save(app);

    return true;
  }

  /**
   * 生成部署密钥
   */
  private generateDeployKey(): string {
    return Math.random().toString(36).substring(2, 10) +
           Math.random().toString(36).substring(2, 10);
  }

  /**
   * 生成部署URL
   */
  private generateDeployUrl(deployKey: string): string {
    const baseUrl = process.env.DEPLOY_BASE_URL || 'http://localhost:3000/deploy';
    return `${baseUrl}/${deployKey}`;
  }

  /**
   * 获取应用的代码目录
   */
  private getAppCodeDir(appId: number, codeGenType: string): string {
    const dirName = `${codeGenType}_${appId}`;
    return path.join(this.deployConfig.codeOutputDir, dirName);
  }

  /**
   * 复制目录
   */
  private async copyDirectory(source: string, destination: string): Promise<void> {
    try {
      await fs.mkdir(destination, { recursive: true });
      
      const entries = await fs.readdir(source, { withFileTypes: true });
      
      for (const entry of entries) {
        const srcPath = path.join(source, entry.name);
        const destPath = path.join(destination, entry.name);
        
        if (entry.isDirectory()) {
          await this.copyDirectory(srcPath, destPath);
        } else {
          await fs.copyFile(srcPath, destPath);
        }
      }
    } catch (error) {
      console.error('复制目录失败:', error);
      throw new Error('部署失败：无法复制代码文件');
    }
  }

  /**
   * 获取内容类型
   */
  private getContentType(filePath: string): string {
    const ext = path.extname(filePath).toLowerCase();
    
    const contentTypes: Record<string, string> = {
      '.html': 'text/html',
      '.css': 'text/css',
      '.js': 'application/javascript',
      '.json': 'application/json',
      '.png': 'image/png',
      '.jpg': 'image/jpeg',
      '.jpeg': 'image/jpeg',
      '.gif': 'image/gif',
      '.svg': 'image/svg+xml',
      '.ico': 'image/x-icon',
      '.ttf': 'font/ttf',
      '.woff': 'font/woff',
      '.woff2': 'font/woff2',
    };

    return contentTypes[ext] || 'application/octet-stream';
  }

  /**
   * 路径安全检查
   */
  private isSafePath(baseDir: string, targetPath: string): boolean {
    const resolvedBase = path.resolve(baseDir);
    const resolvedTarget = path.resolve(targetPath);
    
    return resolvedTarget.startsWith(resolvedBase + path.sep) || 
           resolvedTarget === resolvedBase;
  }
}