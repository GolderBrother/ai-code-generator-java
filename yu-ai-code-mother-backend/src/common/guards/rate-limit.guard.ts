import { Injectable, CanActivate, ExecutionContext, HttpException, Logger } from '@nestjs/common';
import { Reflector } from '@nestjs/core';
import Redis from 'ioredis';
import { RATE_LIMIT_KEY, RateLimitOptions } from '../decorators/rate-limit.decorator';

@Injectable()
export class RateLimitGuard implements CanActivate {
  private readonly logger = new Logger(RateLimitGuard.name);
  private redis: Redis;

  constructor(private reflector: Reflector) {
    // 创建Redis连接
    this.redis = new Redis({
      host: process.env.REDIS_HOST || 'localhost',
      port: parseInt(process.env.REDIS_PORT) || 6379,
      password: process.env.REDIS_PASSWORD || undefined,
      db: parseInt(process.env.REDIS_DATABASE) || 0,
    });
  }

  async canActivate(context: ExecutionContext): Promise<boolean> {
    const rateLimitOptions = this.reflector.get<RateLimitOptions>(
      RATE_LIMIT_KEY,
      context.getHandler()
    );

    if (!rateLimitOptions) {
      return true;
    }

    const request = context.switchToHttp().getRequest();
    const { limitType, rate, rateInterval, message } = rateLimitOptions;
    
    // 构建限流key
    let key: string;
    if (limitType === 'user') {
      if (!request.user?.id) {
        throw new HttpException('用户未登录', 401);
      }
      key = `rate_limit:user:${request.user.id}`;
    } else {
      const ip = this.getClientIp(request);
      key = `rate_limit:ip:${ip}`;
    }

    try {
      // 获取当前计数
      const current = await this.redis.incr(key);
      
      // 如果是第一次访问，设置过期时间
      if (current === 1) {
        await this.redis.expire(key, rateInterval);
      }

      // 检查是否超过限制
      if (current > rate) {
        const errorMessage = message || `请求过于频繁，每${rateInterval}秒最多${rate}次请求，请稍后再试`;
        this.logger.warn(`Rate limit exceeded for key: ${key}, current: ${current}, limit: ${rate}`);
        throw new HttpException(errorMessage, 429);
      }

      this.logger.debug(`Rate limit check passed for key: ${key}, current: ${current}/${rate}`);
      return true;
    } catch (error) {
      if (error instanceof HttpException) {
        throw error;
      }
      
      this.logger.error(`Rate limit check failed for key: ${key}`, error);
      // Redis连接失败时，允许请求通过，避免影响正常业务
      return true;
    }
  }

  private getClientIp(request: any): string {
    return request.ip || 
           request.connection?.remoteAddress || 
           request.socket?.remoteAddress || 
           request.connection?.socket?.remoteAddress || 
           'unknown';
  }
}