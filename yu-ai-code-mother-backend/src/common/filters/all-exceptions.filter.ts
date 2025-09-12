import { ExceptionFilter, Catch, ArgumentsHost, HttpException, HttpStatus } from '@nestjs/common';
import { Request, Response } from 'express';
import { QueryFailedError } from 'typeorm';

export interface ErrorResponse {
  statusCode: number;
  timestamp: string;
  path: string;
  message: string;
  error?: string;
  details?: any;
}

export class BusinessException extends HttpException {
  constructor(
    message: string,
    statusCode: number = HttpStatus.BAD_REQUEST,
    details?: any
  ) {
    super({ message, details }, statusCode);
  }
}

export class ValidationException extends BusinessException {
  constructor(errors: any[]) {
    super('参数验证失败', HttpStatus.BAD_REQUEST, errors);
  }
}

export class NotFoundException extends BusinessException {
  constructor(resource: string) {
    super(`${resource}不存在`, HttpStatus.NOT_FOUND);
  }
}

export class UnauthorizedException extends BusinessException {
  constructor(message: string = '请先登录') {
    super(message, HttpStatus.UNAUTHORIZED);
  }
}

export class ForbiddenException extends BusinessException {
  constructor(message: string = '无权限访问') {
    super(message, HttpStatus.FORBIDDEN);
  }
}

export class RateLimitException extends BusinessException {
  constructor(message: string = '请求过于频繁') {
    super(message, HttpStatus.TOO_MANY_REQUESTS);
  }
}

@Catch()
export class AllExceptionsFilter implements ExceptionFilter {
  catch(exception: unknown, host: ArgumentsHost) {
    const ctx = host.switchToHttp();
    const response = ctx.getResponse<Response>();
    const request = ctx.getRequest<Request>();

    let status: number;
    let message: string;
    let error: string;
    let details: any;

    if (exception instanceof BusinessException) {
      status = exception.getStatus();
      const responseData = exception.getResponse();
      message = (responseData as any).message || '业务异常';
      details = (responseData as any).details;
      error = exception.constructor.name;
    } else if (exception instanceof HttpException) {
      status = exception.getStatus();
      const responseData = exception.getResponse();
      message = (responseData as any).message || (responseData as any).error || 'HTTP异常';
      error = exception.constructor.name;
    } else if (exception instanceof QueryFailedError) {
      status = HttpStatus.INTERNAL_SERVER_ERROR;
      message = '数据库操作失败';
      error = 'DatabaseError';
      details = this.handleDatabaseError(exception);
    } else if (exception instanceof Error) {
      status = HttpStatus.INTERNAL_SERVER_ERROR;
      message = exception.message || '服务器内部错误';
      error = exception.constructor.name;
    } else {
      status = HttpStatus.INTERNAL_SERVER_ERROR;
      message = '未知错误';
      error = 'UnknownError';
    }

    // 生产环境隐藏详细错误信息
    const isProduction = process.env.NODE_ENV === 'production';
    if (isProduction && status >= HttpStatus.INTERNAL_SERVER_ERROR) {
      message = '服务器内部错误';
      details = undefined;
    }

    const errorResponse: ErrorResponse = {
      statusCode: status,
      timestamp: new Date().toISOString(),
      path: request.url,
      message,
      error,
      details: isProduction ? undefined : details
    };

    // 记录错误日志
    this.logError(exception, request, errorResponse);

    response.status(status).json(errorResponse);
  }

  private handleDatabaseError(error: QueryFailedError): any {
    const message = error.message;
    
    // 处理常见的数据库错误
    if (message.includes('Duplicate entry')) {
      return { type: 'DUPLICATE_ENTRY', message: '数据已存在' };
    }
    if (message.includes('foreign key constraint')) {
      return { type: 'FOREIGN_KEY_VIOLATION', message: '外键约束违反' };
    }
    if (message.includes('cannot be null')) {
      return { type: 'NULL_CONSTRAINT', message: '非空字段为空' };
    }
    
    return { 
      type: 'DATABASE_ERROR', 
      message: '数据库操作错误',
      detail: process.env.NODE_ENV === 'development' ? error.message : undefined
    };
  }

  private logError(exception: unknown, request: Request, errorResponse: ErrorResponse): void {
    const logData = {
      timestamp: new Date().toISOString(),
      method: request.method,
      url: request.url,
      ip: request.ip,
      userAgent: request.get('User-Agent'),
      userId: (request as any).user?.id,
      error: errorResponse,
      exception: exception instanceof Error ? {
        name: exception.name,
        message: exception.message,
        stack: exception.stack
      } : exception
    };

    // 根据错误级别记录日志
    if (errorResponse.statusCode >= 500) {
      console.error('Server Error:', JSON.stringify(logData, null, 2));
    } else if (errorResponse.statusCode >= 400) {
      console.warn('Client Error:', JSON.stringify(logData, null, 2));
    } else {
      console.log('Other Error:', JSON.stringify(logData, null, 2));
    }
  }
}