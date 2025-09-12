import { Injectable } from '@nestjs/common';
import { DynamicTool } from '@langchain/core/tools';
import * as fs from 'fs/promises';
import * as path from 'path';

@Injectable()
export class ToolManager {
  private tools: DynamicTool[] = [];

  constructor() {
    this.initializeTools();
  }

  /**
   * 初始化所有工具
   */
  private initializeTools() {
    // 文件写入工具
    this.tools.push(new DynamicTool({
      name: 'file_write',
      description: '写入文件到指定路径，输入格式：{"filePath": "path/to/file", "content": "file content"}',
      func: async (input: string) => {
        try {
          const { filePath, content } = JSON.parse(input);
          await fs.mkdir(path.dirname(filePath), { recursive: true });
          await fs.writeFile(filePath, content, 'utf-8');
          return `文件 ${filePath} 写入成功`;
        } catch (error) {
          return `文件写入失败: ${error.message}`;
        }
      },
    }));

    // 文件读取工具
    this.tools.push(new DynamicTool({
      name: 'file_read',
      description: '读取指定路径的文件内容，输入格式：{"filePath": "path/to/file"}',
      func: async (input: string) => {
        try {
          const { filePath } = JSON.parse(input);
          const content = await fs.readFile(filePath, 'utf-8');
          return content;
        } catch (error) {
          return `文件读取失败: ${error.message}`;
        }
      },
    }));

    // 目录创建工具
    this.tools.push(new DynamicTool({
      name: 'directory_create',
      description: '创建目录，输入格式：{"dirPath": "path/to/directory"}',
      func: async (input: string) => {
        try {
          const { dirPath } = JSON.parse(input);
          await fs.mkdir(dirPath, { recursive: true });
          return `目录 ${dirPath} 创建成功`;
        } catch (error) {
          return `目录创建失败: ${error.message}`;
        }
      },
    }));

    // 文件存在检查工具
    this.tools.push(new DynamicTool({
      name: 'file_exists',
      description: '检查文件是否存在，输入格式：{"filePath": "path/to/file"}',
      func: async (input: string) => {
        try {
          const { filePath } = JSON.parse(input);
          try {
            await fs.access(filePath);
            return `文件 ${filePath} 存在`;
          } catch {
            return `文件 ${filePath} 不存在`;
          }
        } catch (error) {
          return `文件检查失败: ${error.message}`;
        }
      },
    }));

    // 代码格式化工具
    this.tools.push(new DynamicTool({
      name: 'code_format',
      description: '格式化代码，输入格式：{"code": "code content", "language": "javascript/html/css"}',
      func: async (input: string) => {
        try {
          const { code, language } = JSON.parse(input);
          // 简单的格式化逻辑
          let formattedCode = code;
          
          switch (language) {
            case 'javascript':
              formattedCode = this.formatJavaScript(code);
              break;
            case 'html':
              formattedCode = this.formatHTML(code);
              break;
            case 'css':
              formattedCode = this.formatCSS(code);
              break;
          }
          
          return formattedCode;
        } catch (error) {
          return `代码格式化失败: ${error.message}`;
        }
      },
    }));

    // 代码验证工具
    this.tools.push(new DynamicTool({
      name: 'code_validate',
      description: '验证代码语法，输入格式：{"code": "code content", "language": "javascript/html/css"}',
      func: async (input: string) => {
        try {
          const { code, language } = JSON.parse(input);
          // 简单的验证逻辑
          let isValid = true;
          let message = '代码语法有效';
          
          switch (language) {
            case 'javascript':
              isValid = this.validateJavaScript(code);
              break;
            case 'html':
              isValid = this.validateHTML(code);
              break;
            case 'css':
              isValid = this.validateCSS(code);
              break;
          }
          
          if (!isValid) {
            message = '代码语法可能存在问题';
          }
          
          return message;
        } catch (error) {
          return `代码验证失败: ${error.message}`;
        }
      },
    }));

    // 项目结构生成工具
    this.tools.push(new DynamicTool({
      name: 'project_structure',
      description: '生成项目目录结构，输入格式：{"projectType": "vue/react/node"}',
      func: async (input: string) => {
        try {
          const { projectType } = JSON.parse(input);
          let structure = '';
          
          switch (projectType) {
            case 'vue':
              structure = this.generateVueStructure();
              break;
            case 'react':
              structure = this.generateReactStructure();
              break;
            case 'node':
              structure = this.generateNodeStructure();
              break;
            default:
              structure = '未知的项目类型';
          }
          
          return structure;
        } catch (error) {
          return `项目结构生成失败: ${error.message}`;
        }
      },
    }));
  }

  /**
   * 获取所有工具
   */
  getAllTools(): DynamicTool[] {
    return this.tools;
  }

  /**
   * 根据名称获取工具
   */
  getToolByName(name: string): DynamicTool | undefined {
    return this.tools.find(tool => tool.name === name);
  }

  /**
   * 格式化JavaScript代码
   */
  private formatJavaScript(code: string): string {
    // 简单的JavaScript格式化
    return code
      .replace(/;\s*/g, ';\n')
      .replace(/\}\s*/g, '}\n')
      .replace(/\{\s*/g, '{\n')
      .replace(/,\s*/g, ', ');
  }

  /**
   * 格式化HTML代码
   */
  private formatHTML(code: string): string {
    // 简单的HTML格式化
    return code
      .replace(/></g, '>\n<')
      .replace(/\s+/g, ' ')
      .trim();
  }

  /**
   * 格式化CSS代码
   */
  private formatCSS(code: string): string {
    // 简单的CSS格式化
    return code
      .replace(/\}\s*/g, '}\n')
      .replace(/\{\s*/g, '{\n')
      .replace(/;\s*/g, ';\n');
  }

  /**
   * 验证JavaScript代码
   */
  private validateJavaScript(code: string): boolean {
    // 简单的JavaScript验证
    try {
      // 基本的语法检查
      if (code.includes('undefined') || code.includes('null')) {
        return false;
      }
      return true;
    } catch {
      return false;
    }
  }

  /**
   * 验证HTML代码
   */
  private validateHTML(code: string): boolean {
    // 简单的HTML验证
    return code.includes('<html') || code.includes('<div') || code.includes('<body');
  }

  /**
   * 验证CSS代码
   */
  private validateCSS(code: string): boolean {
    // 简单的CSS验证
    return code.includes('{') && code.includes('}') && code.includes(':');
  }

  /**
   * 生成Vue项目结构
   */
  private generateVueStructure(): string {
    return `Vue.js项目结构：
├── src/
│   ├── components/     # 组件目录
│   ├── views/          # 页面目录
│   ├── router/         # 路由配置
│   ├── store/          # 状态管理
│   ├── assets/         # 静态资源
│   ├── utils/          # 工具函数
│   └── main.js         # 入口文件
├── public/             # 公共资源
├── package.json        # 项目配置
├── vue.config.js       # Vue配置
└── README.md           # 项目说明`;
  }

  /**
   * 生成React项目结构
   */
  private generateReactStructure(): string {
    return `React项目结构：
├── src/
│   ├── components/     # 组件目录
│   ├── pages/          # 页面目录
│   ├── hooks/          # 自定义Hook
│   ├── utils/          # 工具函数
│   ├── styles/         # 样式文件
│   └── index.js        # 入口文件
├── public/             # 公共资源
├── package.json        # 项目配置
├── webpack.config.js   # Webpack配置
└── README.md           # 项目说明`;
  }

  /**
   * 生成Node.js项目结构
   */
  private generateNodeStructure(): string {
    return `Node.js项目结构：
├── src/
│   ├── controllers/    # 控制器
│   ├── services/       # 服务层
│   ├── models/         # 数据模型
│   ├── routes/         # 路由配置
│   ├── middleware/     # 中间件
│   ├── utils/          # 工具函数
│   └── app.js          # 应用入口
├── config/             # 配置文件
├── package.json        # 项目配置
├── .env               # 环境变量
└── README.md          # 项目说明`;
  }
}