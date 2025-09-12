import { CACHE_MANAGER, Inject, Injectable } from '@nestjs/common';
import { Cache } from 'cache-manager';

export interface CacheOptions {
  ttl?: number;
  prefix?: string;
}

@Injectable()
export class CacheUtil {
  constructor(@Inject(CACHE_MANAGER) private cacheManager: Cache) {}

  async get<T>(key: string, options?: CacheOptions): Promise<T | null> {
    const cacheKey = this.buildKey(key, options?.prefix);
    return await this.cacheManager.get<T>(cacheKey);
  }

  async set<T>(key: string, value: T, options?: CacheOptions): Promise<void> {
    const cacheKey = this.buildKey(key, options?.prefix);
    await this.cacheManager.set(cacheKey, value, options?.ttl);
  }

  async del(key: string, options?: CacheOptions): Promise<void> {
    const cacheKey = this.buildKey(key, options?.prefix);
    await this.cacheManager.del(cacheKey);
  }

  async reset(): Promise<void> {
    await this.cacheManager.reset();
  }

  async wrap<T>(
    key: string, 
    fn: () => Promise<T>, 
    options?: CacheOptions
  ): Promise<T> {
    const cacheKey = this.buildKey(key, options?.prefix);
    return await this.cacheManager.wrap(cacheKey, fn, options?.ttl);
  }

  async getOrSet<T>(
    key: string, 
    fn: () => Promise<T>, 
    options?: CacheOptions
  ): Promise<T> {
    const cached = await this.get<T>(key, options);
    if (cached !== null && cached !== undefined) {
      return cached;
    }
    
    const value = await fn();
    await this.set(key, value, options);
    return value;
  }

  async mget<T>(keys: string[], options?: CacheOptions): Promise<(T | null)[]> {
    const cacheKeys = keys.map(key => this.buildKey(key, options?.prefix));
    const values = await Promise.all(
      cacheKeys.map(key => this.cacheManager.get<T>(key))
    );
    return values;
  }

  async mset(
    data: Array<{ key: string; value: any }>, 
    options?: CacheOptions
  ): Promise<void> {
    await Promise.all(
      data.map(({ key, value }) => 
        this.set(key, value, options)
      )
    );
  }

  async keys(pattern?: string): Promise<string[]> {
    return await this.cacheManager.store.keys(pattern);
  }

  async exists(key: string, options?: CacheOptions): Promise<boolean> {
    const cacheKey = this.buildKey(key, options?.prefix);
    const value = await this.cacheManager.get(cacheKey);
    return value !== null && value !== undefined;
  }

  async ttl(key: string, options?: CacheOptions): Promise<number> {
    const cacheKey = this.buildKey(key, options?.prefix);
    return await this.cacheManager.store.ttl(cacheKey);
  }

  async incr(key: string, options?: CacheOptions): Promise<number> {
    const cacheKey = this.buildKey(key, options?.prefix);
    const current = await this.get<number>(key, options) || 0;
    const newValue = current + 1;
    await this.set(key, newValue, options);
    return newValue;
  }

  async decr(key: string, options?: CacheOptions): Promise<number> {
    const cacheKey = this.buildKey(key, options?.prefix);
    const current = await this.get<number>(key, options) || 0;
    const newValue = Math.max(0, current - 1);
    await this.set(key, newValue, options);
    return newValue;
  }

  // 特定业务的缓存键生成方法
  static generateAppCacheKey(appId: number): string {
    return `app:${appId}`;
  }

  static generateUserCacheKey(userId: number): string {
    return `user:${userId}`;
  }

  static generateSessionCacheKey(sessionId: string): string {
    return `session:${sessionId}`;
  }

  static generateRateLimitKey(type: 'user' | 'ip', identifier: string): string {
    return `rate_limit:${type}:${identifier}`;
  }

  private buildKey(key: string, prefix?: string): string {
    return prefix ? `${prefix}:${key}` : key;
  }
}