import { Injectable, NotFoundException } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import * as fs from 'fs';
import * as path from 'path';
import { v4 as uuidv4 } from 'uuid';

interface FileInfo {
  key: string;
  filename: string;
  originalName: string;
  size: number;
  contentType: string;
  bucket: string;
  uploadTime: Date;
  url?: string;
}

@Injectable()
export class StaticResourceService {
  private readonly uploadDir: string;

  constructor(private configService: ConfigService) {
    this.uploadDir = this.configService.get('UPLOAD_DIR') || './uploads';
    this.ensureUploadDir();
  }

  private ensureUploadDir() {
    if (!fs.existsSync(this.uploadDir)) {
      fs.mkdirSync(this.uploadDir, { recursive: true });
    }
  }

  async uploadFile(file: Express.Multer.File, bucket: string = 'default'): Promise<FileInfo> {
    const fileKey = this.generateFileKey(file.originalname);
    const filePath = this.getFilePath(fileKey, bucket);
    
    // 确保存储桶目录存在
    const bucketDir = path.dirname(filePath);
    if (!fs.existsSync(bucketDir)) {
      fs.mkdirSync(bucketDir, { recursive: true });
    }

    // 写入文件
    fs.writeFileSync(filePath, file.buffer);

    const fileInfo: FileInfo = {
      key: fileKey,
      filename: path.basename(filePath),
      originalName: file.originalname,
      size: file.size,
      contentType: file.mimetype,
      bucket,
      uploadTime: new Date(),
      url: this.generateFileUrl(fileKey, bucket)
    };

    // 保存文件元数据（在实际项目中可以存入数据库）
    this.saveFileMetadata(fileInfo);

    return fileInfo;
  }

  async downloadFile(key: string): Promise<{
    stream: fs.ReadStream;
    contentType: string;
    contentLength: number;
    filename: string;
  }> {
    const fileInfo = await this.getFileInfo(key);
    const filePath = this.getFilePath(key, fileInfo.bucket);

    if (!fs.existsSync(filePath)) {
      throw new NotFoundException('文件不存在');
    }

    const stats = fs.statSync(filePath);
    const stream = fs.createReadStream(filePath);

    return {
      stream,
      contentType: fileInfo.contentType,
      contentLength: stats.size,
      filename: fileInfo.originalName
    };
  }

  async getFileInfo(key: string): Promise<FileInfo> {
    const metadataPath = this.getMetadataPath(key);
    
    if (!fs.existsSync(metadataPath)) {
      throw new NotFoundException('文件信息不存在');
    }

    const metadata = fs.readFileSync(metadataPath, 'utf8');
    return JSON.parse(metadata);
  }

  async deleteFile(key: string): Promise<boolean> {
    try {
      const fileInfo = await this.getFileInfo(key);
      const filePath = this.getFilePath(key, fileInfo.bucket);
      const metadataPath = this.getMetadataPath(key);

      if (fs.existsSync(filePath)) {
        fs.unlinkSync(filePath);
      }

      if (fs.existsSync(metadataPath)) {
        fs.unlinkSync(metadataPath);
      }

      return true;
    } catch (error) {
      return false;
    }
  }

  async listFiles(bucket: string = 'default'): Promise<FileInfo[]> {
    const bucketDir = path.join(this.uploadDir, bucket);
    const metadataDir = path.join(this.uploadDir, '.metadata');
    
    if (!fs.existsSync(bucketDir) || !fs.existsSync(metadataDir)) {
      return [];
    }

    const metadataFiles = fs.readdirSync(metadataDir);
    const fileInfos: FileInfo[] = [];

    for (const metadataFile of metadataFiles) {
      if (metadataFile.endsWith('.json')) {
        const metadataPath = path.join(metadataDir, metadataFile);
        const metadata = fs.readFileSync(metadataPath, 'utf8');
        const fileInfo = JSON.parse(metadata);
        
        if (!bucket || fileInfo.bucket === bucket) {
          fileInfos.push(fileInfo);
        }
      }
    }

    return fileInfos;
  }

  private generateFileKey(originalName: string): string {
    const ext = path.extname(originalName);
    const basename = path.basename(originalName, ext);
    const timestamp = Date.now();
    const random = uuidv4().slice(0, 8);
    
    return `${basename}_${timestamp}_${random}${ext}`;
  }

  private getFilePath(key: string, bucket: string): string {
    return path.join(this.uploadDir, bucket, key);
  }

  private getMetadataPath(key: string): string {
    const metadataDir = path.join(this.uploadDir, '.metadata');
    if (!fs.existsSync(metadataDir)) {
      fs.mkdirSync(metadataDir, { recursive: true });
    }
    return path.join(metadataDir, `${key}.json`);
  }

  private saveFileMetadata(fileInfo: FileInfo): void {
    const metadataPath = this.getMetadataPath(fileInfo.key);
    fs.writeFileSync(metadataPath, JSON.stringify(fileInfo, null, 2));
  }

  private generateFileUrl(key: string, bucket: string): string {
    const baseUrl = this.configService.get('FILE_BASE_URL') || 'http://localhost:3000';
    return `${baseUrl}/static-resource/download/${key}`;
  }
}