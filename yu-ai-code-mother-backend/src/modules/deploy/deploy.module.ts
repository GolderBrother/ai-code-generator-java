import { Module } from '@nestjs/common';
import { DeployController } from './deploy.controller';
import { DeployService } from './deploy.service';
import { AppModule } from '../app/app.module';

@Module({
  imports: [AppModule],
  controllers: [DeployController],
  providers: [DeployService],
})
export class DeployModule {}