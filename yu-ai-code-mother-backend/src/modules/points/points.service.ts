import { Injectable, Logger } from '@nestjs/common';
import { InjectRepository } from '@nestjs/typeorm';
import { Repository } from 'typeorm';
import { PointsRecord } from '../../database/entities/points-record.entity';
import { ConfigService } from '@nestjs/config';

export interface PointsRecordDto {
  userId: number;
  description: string;
  pointsChange: number;
  changeType: string;
  relatedId?: number;
}

export interface PointsRule {
  action: string;
  points: number;
  dailyLimit?: number;
  description: string;
}

@Injectable()
export class PointsService {
  private readonly logger = new Logger(PointsService.name);
  private readonly pointsRules: Record<string, PointsRule>;

  constructor(
    @InjectRepository(PointsRecord)
    private readonly pointsRecordRepository: Repository<PointsRecord>,
    private readonly configService: ConfigService,
  ) {
    this.pointsRules = this.initializePointsRules();
  }

  /**
   * 初始化积分规则
   */
  private initializePointsRules(): Record<string, PointsRule> {
    return {
      SIGN_IN: {
        action: 'SIGN_IN',
        points: this.configService.get('POINTS_SIGN_IN', 10),
        dailyLimit: 1,
        description: '每日签到'
      },
      CREATE_APP: {
        action: 'CREATE_APP',
        points: this.configService.get('POINTS_CREATE_APP', 20),
        description: '创建应用'
      },
      GENERATE_CODE: {
        action: 'GENERATE_CODE',
        points: this.configService.get('POINTS_GENERATE_CODE', -5),
        description: '生成代码消耗'
      },
      DEPLOY_APP: {
        action: 'DEPLOY_APP',
        points: this.configService.get('POINTS_DEPLOY_APP', 30),
        description: '部署应用'
      },
      INVITE_USER: {
        action: 'INVITE_USER',
        points: this.configService.get('POINTS_INVITE_USER', 50),
        description: '邀请用户'
      },
      FEEDBACK: {
        action: 'FEEDBACK',
        points: this.configService.get('POINTS_FEEDBACK', 15),
        description: '提交反馈'
      }
    };
  }

  /**
   * 添加积分记录
   */
  async addPointsRecord(dto: PointsRecordDto): Promise<PointsRecord> {
    const { userId, description, pointsChange, changeType, relatedId } = dto;

    if (!userId || !description || !pointsChange || !changeType) {
      throw new Error('参数不完整');
    }

    // 检查积分余额是否足够（如果是消费）
    if (pointsChange < 0) {
      const totalPoints = await this.getUserTotalPoints(userId);
      if (totalPoints + pointsChange < 0) {
        throw new Error('积分不足');
      }
    }

    const pointsRecord = new PointsRecord();
    pointsRecord.userId = userId;
    pointsRecord.description = description;
    pointsRecord.pointsChange = pointsChange;
    pointsRecord.changeType = changeType;
    pointsRecord.relatedId = relatedId;
    pointsRecord.isDelete = 0;

    const savedRecord = await this.pointsRecordRepository.save(pointsRecord);
    
    this.logger.log(`用户 ${userId} ${pointsChange > 0 ? '获得' : '消耗'} ${Math.abs(pointsChange)} 积分，类型: ${changeType}`);
    
    return savedRecord;
  }

  /**
   * 根据积分规则添加积分
   */
  async addPointsByRule(userId: number, action: string, relatedId?: number, customDescription?: string): Promise<PointsRecord> {
    const rule = this.pointsRules[action];
    if (!rule) {
      throw new Error(`未知的积分规则: ${action}`);
    }

    // 检查每日限制
    if (rule.dailyLimit) {
      const todayCount = await this.getTodayActionCount(userId, action);
      if (todayCount >= rule.dailyLimit) {
        throw new Error(`今日${rule.description}次数已达上限`);
      }
    }

    // 检查积分余额是否足够（如果是消费）
    if (rule.points < 0) {
      const totalPoints = await this.getUserTotalPoints(userId);
      if (totalPoints + rule.points < 0) {
        throw new Error('积分不足');
      }
    }

    const description = customDescription || rule.description;
    
    return await this.addPointsRecord({
      userId,
      description,
      pointsChange: rule.points,
      changeType: action,
      relatedId
    });
  }

  /**
   * 获取用户今日某动作执行次数
   */
  private async getTodayActionCount(userId: number, action: string): Promise<number> {
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    
    const count = await this.pointsRecordRepository
      .createQueryBuilder('record')
      .where('record.userId = :userId', { userId })
      .andWhere('record.changeType = :action', { action })
      .andWhere('record.createTime >= :today', { today })
      .andWhere('record.isDelete = 0')
      .getCount();

    return count;
  }

  /**
   * 获取用户的积分记录
   */
  async getUserPointsRecords(userId: number, limit: number = 20): Promise<PointsRecord[]> {
    return await this.pointsRecordRepository.find({
      where: { 
        userId, 
        isDelete: 0 
      },
      order: { createTime: 'DESC' },
      take: limit,
    });
  }

  /**
   * 获取用户总积分
   */
  async getUserTotalPoints(userId: number): Promise<number> {
    const result = await this.pointsRecordRepository
      .createQueryBuilder('record')
      .select('SUM(record.pointsChange)', 'total')
      .where('record.userId = :userId', { userId })
      .andWhere('record.isDelete = 0')
      .getRawOne();

    return result?.total || 0;
  }

  /**
   * 根据类型获取积分记录
   */
  async getPointsRecordsByType(userId: number, changeType: string): Promise<PointsRecord[]> {
    return await this.pointsRecordRepository.find({
      where: { 
        userId, 
        changeType, 
        isDelete: 0 
      },
      order: { createTime: 'DESC' },
    });
  }

  /**
   * 删除积分记录（逻辑删除）
   */
  async deletePointsRecord(id: number, userId: number): Promise<boolean> {
    const record = await this.pointsRecordRepository.findOne({
      where: { id, isDelete: 0 }
    });

    if (!record) {
      throw new Error('积分记录不存在');
    }

    if (record.userId !== userId) {
      throw new Error('无权限删除该积分记录');
    }

    await this.pointsRecordRepository.update(
      { id },
      { isDelete: 1 }
    );

    return true;
  }

  /**
   * 获取积分变化统计
   */
  async getPointsStatistics(userId: number): Promise<{
    total: number;
    earned: number;
    spent: number;
    byType: Record<string, number>;
    dailyEarned: number;
    dailySpent: number;
    monthlyEarned: number;
    monthlySpent: number;
  }> {
    const records = await this.getUserPointsRecords(userId, 1000);
    
    let earned = 0;
    let spent = 0;
    let dailyEarned = 0;
    let dailySpent = 0;
    let monthlyEarned = 0;
    let monthlySpent = 0;
    const byType: Record<string, number> = {};

    const today = new Date();
    today.setHours(0, 0, 0, 0);
    
    const thisMonth = new Date();
    thisMonth.setDate(1);
    thisMonth.setHours(0, 0, 0, 0);

    records.forEach(record => {
      if (record.pointsChange > 0) {
        earned += record.pointsChange;
        // 今日统计
        if (record.createTime >= today) {
          dailyEarned += record.pointsChange;
        }
        // 本月统计
        if (record.createTime >= thisMonth) {
          monthlyEarned += record.pointsChange;
        }
      } else {
        spent += Math.abs(record.pointsChange);
        // 今日统计
        if (record.createTime >= today) {
          dailySpent += Math.abs(record.pointsChange);
        }
        // 本月统计
        if (record.createTime >= thisMonth) {
          monthlySpent += Math.abs(record.pointsChange);
        }
      }

      if (!byType[record.changeType]) {
        byType[record.changeType] = 0;
      }
      byType[record.changeType] += record.pointsChange;
    });

    return {
      total: earned - spent,
      earned,
      spent,
      byType,
      dailyEarned,
      dailySpent,
      monthlyEarned,
      monthlySpent,
    };
  }

  /**
   * 获取所有积分规则
   */
  getAllPointsRules(): Record<string, PointsRule> {
    return this.pointsRules;
  }

  /**
   * 批量添加积分记录（用于系统奖励等）
   */
  async batchAddPoints(records: PointsRecordDto[]): Promise<PointsRecord[]> {
    const results: PointsRecord[] = [];
    
    for (const record of records) {
      try {
        const savedRecord = await this.addPointsRecord(record);
        results.push(savedRecord);
      } catch (error) {
        this.logger.error(`批量添加积分记录失败: ${error.message}`);
        // 继续处理其他记录
      }
    }
    
    return results;
  }

  /**
   * 检查用户是否有足够的积分
   */
  async hasSufficientPoints(userId: number, requiredPoints: number): Promise<boolean> {
    const totalPoints = await this.getUserTotalPoints(userId);
    return totalPoints >= requiredPoints;
  }

  /**
   * 积分转账（用户间）
   */
  async transferPoints(fromUserId: number, toUserId: number, points: number, description: string = '积分转账'): Promise<boolean> {
    if (points <= 0) {
      throw new Error('转账积分必须大于0');
    }

    // 检查发送方余额
    const hasEnough = await this.hasSufficientPoints(fromUserId, points);
    if (!hasEnough) {
      throw new Error('积分不足');
    }

    // 开始事务处理
    const queryRunner = this.pointsRecordRepository.manager.connection.createQueryRunner();
    await queryRunner.connect();
    await queryRunner.startTransaction();

    try {
      // 扣除发送方积分
      await this.addPointsRecord({
        userId: fromUserId,
        description: `${description} - 转出给用户 ${toUserId}`,
        pointsChange: -points,
        changeType: 'TRANSFER_OUT'
      });

      // 增加接收方积分
      await this.addPointsRecord({
        userId: toUserId,
        description: `${description} - 来自用户 ${fromUserId}`,
        pointsChange: points,
        changeType: 'TRANSFER_IN'
      });

      await queryRunner.commitTransaction();
      this.logger.log(`用户 ${fromUserId} 向用户 ${toUserId} 转账 ${points} 积分成功`);
      return true;
    } catch (error) {
      await queryRunner.rollbackTransaction();
      this.logger.error(`积分转账失败: ${error.message}`);
      throw new Error(`积分转账失败: ${error.message}`);
    } finally {
      await queryRunner.release();
    }
  }

  /**
   * 获取积分排行榜
   */
  async getPointsLeaderboard(limit: number = 10): Promise<Array<{ userId: number; totalPoints: number }>> {
    const result = await this.pointsRecordRepository
      .createQueryBuilder('record')
      .select('record.userId', 'userId')
      .addSelect('SUM(record.pointsChange)', 'totalPoints')
      .where('record.isDelete = 0')
      .groupBy('record.userId')
      .orderBy('totalPoints', 'DESC')
      .limit(limit)
      .getRawMany();

    return result.map(item => ({
      userId: item.userId,
      totalPoints: parseInt(item.totalPoints) || 0
    }));
  }
}