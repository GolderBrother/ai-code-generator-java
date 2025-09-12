import { Injectable, UnauthorizedException } from '@nestjs/common';
import { UserService } from '../user/user.service';

export interface LoginResponse {
  user: any;
  sessionId: string;
}

@Injectable()
export class AuthService {
  constructor(private readonly userService: UserService) {}

  /**
   * 用户登录并创建会话
   */
  async login(userAccount: string, userPassword: string, session: any): Promise<LoginResponse> {
    try {
      const user = await this.userService.userLogin({ userAccount, userPassword });
      
      // 存储用户信息到session
      session.user = {
        id: user.id,
        userAccount: user.userAccount,
        userName: user.userName,
        userRole: user.userRole
      };
      
      return {
        user: session.user,
        sessionId: session.id
      };
    } catch (error) {
      throw new UnauthorizedException('登录失败: ' + error.message);
    }
  }

  /**
   * 用户注册
   */
  async register(userAccount: string, userPassword: string, checkPassword: string): Promise<number> {
    return await this.userService.userRegister({
      userAccount,
      userPassword,
      checkPassword
    });
  }

  /**
   * 用户注销
   */
  async logout(session: any): Promise<boolean> {
    return new Promise((resolve) => {
      session.destroy((err: any) => {
        if (err) {
          console.error('注销失败:', err);
          resolve(false);
        } else {
          resolve(true);
        }
      });
    });
  }

  /**
   * 验证会话有效性
   */
  async validateSession(session: any): Promise<boolean> {
    if (!session?.user?.id) {
      return false;
    }

    try {
      const user = await this.userService.validateSession(session.user.id);
      return !!user;
    } catch (error) {
      return false;
    }
  }

  /**
   * 获取当前登录用户
   */
  getCurrentUser(session: any): any {
    return session?.user || null;
  }
}