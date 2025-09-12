import { Entity, PrimaryGeneratedColumn, Column, CreateDateColumn, UpdateDateColumn } from 'typeorm';

@Entity('app')
export class App {
  @PrimaryGeneratedColumn('increment', { type: 'bigint' })
  id: number;

  @Column({ name: 'appName', type: 'varchar', length: 128 })
  appName: string;

  @Column({ type: 'varchar', length: 1024, nullable: true })
  cover: string;

  @Column({ name: 'initPrompt', type: 'text', nullable: true })
  initPrompt: string;

  @Column({ name: 'codeGenType', type: 'varchar', length: 128 })
  codeGenType: string;

  @Column({ name: 'deployKey', type: 'varchar', length: 64, nullable: true })
  deployKey: string;

  @Column({ name: 'deployedTime', type: 'datetime', nullable: true })
  deployedTime: Date;

  @Column({ type: 'int', default: 0 })
  priority: number;

  @Column({ name: 'userId', type: 'bigint' })
  userId: number;

  @Column({ name: 'editTime', type: 'datetime', nullable: true })
  editTime: Date;

  @CreateDateColumn({ name: 'createTime' })
  createTime: Date;

  @UpdateDateColumn({ name: 'updateTime' })
  updateTime: Date;

  @Column({ name: 'isDelete', type: 'tinyint', default: 0 })
  isDelete: number;
}