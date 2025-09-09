<template>
  <a-layout-footer class="footer">
    <div class="footer-content">
      <div class="footer-main">
        <div class="footer-section">
          <h4 class="footer-title">AI应用生成平台</h4>
          <p class="footer-desc">让AI技术赋能每一个创意想法，轻松创建属于自己的数字作品</p>
        </div>

        <div class="footer-section">
          <h4 class="footer-title">快速导航</h4>
          <div class="footer-links">
            <a href="/" class="footer-link">主页</a>
            <a href="/quick-start" class="footer-link">快速上手</a>
            <a href="/about" class="footer-link">关于我们</a>
            <a href="/personal" class="footer-link">个人中心</a>
          </div>
        </div>

        <div class="footer-section">
          <h4 class="footer-title">技术支持</h4>
          <div class="footer-links">
            <a href="mailto:support@example.com" class="footer-link">技术支持</a>
            <a href="/help" class="footer-link">帮助中心</a>
            <a href="/feedback" class="footer-link">意见反馈</a>
          </div>
        </div>
      </div>

      <div class="footer-bottom">
        <div class="footer-copyright">
          <p class="copyright">
            © {{ new Date().getFullYear() }} AI应用生成平台. All rights reserved.
          </p>
          <p class="author-info">
            Powered by
            <a
              href="https://www.codefather.cn"
              target="_blank"
              rel="noopener noreferrer"
              class="author-link"
            >
              Jamese
            </a>
          </p>
        </div>
      </div>
    </div>
  </a-layout-footer>
</template>

<script setup lang="ts">
// 无需额外的响应式数据
</script>

<style scoped>
.footer {
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border-top: 1px solid rgba(99, 102, 241, 0.2);
  margin-top: 60px;
  padding: 0;
}

.footer-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 40px 20px 20px;
}

.footer-main {
  display: grid;
  grid-template-columns: 2fr 1fr 1fr;
  gap: 40px;
  margin-bottom: 30px;
}

.footer-section {
  display: flex;
  flex-direction: column;
}

.footer-title {
  font-size: 16px;
  font-weight: 600;
  color: #6366f1;
  margin: 0 0 16px;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.footer-desc {
  font-size: 14px;
  color: #64748b;
  line-height: 1.6;
  margin: 0;
}

.footer-links {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.footer-link {
  color: #64748b;
  text-decoration: none;
  font-size: 14px;
  transition: all 0.3s ease;
  padding: 4px 0;
}

.footer-link:hover {
  color: #6366f1;
  transform: translateX(4px);
}

.footer-bottom {
  border-top: 1px solid rgba(99, 102, 241, 0.1);
  padding-top: 20px;
}

.footer-copyright {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
}

.copyright {
  margin: 0;
  color: #64748b;
  font-size: 14px;
}

.author-info {
  margin: 0;
  color: #64748b;
  font-size: 14px;
}

.author-link {
  color: #6366f1;
  text-decoration: none;
  font-weight: 500;
  transition: all 0.3s ease;
}

.author-link:hover {
  color: #8b5cf6;
  text-decoration: underline;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .footer-main {
    grid-template-columns: 1fr;
    gap: 30px;
  }

  .footer-content {
    padding: 30px 16px 20px;
  }

  .footer-copyright {
    flex-direction: column;
    text-align: center;
  }
}

@media (max-width: 480px) {
  .footer-content {
    padding: 20px 12px 16px;
  }

  .footer-main {
    gap: 24px;
  }

  .footer-title {
    font-size: 15px;
  }

  .footer-desc,
  .footer-link,
  .copyright,
  .author-info {
    font-size: 13px;
  }
}
</style>
