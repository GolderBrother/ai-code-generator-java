<template>
  <div class="quick-start-page">
    <div class="container">
      <!-- 页面标题 -->
      <div class="page-header">
        <h1 class="page-title">快速上手</h1>
        <p class="page-subtitle">3分钟掌握AI应用生成平台的使用方法</p>
      </div>

      <!-- 步骤指南 -->
      <div class="steps-section">
        <div class="step-item" v-for="(step, index) in steps" :key="index">
          <div class="step-number">{{ index + 1 }}</div>
          <div class="step-content">
            <h3 class="step-title">{{ step.title }}</h3>
            <p class="step-description">{{ step.description }}</p>
            <div class="step-example" v-if="step.example">
              <h4>示例：</h4>
              <div class="example-box">
                <code>{{ step.example }}</code>
              </div>
            </div>
            <div class="step-tips" v-if="step.tips">
              <h4>💡 小贴士：</h4>
              <ul>
                <li v-for="tip in step.tips" :key="tip">{{ tip }}</li>
              </ul>
            </div>
          </div>
        </div>
      </div>

      <!-- 创建应用详细指南 -->
      <div class="guide-section">
        <h2 class="section-title">📝 创建应用详细指南</h2>
        <div class="guide-tabs">
          <a-tabs v-model:activeKey="activeGuideTab" type="card">
            <a-tab-pane key="basic" tab="基础创建">
              <div class="tab-content">
                <h3>1. 登录账户</h3>
                <p>首先需要注册并登录账户，这样才能保存和管理你的应用。</p>
                <div class="code-block">
                  <pre><code>点击右上角"登录"按钮 → 注册新账户或使用已有账户登录</code></pre>
                </div>

                <h3>2. 输入应用描述</h3>
                <p>在首页输入框中详细描述你想要创建的应用，包括：</p>
                <ul class="feature-list">
                  <li>应用类型（博客、商城、官网等）</li>
                  <li>主要功能需求</li>
                  <li>设计风格偏好</li>
                  <li>目标用户群体</li>
                  <li>特殊要求</li>
                </ul>

                <h3>3. 选择生成类型</h3>
                <p>根据你的需求选择合适的生成类型：</p>
                <div class="type-cards">
                  <div class="type-card" v-for="type in appTypes" :key="type.name">
                    <div class="type-icon">{{ type.icon }}</div>
                    <h4>{{ type.name }}</h4>
                    <p>{{ type.description }}</p>
                  </div>
                </div>
              </div>
            </a-tab-pane>

            <a-tab-pane key="advanced" tab="高级功能">
              <div class="tab-content">
                <h3>1. 自定义提示词</h3>
                <p>使用更专业的提示词来获得更好的生成效果：</p>
                <div class="prompt-examples">
                  <div class="prompt-example" v-for="example in promptExamples" :key="example.title">
                    <h4>{{ example.title }}</h4>
                    <div class="example-code">
                      <code>{{ example.prompt }}</code>
                    </div>
                    <p class="example-desc">{{ example.description }}</p>
                  </div>
                </div>

                <h3>2. 实时调整</h3>
                <p>在生成过程中，你可以：</p>
                <ul class="feature-list">
                  <li>实时查看生成进度</li>
                  <li>随时调整需求描述</li>
                  <li>预览生成效果</li>
                  <li>要求AI重新生成特定部分</li>
                </ul>
              </div>
            </a-tab-pane>

            <a-tab-pane key="deployment" tab="部署发布">
              <div class="tab-content">
                <h3>1. 预览检查</h3>
                <p>在部署前，仔细检查生成的应用：</p>
                <ul class="feature-list">
                  <li>功能是否完整</li>
                  <li>界面是否美观</li>
                  <li>交互是否流畅</li>
                  <li>响应式设计是否正常</li>
                </ul>

                <h3>2. 一键部署</h3>
                <p>点击"部署"按钮，系统将自动：</p>
                <div class="deploy-steps">
                  <div class="deploy-step" v-for="(step, index) in deploySteps" :key="index">
                    <div class="step-icon">{{ step.icon }}</div>
                    <div class="step-text">
                      <h4>{{ step.title }}</h4>
                      <p>{{ step.description }}</p>
                    </div>
                  </div>
                </div>

                <h3>3. 获取访问链接</h3>
                <p>部署完成后，你将获得一个可访问的URL，可以分享给其他人使用。</p>
              </div>
            </a-tab-pane>
          </a-tabs>
        </div>
      </div>

      <!-- 应用场景 -->
      <div class="scenarios-section">
        <h2 class="section-title">🎯 应用场景</h2>
        <div class="scenarios-grid">
          <div class="scenario-card" v-for="scenario in scenarios" :key="scenario.title">
            <div class="scenario-header">
              <div class="scenario-icon">{{ scenario.icon }}</div>
              <h3 class="scenario-title">{{ scenario.title }}</h3>
            </div>
            <p class="scenario-desc">{{ scenario.description }}</p>
            <div class="scenario-features">
              <h4>适用场景：</h4>
              <ul>
                <li v-for="feature in scenario.features" :key="feature">{{ feature }}</li>
              </ul>
            </div>
            <div class="scenario-example">
              <h4>示例提示词：</h4>
              <div class="example-prompt">
                <code>{{ scenario.example }}</code>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 提示词优化技巧 -->
      <div class="prompt-optimization-section">
        <h2 class="section-title">✨ 提示词优化技巧</h2>
        <div class="optimization-content">
          <div class="optimization-tips">
            <h3>🎯 明确目标</h3>
            <p>清楚地描述你想要创建的应用类型和主要功能</p>
            <div class="tip-example">
              <div class="bad-example">
                <h4>❌ 模糊描述</h4>
                <code>创建一个网站</code>
              </div>
              <div class="good-example">
                <h4>✅ 明确描述</h4>
                <code>创建一个现代化的个人博客网站，包含文章列表、详情页、分类标签、搜索功能</code>
              </div>
            </div>
          </div>

          <div class="optimization-tips">
            <h3>🎨 设计风格</h3>
            <p>指定你喜欢的视觉风格和色彩搭配</p>
            <div class="style-options">
              <div class="style-option" v-for="style in designStyles" :key="style.name">
                <div class="style-preview" :style="{ background: style.color }"></div>
                <span>{{ style.name }}</span>
              </div>
            </div>
          </div>

          <div class="optimization-tips">
            <h3>📱 响应式要求</h3>
            <p>明确说明需要适配的设备类型</p>
            <ul class="device-list">
              <li v-for="device in devices" :key="device.name">
                <span class="device-icon">{{ device.icon }}</span>
                <span>{{ device.name }}</span>
              </li>
            </ul>
          </div>

          <div class="optimization-tips">
            <h3>🔧 功能细节</h3>
            <p>详细描述具体的功能需求</p>
            <div class="feature-checklist">
              <div class="checklist-item" v-for="feature in featureChecklist" :key="feature">
                <input type="checkbox" :id="feature" />
                <label :for="feature">{{ feature }}</label>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 功能特色 -->
      <div class="features-section">
        <h2 class="section-title">平台特色</h2>
        <div class="features-grid">
          <div class="feature-card" v-for="feature in features" :key="feature.title">
            <div class="feature-icon">{{ feature.icon }}</div>
            <h3 class="feature-title">{{ feature.title }}</h3>
            <p class="feature-desc">{{ feature.description }}</p>
          </div>
        </div>
      </div>

      <!-- 常见问题 -->
      <div class="faq-section">
        <h2 class="section-title">常见问题</h2>
        <a-collapse v-model:activeKey="activeFaqKeys" :bordered="false">
          <a-collapse-panel v-for="faq in faqs" :key="faq.key" :header="faq.question">
            <p>{{ faq.answer }}</p>
          </a-collapse-panel>
        </a-collapse>
      </div>

      <!-- 开始使用按钮 -->
      <div class="cta-section">
        <a-button type="primary" size="large" @click="goToHome">
          <template #icon>
            <span>🚀</span>
          </template>
          立即开始创建应用
        </a-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()

// 步骤数据
const steps = [
  {
    title: '输入应用描述',
    description: '在首页输入框中描述你想要创建的应用，越详细越好。可以包括功能需求、设计风格、目标用户等。',
    example: '创建一个现代化的个人博客网站，包含文章列表、详情页、分类标签、搜索功能、评论系统和个人简介页面。',
    tips: [
      '描述越详细，生成效果越好',
      '可以指定具体的功能模块',
      '建议包含设计风格偏好'
    ]
  },
  {
    title: 'AI智能生成',
    description: '我们的AI会根据你的描述，自动生成完整的网站代码，包括HTML、CSS、JavaScript等。',
    example: 'AI将自动生成响应式布局、现代化UI组件、交互功能等。',
    tips: [
      '生成过程通常需要30-60秒',
      '可以实时查看生成进度',
      '支持中途调整需求'
    ]
  },
  {
    title: '实时预览效果',
    description: '在对话页面右侧可以实时查看生成的应用效果，随时调整和完善。',
    example: '可以实时看到网站的外观、布局、交互效果等。',
    tips: [
      '支持移动端和桌面端预览',
      '可以要求AI调整特定部分',
      '支持多次迭代优化'
    ]
  },
  {
    title: '一键部署上线',
    description: '满意后点击部署按钮，即可将应用发布到云端，获得可访问的网址。',
    example: '生成类似 https://your-app.example.com 的访问链接。',
    tips: [
      '部署过程完全自动化',
      '获得永久可访问的链接',
      '支持自定义域名绑定'
    ]
  }
]

// 应用类型
const appTypes = [
  {
    icon: '📝',
    name: '个人博客',
    description: '适合个人写作、分享经验、记录生活'
  },
  {
    icon: '🏢',
    name: '企业官网',
    description: '展示公司形象、产品服务、联系方式'
  },
  {
    icon: '🛒',
    name: '在线商城',
    description: '销售商品、订单管理、支付结算'
  },
  {
    icon: '🎨',
    name: '作品展示',
    description: '展示设计作品、摄影作品、艺术作品'
  },
  {
    icon: '📊',
    name: '数据仪表板',
    description: '数据可视化、报表分析、监控面板'
  },
  {
    icon: '🎓',
    name: '在线教育',
    description: '课程展示、学习管理、考试系统'
  }
]

// 提示词示例
const promptExamples = [
  {
    title: '个人博客',
    prompt: '创建一个现代化的个人技术博客网站，采用深色主题，包含以下功能：文章列表页面（支持分页和搜索）、文章详情页（支持Markdown渲染）、文章分类和标签系统、关于我页面、联系方式页面。要求响应式设计，支持移动端访问，使用现代化的UI组件和动画效果。',
    description: '这个提示词包含了具体的功能需求、设计风格、技术要求和用户体验要求。'
  },
  {
    title: '企业官网',
    prompt: '设计一个专业的科技公司官网，包含：首页轮播图展示、公司介绍、产品服务展示、团队介绍、新闻动态、联系我们页面。要求采用商务风格，色彩以蓝色和白色为主，布局简洁大气，支持多语言切换，包含在线客服功能。',
    description: '明确指定了页面结构、设计风格、色彩搭配和特殊功能。'
  },
  {
    title: '在线商城',
    prompt: '构建一个功能完整的电商网站，包含：商品展示页面（支持筛选和排序）、商品详情页（支持图片轮播和规格选择）、购物车功能、用户注册登录、订单管理、支付集成。要求界面美观，购物流程顺畅，支持移动端购物。',
    description: '详细描述了电商网站的核心功能和用户体验要求。'
  }
]

// 部署步骤
const deploySteps = [
  {
    icon: '🔍',
    title: '代码检查',
    description: '自动检查代码质量和语法错误'
  },
  {
    icon: '📦',
    title: '资源打包',
    description: '压缩和优化静态资源文件'
  },
  {
    icon: '☁️',
    title: '云端部署',
    description: '将应用部署到云服务器'
  },
  {
    icon: '🌐',
    title: '域名绑定',
    description: '生成可访问的URL链接'
  }
]

// 应用场景
const scenarios = [
  {
    icon: '👨‍💼',
    title: '个人开发者',
    description: '快速搭建个人项目展示页面，节省开发时间',
    features: [
      '个人作品集展示',
      '技术博客写作',
      '项目演示页面',
      '个人简历网站'
    ],
    example: '创建一个个人开发者作品集网站，展示我的5个主要项目，包含项目介绍、技术栈、在线演示链接，采用深色主题，支持响应式设计。'
  },
  {
    icon: '🏢',
    title: '中小企业',
    description: '低成本快速建立企业官网，提升品牌形象',
    features: [
      '公司介绍页面',
      '产品服务展示',
      '客户案例展示',
      '联系方式页面'
    ],
    example: '为我们的设计工作室创建一个专业官网，包含作品展示、服务介绍、团队介绍、客户评价，要求设计感强，色彩搭配专业。'
  },
  {
    icon: '🎓',
    title: '教育机构',
    description: '搭建在线教育平台，提供课程展示和学习管理',
    features: [
      '课程目录展示',
      '在线学习系统',
      '学员管理功能',
      '支付和订单管理'
    ],
    example: '创建一个在线编程教育平台，包含课程列表、视频播放、作业提交、学习进度跟踪，界面要简洁易用，适合学生使用。'
  },
  {
    icon: '🛍️',
    title: '电商卖家',
    description: '快速搭建在线商店，开始电商业务',
    features: [
      '商品展示和搜索',
      '购物车和结算',
      '订单管理系统',
      '用户账户功能'
    ],
    example: '为我的手工艺品店创建一个电商网站，支持商品分类、搜索筛选、购物车、在线支付，要求界面温馨，符合手工艺品的调性。'
  }
]

// 设计风格
const designStyles = [
  { name: '简约现代', color: 'linear-gradient(135deg, #667eea, #764ba2)' },
  { name: '商务专业', color: 'linear-gradient(135deg, #2c3e50, #3498db)' },
  { name: '清新自然', color: 'linear-gradient(135deg, #56ab2f, #a8e6cf)' },
  { name: '科技感', color: 'linear-gradient(135deg, #0f0f23, #1a1a2e)' },
  { name: '温馨暖色', color: 'linear-gradient(135deg, #ff9a9e, #fecfef)' },
  { name: '活力橙色', color: 'linear-gradient(135deg, #ff6b6b, #feca57)' }
]

// 设备类型
const devices = [
  { name: '桌面端', icon: '🖥️' },
  { name: '平板电脑', icon: '📱' },
  { name: '手机端', icon: '📱' },
  { name: '大屏显示', icon: '📺' }
]

// 功能清单
const featureChecklist = [
  '用户注册登录',
  '数据搜索功能',
  '文件上传下载',
  '在线支付',
  '评论互动',
  '内容管理',
  '数据统计',
  '邮件通知',
  '社交分享',
  '多语言支持'
]

// 当前激活的标签页
const activeGuideTab = ref('basic')

// 功能特色
const features = [
  {
    icon: '🤖',
    title: 'AI智能生成',
    description: '基于先进的大语言模型，理解你的需求并生成高质量代码'
  },
  {
    icon: '⚡',
    title: '快速响应',
    description: '几秒钟内完成应用生成，实时预览效果'
  },
  {
    icon: '🎨',
    title: '现代化设计',
    description: '自动生成符合现代设计趋势的界面和交互'
  },
  {
    icon: '📱',
    title: '响应式布局',
    description: '生成的应用自动适配各种设备屏幕'
  },
  {
    icon: '🔧',
    title: '易于定制',
    description: '生成的代码结构清晰，便于后续修改和扩展'
  },
  {
    icon: '☁️',
    title: '一键部署',
    description: '无需复杂配置，一键将应用发布到云端'
  }
]

// 常见问题
const faqs = [
  {
    key: '1',
    question: '生成的应用质量如何？',
    answer: '我们的AI基于最新的代码生成技术，能够生成高质量的现代化应用。生成的代码结构清晰，符合最佳实践，并且支持响应式设计。'
  },
  {
    key: '2',
    question: '可以生成哪些类型的应用？',
    answer: '支持生成各种类型的网站应用，包括个人博客、企业官网、在线商城、作品展示、管理系统等。只要你能描述清楚需求，AI就能生成相应的应用。'
  },
  {
    key: '3',
    question: '生成的应用可以修改吗？',
    answer: '当然可以！生成的应用代码完全开放，你可以下载源码进行任意修改和定制。我们也提供了在线编辑功能，方便你进行快速调整。'
  },
  {
    key: '4',
    question: '部署需要付费吗？',
    answer: '我们提供免费的部署服务，生成的应用可以免费部署到云端。如果你需要更高级的功能或更大的存储空间，可以选择付费套餐。'
  },
  {
    key: '5',
    question: '如何获得更好的生成效果？',
    answer: '建议在描述需求时尽可能详细，包括具体的功能点、设计风格、目标用户群体等。越详细的描述，AI生成的效果越好。'
  }
]

const activeFaqKeys = ref<string[]>([])

const goToHome = () => {
  router.push('/')
}
</script>

<style scoped>
.quick-start-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 30%, #a855f7 60%, #c084fc 100%);
  padding: 40px 0;
}

.container {
  max-width: 1000px;
  margin: 0 auto;
  padding: 0 20px;
}

.page-header {
  text-align: center;
  margin-bottom: 60px;
  color: white;
}

.page-title {
  font-size: 48px;
  font-weight: 700;
  margin: 0 0 16px;
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.3);
}

.page-subtitle {
  font-size: 20px;
  margin: 0;
  opacity: 0.9;
}

.steps-section {
  margin-bottom: 80px;
}

.step-item {
  display: flex;
  align-items: flex-start;
  margin-bottom: 40px;
  background: rgba(255, 255, 255, 0.95);
  border-radius: 16px;
  padding: 32px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(10px);
}

.step-number {
  width: 60px;
  height: 60px;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  color: white;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  font-weight: 700;
  margin-right: 24px;
  flex-shrink: 0;
}

.step-content {
  flex: 1;
}

.step-title {
  font-size: 24px;
  font-weight: 600;
  margin: 0 0 12px;
  color: #1a202c;
}

.step-description {
  font-size: 16px;
  line-height: 1.6;
  color: #4a5568;
  margin: 0 0 16px;
}

.step-example h4 {
  font-size: 14px;
  font-weight: 600;
  color: #2d3748;
  margin: 0 0 8px;
}

.example-box {
  background: #f7fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 12px 16px;
}

.example-box code {
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 14px;
  color: #2d3748;
  line-height: 1.5;
}

.step-tips {
  margin-top: 16px;
  padding: 16px;
  background: linear-gradient(135deg, #e6f3ff, #f0f8ff);
  border-radius: 8px;
  border-left: 4px solid #1890ff;
}

.step-tips h4 {
  font-size: 14px;
  font-weight: 600;
  color: #1890ff;
  margin: 0 0 8px;
}

.step-tips ul {
  margin: 0;
  padding-left: 20px;
}

.step-tips li {
  font-size: 14px;
  color: #4a5568;
  line-height: 1.6;
  margin-bottom: 4px;
}

/* 详细指南样式 */
.guide-section {
  margin-bottom: 80px;
  background: rgba(255, 255, 255, 0.95);
  border-radius: 20px;
  padding: 60px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(10px);
}

.guide-tabs .ant-tabs-card > .ant-tabs-nav .ant-tabs-tab {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px 8px 0 0;
  margin-right: 8px;
}

.guide-tabs .ant-tabs-card > .ant-tabs-nav .ant-tabs-tab-active {
  background: #667eea;
  color: white;
  border-color: #667eea;
}

.tab-content h3 {
  font-size: 20px;
  font-weight: 600;
  color: #1a202c;
  margin: 24px 0 12px;
}

.tab-content h3:first-child {
  margin-top: 0;
}

.tab-content p {
  font-size: 14px;
  line-height: 1.6;
  color: #4a5568;
  margin: 0 0 16px;
}

.code-block {
  background: #1a202c;
  border-radius: 8px;
  padding: 16px;
  margin: 16px 0;
}

.code-block pre {
  margin: 0;
  color: #e2e8f0;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 14px;
  line-height: 1.5;
}

.feature-list {
  margin: 16px 0;
  padding-left: 20px;
}

.feature-list li {
  font-size: 14px;
  color: #4a5568;
  line-height: 1.6;
  margin-bottom: 8px;
}

.type-cards {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 16px;
  margin: 20px 0;
}

.type-card {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 20px;
  text-align: center;
  transition: all 0.3s ease;
}

.type-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.1);
}

.type-icon {
  font-size: 32px;
  margin-bottom: 12px;
}

.type-card h4 {
  font-size: 16px;
  font-weight: 600;
  color: #1a202c;
  margin: 0 0 8px;
}

.type-card p {
  font-size: 12px;
  color: #4a5568;
  margin: 0;
  line-height: 1.4;
}

.prompt-examples {
  margin: 20px 0;
}

.prompt-example {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 20px;
  margin-bottom: 16px;
}

.prompt-example h4 {
  font-size: 16px;
  font-weight: 600;
  color: #1a202c;
  margin: 0 0 12px;
}

.example-code {
  background: #1a202c;
  border-radius: 8px;
  padding: 16px;
  margin: 12px 0;
}

.example-code code {
  color: #e2e8f0;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 13px;
  line-height: 1.5;
  white-space: pre-wrap;
}

.example-desc {
  font-size: 13px;
  color: #6b7280;
  margin: 8px 0 0;
  font-style: italic;
}

.deploy-steps {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 16px;
  margin: 20px 0;
}

.deploy-step {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 16px;
}

.step-icon {
  font-size: 24px;
  flex-shrink: 0;
}

.step-text h4 {
  font-size: 14px;
  font-weight: 600;
  color: #1a202c;
  margin: 0 0 4px;
}

.step-text p {
  font-size: 12px;
  color: #4a5568;
  margin: 0;
  line-height: 1.4;
}

/* 应用场景样式 */
.scenarios-section {
  margin-bottom: 80px;
  background: rgba(255, 255, 255, 0.95);
  border-radius: 20px;
  padding: 60px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(10px);
}

.scenarios-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  gap: 24px;
}

.scenario-card {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 16px;
  padding: 24px;
  transition: all 0.3s ease;
}

.scenario-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.1);
}

.scenario-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.scenario-icon {
  font-size: 32px;
}

.scenario-title {
  font-size: 18px;
  font-weight: 600;
  color: #1a202c;
  margin: 0;
}

.scenario-desc {
  font-size: 14px;
  color: #4a5568;
  line-height: 1.6;
  margin: 0 0 16px;
}

.scenario-features h4,
.scenario-example h4 {
  font-size: 14px;
  font-weight: 600;
  color: #1a202c;
  margin: 0 0 8px;
}

.scenario-features ul {
  margin: 0 0 16px;
  padding-left: 20px;
}

.scenario-features li {
  font-size: 13px;
  color: #4a5568;
  line-height: 1.5;
  margin-bottom: 4px;
}

.example-prompt {
  background: #1a202c;
  border-radius: 8px;
  padding: 12px;
}

.example-prompt code {
  color: #e2e8f0;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 12px;
  line-height: 1.5;
  white-space: pre-wrap;
}

/* 提示词优化样式 */
.prompt-optimization-section {
  margin-bottom: 80px;
  background: rgba(255, 255, 255, 0.95);
  border-radius: 20px;
  padding: 60px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(10px);
}

.optimization-content {
  display: grid;
  gap: 32px;
}

.optimization-tips h3 {
  font-size: 18px;
  font-weight: 600;
  color: #1a202c;
  margin: 0 0 12px;
}

.optimization-tips p {
  font-size: 14px;
  color: #4a5568;
  line-height: 1.6;
  margin: 0 0 16px;
}

.tip-example {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
  margin: 16px 0;
}

.bad-example,
.good-example {
  padding: 16px;
  border-radius: 8px;
}

.bad-example {
  background: #fef2f2;
  border: 1px solid #fecaca;
}

.good-example {
  background: #f0fdf4;
  border: 1px solid #bbf7d0;
}

.bad-example h4,
.good-example h4 {
  font-size: 14px;
  font-weight: 600;
  margin: 0 0 8px;
}

.bad-example h4 {
  color: #dc2626;
}

.good-example h4 {
  color: #16a34a;
}

.bad-example code,
.good-example code {
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 13px;
  color: #374151;
  background: rgba(0, 0, 0, 0.05);
  padding: 4px 8px;
  border-radius: 4px;
}

.style-options {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(120px, 1fr));
  gap: 12px;
  margin: 16px 0;
}

.style-option {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 12px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.style-option:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.style-preview {
  width: 40px;
  height: 20px;
  border-radius: 4px;
  border: 1px solid #e2e8f0;
}

.style-option span {
  font-size: 12px;
  color: #4a5568;
  text-align: center;
}

.device-list {
  display: flex;
  gap: 24px;
  margin: 16px 0;
  flex-wrap: wrap;
}

.device-list li {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: #4a5568;
}

.device-icon {
  font-size: 20px;
}

.feature-checklist {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 12px;
  margin: 16px 0;
}

.checklist-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.checklist-item:hover {
  background: #e6f3ff;
  border-color: #1890ff;
}

.checklist-item input[type="checkbox"] {
  margin: 0;
}

.checklist-item label {
  font-size: 13px;
  color: #4a5568;
  cursor: pointer;
  margin: 0;
}

.features-section {
  margin-bottom: 80px;
}

.section-title {
  font-size: 36px;
  font-weight: 700;
  text-align: center;
  margin: 0 0 48px;
  color: white;
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.3);
}

.features-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  gap: 24px;
}

.feature-card {
  background: rgba(255, 255, 255, 0.95);
  border-radius: 16px;
  padding: 32px 24px;
  text-align: center;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(10px);
  transition: transform 0.3s ease;
}

.feature-card:hover {
  transform: translateY(-4px);
}

.feature-icon {
  font-size: 48px;
  margin-bottom: 16px;
}

.feature-title {
  font-size: 20px;
  font-weight: 600;
  margin: 0 0 12px;
  color: #1a202c;
}

.feature-desc {
  font-size: 14px;
  line-height: 1.6;
  color: #4a5568;
  margin: 0;
}

.faq-section {
  margin-bottom: 60px;
}

.faq-section .ant-collapse {
  background: rgba(255, 255, 255, 0.95);
  border-radius: 16px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(10px);
}

.faq-section .ant-collapse-item {
  border: none;
  margin-bottom: 8px;
}

.faq-section .ant-collapse-header {
  font-size: 16px;
  font-weight: 600;
  color: #1a202c;
  padding: 20px 24px;
}

.faq-section .ant-collapse-content-box {
  padding: 0 24px 20px;
  color: #4a5568;
  line-height: 1.6;
}

.cta-section {
  text-align: center;
}

.cta-section .ant-btn {
  height: 56px;
  padding: 0 32px;
  font-size: 18px;
  font-weight: 600;
  border-radius: 28px;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  border: none;
  box-shadow: 0 8px 32px rgba(102, 126, 234, 0.4);
  transition: all 0.3s ease;
}

.cta-section .ant-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 12px 40px rgba(102, 126, 234, 0.6);
}

@media (max-width: 768px) {
  .page-title {
    font-size: 32px;
  }

  .page-subtitle {
    font-size: 16px;
  }

  .step-item {
    flex-direction: column;
    text-align: center;
  }

  .step-number {
    margin: 0 0 16px;
  }

  .features-grid {
    grid-template-columns: 1fr;
  }

  .tip-example {
    grid-template-columns: 1fr;
  }

  .type-cards {
    grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  }

  .deploy-steps {
    grid-template-columns: 1fr;
  }

  .scenarios-grid {
    grid-template-columns: 1fr;
  }

  .style-options {
    grid-template-columns: repeat(auto-fit, minmax(100px, 1fr));
  }

  .device-list {
    flex-direction: column;
    gap: 12px;
  }

  .feature-checklist {
    grid-template-columns: 1fr;
  }

  .guide-section,
  .scenarios-section,
  .prompt-optimization-section {
    padding: 30px 20px;
  }
}
</style>
