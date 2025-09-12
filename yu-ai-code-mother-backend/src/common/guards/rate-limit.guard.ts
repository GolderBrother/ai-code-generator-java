import { Injectable, CanActivate, ExecutionContext, HttpException } from '@nestjs/common';
import { Reflector } from '@nestjs/core';
import { InjectRedis } from '@nestjs-modules/ioredis';
import Redis from 'ioredis';

interface RateLimitOptions {
  rate: number;
  interval: number;
  type: 'user' | 'ip';
  message?: string;
}

@Injectable()
export class RateLimitGuard implements CanActivate {
  constructor(
    private reflector: Reflector,
    @InjectRedis() private readonly redis: Redis,
  ) {}

  async canActivate(context: ExecutionContext): Promise<boolean> {
    const rateLimit = this.reflector.get<RateLimitOptions>('rateLimit', context.getHandler());

    if (!rateLimit) {
      return true;
    }

    const request = context.switchToHttp().getRequest();
    const key = this.getRateLimitKey(request, rateLimit.type);

    const current = await this.redis.incr(key);
    
    if (current === 1) {
      await this.redis.expire(key, rateLimit.interval);
    }

    if (current > rateLimit.rate) {
      const message = rateLimit.message || '请求过于频繁，请稍后再试';
      throw new HttpException(message, 429);
    }

    return true;
  }

  private getRateLimitKey(request: any, type: 'user' | 'ip'): string {
    if (type === 'user' && request.user?.id) {
      return `rate_limit:user:${request.user.id}`;
    }
    
    const ip = this.getClientIp(request);
    return `rate_limit:ip:${ip}`;
  }

  private getClientIp(request: any): string {
    return request.ip || 
           request.connection?.remoteAddress || 
           request.socket?.remoteAddress || 
           request.connection?.socket?.remoteAddress || 
           'unknown';
  }
}

export function RateLimit(options: RateLimitOptions) {
  return (
    target: any,
    propertyKey: string,
    descriptor: PropertyDescriptor,
  ) => {
    Reflect.defineMetadata('rateLimit', options, descriptor.value);
    return descriptor;
  };
}