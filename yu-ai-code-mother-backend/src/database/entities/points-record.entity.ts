import { Entity, PrimaryGeneratedColumn, Column, CreateDateColumn, UpdateDateColumn } from 'typeorm';

@Entity('points_record')
export class PointsRecord {
  @PrimaryGeneratedColumn('increment', { type: 'bigint' })
  id: number;

  @Column({ name: 'userId', type: 'bigint' })
  userId: number;

  @Column({ type: 'varchar', length: 512 })
  description: string;

  @Column({ name: 'pointsChange', type: 'int' })
  pointsChange: number;

  @Column({ name: 'changeType', type: 'varchar', length: 64 })
  changeType: string;

  @Column({ name: 'relatedId', type: 'bigint', nullable: true })
  relatedId: number;

  @CreateDateColumn({ name: 'createTime' })
  createTime: Date;

  @UpdateDateColumn({ name: 'updateTime' })
  updateTime: Date;

  @Column({ name: 'isDelete', type: 'tinyint', default: 0 })
  isDelete: number;
}