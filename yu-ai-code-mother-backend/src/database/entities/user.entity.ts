import { Entity, PrimaryGeneratedColumn, Column, CreateDateColumn, UpdateDateColumn } from 'typeorm';

@Entity('user')
export class User {
  @PrimaryGeneratedColumn('increment', { type: 'bigint' })
  id: number;

  @Column({ name: 'userAccount', type: 'varchar', length: 128 })
  userAccount: string;

  @Column({ name: 'userPassword', type: 'varchar', length: 512 })
  userPassword: string;

  @Column({ name: 'userName', type: 'varchar', length: 128 })
  userName: string;

  @Column({ name: 'userAvatar', type: 'varchar', length: 1024, nullable: true })
  userAvatar: string;

  @Column({ name: 'userProfile', type: 'text', nullable: true })
  userProfile: string;

  @Column({ name: 'userRole', type: 'varchar', length: 64, default: 'user' })
  userRole: string;

  @Column({ name: 'editTime', type: 'datetime', nullable: true })
  editTime: Date;

  @CreateDateColumn({ name: 'createTime' })
  createTime: Date;

  @UpdateDateColumn({ name: 'updateTime' })
  updateTime: Date;

  @Column({ type: 'int', default: 0 })
  points: number;

  @Column({ name: 'inviteCode', type: 'varchar', length: 64, nullable: true })
  inviteCode: string;

  @Column({ type: 'varchar', length: 128, nullable: true })
  email: string;

  @Column({ name: 'isDelete', type: 'tinyint', default: 0 })
  isDelete: number;
}