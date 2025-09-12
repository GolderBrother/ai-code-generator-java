import { Module } from '@nestjs/common';
import { StaticResourceController } from './static-resource.controller';
import { StaticResourceService } from './static-resource.service';
import { ConfigModule } from '@nestjs/config';

@Module({
  imports: [ConfigModule],
  controllers: [StaticResourceController],
  providers: [StaticResourceService],
  exports: [StaticResourceService],
})
export class StaticResourceModule {}