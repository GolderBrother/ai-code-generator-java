import { Module } from '@nestjs/common';
import { ConfigModule, ConfigService } from '@nestjs/config';
import { TypeOrmModule } from '@nestjs/typeorm';
import { CacheModule } from '@nestjs/cache-manager';
import { ThrottlerModule } from '@nestjs/throttler';
import { ScheduleModule } from '@nestjs/schedule';
import { RedisModule } from '@nestjs-modules/ioredis';

import { getDatabaseConfig } from './config/database.config';
import { getRedisConfig } from './config/redis.config';

// 业务模块
import { AppModule as AppBusinessModule } from './modules/app/app.module';
import { UserModule } from './modules/user/user.module';
import { AuthModule } from './modules/auth/auth.module';
import { AiModule } from './modules/ai/ai.module';
import { ChatHistoryModule } from './modules/chat-history/chat-history.module';
import { PointsModule } from './modules/points/points.module';
import { DeployModule } from './modules/deploy/deploy.module';
import { StaticResourceModule } from './modules/static-resource/static-resource.module';
import { HealthModule } from './modules/health/health.module';
import { VersionModule } from './modules/version/version.module';

const isMinimal = process.env.NEST_MINIMAL === 'true';

@Module({
  imports: [
    // 配置模块
    ConfigModule.forRoot({
      isGlobal: true,
      envFilePath: `.env.${process.env.NODE_ENV || 'development'}`,
    }),
    
    // 数据库配置（最小化模式下禁用）
    ...(!isMinimal ? [
      TypeOrmModule.forRootAsync({
        inject: [ConfigService],
        useFactory: getDatabaseConfig,
      }),
    ] : []),
    
    // Redis配置（最小化模式下禁用）
    ...(!isMinimal ? [
      RedisModule.forRootAsync({
        inject: [ConfigService],
        useFactory: getRedisConfig,
      }),
    ] : []),
    
    // 缓存配置
    CacheModule.register({
      ttl: 600000, // 10分钟
      max: 1000, // 最大缓存数量
      isGlobal: true,
    }),
    
    // 限流配置
    ThrottlerModule.forRoot([{
      ttl: 60000, // 1分钟
      limit: 100, // 每分钟100次请求
    }]),
    
    // 定时任务
    ScheduleModule.forRoot(),
    
    // 业务模块（支持最小化启动以避免未装依赖导致的编译失败）
    ...(isMinimal ? [
      HealthModule,
      VersionModule,
    ] : [
      AppBusinessModule,
      UserModule,
      AuthModule,
      AiModule,
      ChatHistoryModule,
      PointsModule,
      DeployModule,
      StaticResourceModule,
      HealthModule,
      VersionModule,
    ]),
  ],
})
export class AppModule {}