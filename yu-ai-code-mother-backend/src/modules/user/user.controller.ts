import { 
  Controller, Post, Get, Put, Body, Req, UseGuards, 
  ParseIntPipe, Param 
} from '@nestjs/common';
import { ApiTags, ApiOperation, ApiResponse, ApiBearerAuth } from '@nestjs/swagger';
import { AuthGuard } from '../auth/auth.guard';
import { UserService, UserRegisterDto, UserLoginDto, UserUpdateDto } from './user.service';
import { User } from '../../database/entities/user.entity';

@ApiTags('用户管理')
@Controller('user')
export class UserController {
  constructor(private readonly userService: UserService) {}

  @Post('register')
  @ApiOperation({ summary: '用户注册' })
  @ApiResponse({ status: 201, description: '注册成功' })
  async register(@Body() registerDto: UserRegisterDto): Promise<{ id: number }> {
    const userId = await this.userService.userRegister(registerDto);
    return { id: userId };
  }

  @Post('login')
  @ApiOperation({ summary: '用户登录' })
  @ApiResponse({ status: 200, description: '登录成功' })
  async login(@Body() loginDto: UserLoginDto, @Req() request: any): Promise<User> {
    return await this.userService.userLogin(loginDto);
  }

  @Get('current')
  @UseGuards(AuthGuard)
  @ApiOperation({ summary: '获取当前用户信息' })
  @ApiBearerAuth()
  @ApiResponse({ status: 200, description: '用户信息', type: User })
  async getCurrentUser(@Req() request: any): Promise<User> {
    const userId = request.user.id;
    const user = await this.userService.getUserById(userId);
    if (!user) {
      throw new Error('用户不存在');
    }
    return user;
  }

  @Put('update')
  @UseGuards(AuthGuard)
  @ApiOperation({ summary: '更新用户信息' })
  @ApiBearerAuth()
  @ApiResponse({ status: 200, description: '更新成功', type: User })
  async updateUser(@Body() updateDto: UserUpdateDto, @Req() request: any): Promise<User> {
    const userId = request.user.id;
    return await this.userService.updateUser(userId, updateDto);
  }

  @Get(':id')
  @UseGuards(AuthGuard)
  @ApiOperation({ summary: '根据ID获取用户信息' })
  @ApiBearerAuth()
  @ApiResponse({ status: 200, description: '用户信息', type: User })
  async getUserById(@Param('id', ParseIntPipe) id: number): Promise<User> {
    const user = await this.userService.getUserById(id);
    if (!user) {
      throw new Error('用户不存在');
    }
    return user;
  }
}