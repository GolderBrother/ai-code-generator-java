import { Entity, PrimaryGeneratedColumn, Column, CreateDateColumn, UpdateDateColumn } from 'typeorm';

@Entity('chat_history')
export class ChatHistory {
  @PrimaryGeneratedColumn('increment', { type: 'bigint' })
  id: number;

  @Column({ type: 'text' })
  message: string;

  @Column({ name: 'messageType', type: 'varchar', length: 32 })
  messageType: string;

  @Column({ name: 'appId', type: 'bigint' })
  appId: number;

  @Column({ name: 'userId', type: 'bigint' })
  userId: number;

  @CreateDateColumn({ name: 'createTime' })
  createTime: Date;

  @UpdateDateColumn({ name: 'updateTime' })
  updateTime: Date;

  @Column({ name: 'isDelete', type: 'tinyint', default: 0 })
  isDelete: number;
}