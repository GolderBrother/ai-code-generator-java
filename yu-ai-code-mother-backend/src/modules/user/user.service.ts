import { Injectable, ConflictException, UnauthorizedException } from '@nestjs/common';
import { InjectRepository } from '@nestjs/typeorm';
import { Repository } from 'typeorm';
import * as bcrypt from 'bcryptjs';
import { User } from '../../database/entities/user.entity';
import { PointsService } from '../points/points.service';

export interface UserRegisterDto {
  userAccount: string;
  userPassword: string;
  checkPassword: string;
}

export interface UserLoginDto {
  userAccount: string;
  userPassword: string;
}

export interface UserUpdateDto {
  userName?: string;
  userAvatar?: string;
  userProfile?: string;
  email?: string;
}

@Injectable()
export class UserService {
  constructor(
    @InjectRepository(User)
    private readonly userRepository: Repository<User>,
    private readonly pointsService: PointsService,
  ) {}

  /**
   * 用户注册
   */
  async userRegister(registerDto: UserRegisterDto): Promise<number> {
    const { userAccount, userPassword, checkPassword } = registerDto;

    // 1. 校验参数
    if (!userAccount || !userPassword || !checkPassword) {
      throw new Error('参数为空');
    }
    if (userAccount.length < 4) {
      throw new Error('账号长度过短');
    }
    if (userPassword.length < 8 || checkPassword.length < 8) {
      throw new Error('密码长度过短');
    }
    if (userPassword !== checkPassword) {
      throw new Error('两次输入的密码不一致');
    }

    // 2. 查询用户是否已存在
    const existingUser = await this.userRepository.findOne({
      where: { userAccount, isDelete: 0 }
    });
    
    if (existingUser) {
      throw new ConflictException('账号重复');
    }

    // 3. 加密密码
    const encryptPassword = await this.encryptPassword(userPassword);

    // 4. 创建用户，插入数据库
    const user = new User();
    user.userAccount = userAccount;
    user.userPassword = encryptPassword;
    user.userName = '无名';
    user.userRole = 'user';
    user.points = 30; // 注册送30积分
    user.inviteCode = this.generateInviteCode();

    const savedUser = await this.userRepository.save(user);

    // 5. 添加注册积分记录
    await this.pointsService.addPointsRecord({
      userId: savedUser.id,
      description: '用户注册',
      pointsChange: 30,
      changeType: 'REGISTER',
    });

    return savedUser.id;
  }

  /**
   * 用户登录
   */
  async userLogin(loginDto: UserLoginDto): Promise<User> {
    const { userAccount, userPassword } = loginDto;

    // 1. 校验参数
    if (!userAccount || !userPassword) {
      throw new Error('参数为空');
    }

    // 2. 查询用户
    const user = await this.userRepository.findOne({
      where: { userAccount, isDelete: 0 }
    });

    if (!user) {
      throw new UnauthorizedException('账号或密码错误');
    }

    // 3. 验证密码
    const isPasswordValid = await this.validatePassword(userPassword, user.userPassword);
    if (!isPasswordValid) {
      throw new UnauthorizedException('账号或密码错误');
    }

    // 4. 返回用户信息（排除密码）
    const { userPassword: _, ...userWithoutPassword } = user;
    return userWithoutPassword as User;
  }

  /**
   * 根据ID获取用户
   */
  async getUserById(id: number): Promise<User | null> {
    return await this.userRepository.findOne({
      where: { id, isDelete: 0 },
      select: ['id', 'userAccount', 'userName', 'userAvatar', 'userProfile', 'userRole', 'points', 'inviteCode', 'email', 'createTime']
    });
  }

  /**
   * 更新用户信息
   */
  async updateUser(id: number, updateDto: UserUpdateDto): Promise<User> {
    const user = await this.getUserById(id);
    if (!user) {
      throw new Error('用户不存在');
    }

    if (updateDto.userName) {
      user.userName = updateDto.userName;
    }
    if (updateDto.userAvatar !== undefined) {
      user.userAvatar = updateDto.userAvatar;
    }
    if (updateDto.userProfile !== undefined) {
      user.userProfile = updateDto.userProfile;
    }
    if (updateDto.email !== undefined) {
      user.email = updateDto.email;
    }

    user.editTime = new Date();
    return await this.userRepository.save(user);
  }

  /**
   * 验证用户会话
   */
  async validateSession(userId: number): Promise<User | null> {
    return await this.getUserById(userId);
  }

  /**
   * 加密密码
   */
  private async encryptPassword(password: string): Promise<string> {
    const saltRounds = 10;
    return await bcrypt.hash(password, saltRounds);
  }

  /**
   * 验证密码
   */
  private async validatePassword(plainPassword: string, hashedPassword: string): Promise<boolean> {
    return await bcrypt.compare(plainPassword, hashedPassword);
  }

  /**
   * 生成邀请码
   */
  private generateInviteCode(): string {
    return Math.random().toString(36).substring(2, 10).toUpperCase();
  }
}