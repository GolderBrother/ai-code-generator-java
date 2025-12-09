<template>
  <div class="about-page">
    <div class="container">
      <!-- 页面标题 -->
      <div class="page-header">
        <h1 class="page-title">关于我们</h1>
        <p class="page-subtitle">Idea - 让创意瞬间变为现实</p>
      </div>

      <!-- 公司介绍 -->
      <div class="intro-section">
        <div class="intro-content">
          <h2 class="section-title">我们的使命</h2>
          <p class="intro-text">
            我们致力于让AI技术真正服务于每一个有创意的人。通过先进的自然语言处理技术，
            让复杂的应用开发变得简单直观，让每个人都能轻松创建属于自己的数字作品。
          </p>
          <p class="intro-text">
            我们相信，技术应该降低创作门槛，而不是提高它。无论你是设计师、创业者、
            学生还是普通用户，都能通过我们的平台快速实现你的想法。
          </p>
        </div>
        <div class="intro-image">
          <div class="image-placeholder">
            <span class="icon">🚀</span>
          </div>
        </div>
      </div>

      <!-- 核心价值 -->
      <div class="values-section">
        <h2 class="section-title">核心价值</h2>
        <div class="values-grid">
          <div class="value-card" v-for="value in values" :key="value.title">
            <div class="value-icon">{{ value.icon }}</div>
            <h3 class="value-title">{{ value.title }}</h3>
            <p class="value-desc">{{ value.description }}</p>
          </div>
        </div>
      </div>

      <!-- 技术优势 -->
      <div class="tech-section">
        <h2 class="section-title">技术优势</h2>
        <div class="tech-content">
          <div class="tech-item" v-for="tech in techFeatures" :key="tech.title">
            <div class="tech-icon">{{ tech.icon }}</div>
            <div class="tech-info">
              <h3 class="tech-title">{{ tech.title }}</h3>
              <p class="tech-desc">{{ tech.description }}</p>
            </div>
          </div>
        </div>
      </div>

      <!-- 团队介绍 -->
      <div class="team-section">
        <h2 class="section-title">我们的团队</h2>
        <div class="team-grid">
          <div class="team-card" v-for="member in team" :key="member.name">
            <div class="member-avatar">{{ member.avatar }}</div>
            <h3 class="member-name">{{ member.name }}</h3>
            <p class="member-role">{{ member.role }}</p>
            <p class="member-desc">{{ member.description }}</p>
          </div>
        </div>
      </div>

      <!-- 发展历程 -->
      <div class="timeline-section">
        <h2 class="section-title">发展历程</h2>
        <div class="timeline">
          <div class="timeline-item" v-for="(milestone, index) in milestones" :key="index">
            <div class="timeline-dot"></div>
            <div class="timeline-content">
              <div class="timeline-date">{{ milestone.date }}</div>
              <h3 class="timeline-title">{{ milestone.title }}</h3>
              <p class="timeline-desc">{{ milestone.description }}</p>
            </div>
          </div>
        </div>
      </div>

      <!-- 联系我们 -->
      <div class="contact-section">
        <h2 class="section-title">联系我们</h2>
        <div class="contact-content">
          <div class="contact-info">
            <div class="contact-item">
              <span class="contact-icon">📧</span>
              <span>contact@aiappgen.com</span>
            </div>
            <div class="contact-item">
              <span class="contact-icon">🌐</span>
              <span>www.aiappgen.com</span>
            </div>
            <div class="contact-item">
              <span class="contact-icon">📍</span>
              <span>北京市朝阳区科技园区</span>
            </div>
          </div>
          <div class="contact-form">
            <a-form layout="vertical">
              <a-form-item label="姓名">
                <a-input v-model:value="contactForm.name" placeholder="请输入您的姓名" />
              </a-form-item>
              <a-form-item label="邮箱">
                <a-input v-model:value="contactForm.email" placeholder="请输入您的邮箱" />
              </a-form-item>
              <a-form-item label="消息">
                <a-textarea v-model:value="contactForm.message" :rows="4" placeholder="请输入您的消息" />
              </a-form-item>
              <a-form-item>
                <a-button type="primary" size="large" @click="submitContact">
                  发送消息
                </a-button>
              </a-form-item>
            </a-form>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { message } from 'ant-design-vue'

// 核心价值
const values = [
  {
    icon: '🎯',
    title: '用户至上',
    description: '始终以用户需求为中心，不断优化产品体验，让技术真正服务于人。'
  },
  {
    icon: '⚡',
    title: '高效创新',
    description: '追求技术创新，用最先进的技术为用户提供最高效的解决方案。'
  },
  {
    icon: '🤝',
    title: '开放合作',
    description: '保持开放心态，与用户、合作伙伴共同成长，构建良好的生态。'
  },
  {
    icon: '🌟',
    title: '追求卓越',
    description: '不断追求产品品质的卓越，为用户提供最优质的服务体验。'
  }
]

// 技术优势
const techFeatures = [
  {
    icon: '🧠',
    title: '先进AI技术',
    description: '基于最新的自然语言处理技术，能够准确理解用户需求并生成高质量代码。'
  },
  {
    icon: '⚡',
    title: '实时生成',
    description: '采用流式处理技术，用户可以看到AI实时生成代码的过程，体验更加直观。'
  },
  {
    icon: '🎨',
    title: '智能设计',
    description: 'AI不仅生成功能代码，还能自动设计现代化的UI界面和交互效果。'
  },
  {
    icon: '🔧',
    title: '易于定制',
    description: '生成的代码结构清晰，注释完整，便于用户理解和二次开发。'
  }
]

// 团队介绍
const team = [
  {
    avatar: '👨‍💻',
    name: '张工程师',
    role: '技术总监',
    description: '10年全栈开发经验，专注于AI技术应用，负责平台核心技术架构。'
  },
  {
    avatar: '👩‍🎨',
    name: '李设计师',
    role: '产品总监',
    description: '资深产品设计师，深度理解用户需求，负责产品体验优化。'
  },
  {
    avatar: '👨‍🔬',
    name: '王研究员',
    role: 'AI算法专家',
    description: '机器学习博士，专注于NLP技术研究，负责AI模型优化。'
  },
  {
    avatar: '👩‍💼',
    name: '陈运营',
    role: '运营总监',
    description: '丰富的互联网运营经验，负责用户增长和社区建设。'
  }
]

// 发展历程
const milestones = [
  {
    date: '2024年1月',
    title: '项目启动',
    description: '团队组建完成，开始AI代码生成技术的研究和开发。'
  },
  {
    date: '2024年6月',
    title: '技术突破',
    description: '成功实现基于大语言模型的代码生成，准确率达到90%以上。'
  },
  {
    date: '2024年9月',
    title: '平台上线',
    description: 'AI应用生成平台正式上线，开始为第一批用户提供服务。'
  },
  {
    date: '2024年12月',
    title: '功能完善',
    description: '新增实时预览、一键部署等核心功能，用户体验大幅提升。'
  }
]

// 联系表单
const contactForm = ref({
  name: '',
  email: '',
  message: ''
})

const submitContact = () => {
  if (!contactForm.value.name || !contactForm.value.email || !contactForm.value.message) {
    message.warning('请填写完整信息')
    return
  }

  message.success('消息发送成功，我们会尽快回复您！')
  contactForm.value = {
    name: '',
    email: '',
    message: ''
  }
}
</script>

<style scoped>
.about-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 30%, #a855f7 60%, #c084fc 100%);
  padding: 40px 0;
}

.container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
}

.page-header {
  text-align: center;
  margin-bottom: 80px;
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

.intro-section {
  display: grid;
  grid-template-columns: 2fr 1fr;
  gap: 60px;
  align-items: center;
  margin-bottom: 80px;
  background: rgba(255, 255, 255, 0.95);
  border-radius: 20px;
  padding: 60px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(10px);
}

.section-title {
  font-size: 36px;
  font-weight: 700;
  margin: 0 0 32px;
  color: #1a202c;
}

.intro-text {
  font-size: 16px;
  line-height: 1.8;
  color: #4a5568;
  margin: 0 0 20px;
}

.intro-image {
  display: flex;
  justify-content: center;
  align-items: center;
}

.image-placeholder {
  width: 200px;
  height: 200px;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 8px 32px rgba(102, 126, 234, 0.3);
}

.icon {
  font-size: 80px;
}

.values-section,
.tech-section,
.team-section,
.timeline-section,
.contact-section {
  margin-bottom: 80px;
  background: rgba(255, 255, 255, 0.95);
  border-radius: 20px;
  padding: 60px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(10px);
}

.values-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
  gap: 32px;
}

.value-card {
  text-align: center;
  padding: 32px 20px;
  border-radius: 16px;
  background: linear-gradient(135deg, #f8fafc, #e2e8f0);
  transition: transform 0.3s ease;
}

.value-card:hover {
  transform: translateY(-4px);
}

.value-icon {
  font-size: 48px;
  margin-bottom: 16px;
}

.value-title {
  font-size: 20px;
  font-weight: 600;
  margin: 0 0 12px;
  color: #1a202c;
}

.value-desc {
  font-size: 14px;
  line-height: 1.6;
  color: #4a5568;
  margin: 0;
}

.tech-content {
  display: grid;
  gap: 32px;
}

.tech-item {
  display: flex;
  align-items: flex-start;
  gap: 24px;
  padding: 24px;
  background: linear-gradient(135deg, #f8fafc, #e2e8f0);
  border-radius: 16px;
}

.tech-icon {
  font-size: 48px;
  flex-shrink: 0;
}

.tech-title {
  font-size: 20px;
  font-weight: 600;
  margin: 0 0 8px;
  color: #1a202c;
}

.tech-desc {
  font-size: 14px;
  line-height: 1.6;
  color: #4a5568;
  margin: 0;
}

.team-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
  gap: 32px;
}

.team-card {
  text-align: center;
  padding: 32px 20px;
  border-radius: 16px;
  background: linear-gradient(135deg, #f8fafc, #e2e8f0);
  transition: transform 0.3s ease;
}

.team-card:hover {
  transform: translateY(-4px);
}

.member-avatar {
  font-size: 64px;
  margin-bottom: 16px;
}

.member-name {
  font-size: 20px;
  font-weight: 600;
  margin: 0 0 8px;
  color: #1a202c;
}

.member-role {
  font-size: 14px;
  color: #667eea;
  margin: 0 0 12px;
  font-weight: 500;
}

.member-desc {
  font-size: 14px;
  line-height: 1.6;
  color: #4a5568;
  margin: 0;
}

.timeline {
  position: relative;
  padding-left: 40px;
}

.timeline::before {
  content: '';
  position: absolute;
  left: 20px;
  top: 0;
  bottom: 0;
  width: 2px;
  background: linear-gradient(180deg, #6366f1, #8b5cf6);
}

.timeline-item {
  position: relative;
  margin-bottom: 40px;
}

.timeline-dot {
  position: absolute;
  left: -30px;
  top: 8px;
  width: 20px;
  height: 20px;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  border-radius: 50%;
  box-shadow: 0 0 0 4px rgba(255, 255, 255, 0.8);
}

.timeline-date {
  font-size: 14px;
  color: #667eea;
  font-weight: 600;
  margin-bottom: 8px;
}

.timeline-title {
  font-size: 20px;
  font-weight: 600;
  margin: 0 0 8px;
  color: #1a202c;
}

.timeline-desc {
  font-size: 14px;
  line-height: 1.6;
  color: #4a5568;
  margin: 0;
}

.contact-content {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 60px;
  align-items: start;
}

.contact-info {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.contact-item {
  display: flex;
  align-items: center;
  gap: 16px;
  font-size: 16px;
  color: #4a5568;
}

.contact-icon {
  font-size: 24px;
}

.contact-form .ant-form-item {
  margin-bottom: 24px;
}

.contact-form .ant-btn {
  height: 48px;
  padding: 0 32px;
  font-size: 16px;
  font-weight: 600;
  border-radius: 24px;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  border: none;
  box-shadow: 0 4px 16px rgba(102, 126, 234, 0.3);
}

.contact-form .ant-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 24px rgba(102, 126, 234, 0.4);
}

@media (max-width: 768px) {
  .page-title {
    font-size: 32px;
  }

  .page-subtitle {
    font-size: 16px;
  }

  .intro-section {
    grid-template-columns: 1fr;
    text-align: center;
  }

  .values-grid,
  .team-grid {
    grid-template-columns: 1fr;
  }

  .contact-content {
    grid-template-columns: 1fr;
  }

  .timeline {
    padding-left: 20px;
  }

  .timeline::before {
    left: 10px;
  }

  .timeline-dot {
    left: -15px;
  }
}
</style>
