import { Module } from '@nestjs/common';
import { TypeOrmModule } from '@nestjs/typeorm';
import { PointsService } from './points.service';
import { PointsRecord } from '../../database/entities/points-record.entity';

@Module({
  imports: [
    TypeOrmModule.forFeature([PointsRecord]),
  ],
  providers: [PointsService],
  exports: [PointsService],
})
export class PointsModule {}