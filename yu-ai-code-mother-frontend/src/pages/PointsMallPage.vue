<template>
  <div class="points-mall-page">
    <div class="container">
      <!-- 页面标题 -->
      <div class="page-header">
        <div class="header-top">
          <a-button type="text" @click="goToPersonalCenter" class="back-button">
            <template #icon>
              <ArrowLeftOutlined />
            </template>
            返回个人中心
          </a-button>
          <div class="points-display">
            <div class="points-card">
              <div class="points-icon">💰</div>
              <div class="points-info">
                <div class="points-label">当前积分</div>
                <div class="points-value">{{ userPoints }}</div>
              </div>
            </div>
          </div>
        </div>
        <h1 class="page-title">积分商城</h1>
        <p class="page-subtitle">了解积分规则,合理使用积分,享受更好的服务</p>
      </div>

      <!-- 积分规则说明 -->
      <div class="rules-section">
        <div class="rules-card">
          <div class="rules-header">
            <div class="rules-icon">📁</div>
            <h2 class="rules-title">积分规则说明</h2>
          </div>
          <p class="rules-description">
            积分是平台的虚拟货币,可用于体验各种AI服务。通过以下方式可以获得或消耗积分:
          </p>

          <div class="earn-section">
            <h3 class="earn-title">
              <span class="earn-icon">📈</span>
              获得积分
            </h3>
            <div class="earn-list">
              <div class="earn-item">
                <div class="earn-item-icon">🎉</div>
                <div class="earn-item-content">
                  <div class="earn-item-title">用户注册</div>
                  <div class="earn-item-desc">新用户注册成功即可获得积分奖励</div>
                </div>
                <div class="earn-item-points">+30</div>
              </div>

              <div class="earn-item">
                <div class="earn-item-icon">🔗</div>
                <div class="earn-item-content">
                  <div class="earn-item-title">邀请码注册</div>
                  <div class="earn-item-desc">使用他人邀请码注册可获得额外积分</div>
                </div>
                <div class="earn-item-points">+50</div>
              </div>

              <div class="earn-item">
                <div class="earn-item-icon">👥</div>
                <div class="earn-item-content">
                  <div class="earn-item-title">邀请他人</div>
                  <div class="earn-item-desc">成功邀请他人注册并使用您的邀请码</div>
                </div>
                <div class="earn-item-points">+50</div>
              </div>

              <div class="earn-item">
                <div class="earn-item-icon">📅</div>
                <div class="earn-item-content">
                  <div class="earn-item-title">每日签到</div>
                  <div class="earn-item-desc">每日签到可获得积分</div>
                </div>
                <div class="earn-item-points">+10</div>
              </div>
            </div>
          </div>

          <div class="consume-section">
            <h3 class="consume-title">
              <span class="consume-icon">💸</span>
              消耗积分
            </h3>
            <div class="consume-list">
              <div class="consume-item">
                <div class="consume-item-icon">📱</div>
                <div class="consume-item-content">
                  <div class="consume-item-title">创建应用</div>
                  <div class="consume-item-desc">每次创建应用消耗积分</div>
                </div>
                <div class="consume-item-points">-5</div>
              </div>

              <div class="consume-item">
                <div class="consume-item-icon">💬</div>
                <div class="consume-item-content">
                  <div class="consume-item-title">应用对话</div>
                  <div class="consume-item-desc">每次与AI对话消耗积分</div>
                </div>
                <div class="consume-item-points">-2</div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 分类导航 -->
      <div class="category-nav">
        <a-button
          v-for="category in categories"
          :key="category.key"
          :type="activeCategory === category.key ? 'primary' : 'default'"
          @click="activeCategory = category.key"
          class="category-btn"
        >
          <template #icon>
            <span>{{ category.icon }}</span>
          </template>
          {{ category.name }}
        </a-button>
      </div>

      <!-- 商品列表 -->
      <div class="products-section">
        <div class="products-grid">
          <div class="product-card" v-for="product in filteredProducts" :key="product.id">
            <div class="product-image">
              <div class="image-placeholder">{{ product.icon }}</div>
              <div class="product-badge" v-if="product.isNew">NEW</div>
              <div class="product-badge hot" v-if="product.isHot">HOT</div>
            </div>
            <div class="product-info">
              <h3 class="product-title">{{ product.title }}</h3>
              <p class="product-desc">{{ product.description }}</p>
              <div class="product-meta">
                <div class="product-points">
                  <span class="points-icon">💰</span>
                  <span class="points-value">{{ product.points }}</span>
                </div>
                <div class="product-stock" v-if="product.stock !== -1">
                  库存: {{ product.stock }}
                </div>
              </div>
              <div class="product-actions">
                <a-button
                  type="primary"
                  :disabled="!canExchange(product)"
                  @click="exchangeProduct(product)"
                  class="exchange-btn"
                >
                  {{ canExchange(product) ? '立即兑换' : '积分不足' }}
                </a-button>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 兑换记录 -->
      <div class="exchange-history-section">
        <h2 class="section-title">兑换记录</h2>
        <div class="history-list">
          <div class="history-item" v-for="record in exchangeHistory" :key="record.id">
            <div class="history-icon">{{ record.icon }}</div>
            <div class="history-content">
              <h4 class="history-title">{{ record.productName }}</h4>
              <p class="history-desc">{{ record.description }}</p>
              <span class="history-time">{{ formatTime(record.time) }}</span>
            </div>
            <div class="history-status" :class="record.status">
              {{ getStatusText(record.status) }}
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 兑换确认弹窗 -->
    <a-modal
      v-model:open="exchangeModalVisible"
      title="确认兑换"
      :width="500"
      @ok="confirmExchange"
      @cancel="cancelExchange"
    >
      <div class="exchange-modal-content">
        <div class="product-preview">
          <div class="preview-icon">{{ selectedProduct?.icon }}</div>
          <div class="preview-info">
            <h3>{{ selectedProduct?.title }}</h3>
            <p>{{ selectedProduct?.description }}</p>
          </div>
        </div>
        <div class="exchange-details">
          <div class="detail-row">
            <span>所需积分:</span>
            <span class="points-required">{{ selectedProduct?.points }}</span>
          </div>
          <div class="detail-row">
            <span>当前积分:</span>
            <span class="current-points">{{ userPoints }}</span>
          </div>
          <div class="detail-row total">
            <span>兑换后剩余:</span>
            <span class="remaining-points">{{ userPoints - (selectedProduct?.points || 0) }}</span>
          </div>
        </div>
      </div>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { useRouter } from 'vue-router'
import { useLoginUserStore } from '@/stores/loginUser'
import { ArrowLeftOutlined } from '@ant-design/icons-vue'

const loginUserStore = useLoginUserStore()
const router = useRouter()

// 用户积分
const userPoints = computed(() => loginUserStore.userPoints)

// 返回个人中心
const goToPersonalCenter = () => {
  router.push('/personal')
}

// 当前分类
const activeCategory = ref('all')

// 分类列表
const categories = [
  { key: 'all', name: '全部', icon: '🏪' },
  { key: 'digital', name: '数字商品', icon: '💻' },
  { key: 'physical', name: '实物礼品', icon: '🎁' },
  { key: 'service', name: '服务特权', icon: '⭐' },
  { key: 'coupon', name: '优惠券', icon: '🎫' }
]

// 商品列表
const products = ref([
  {
    id: 1,
    title: 'VIP会员月卡',
    description: '享受高级功能，无限制使用AI生成',
    points: 100,
    category: 'service',
    icon: '👑',
    isNew: true,
    isHot: false,
    stock: 50
  },
  {
    id: 2,
    title: '定制头像框',
    description: '专属头像框，彰显个性',
    points: 50,
    category: 'digital',
    icon: '🖼️',
    isNew: false,
    isHot: true,
    stock: 100
  },
  {
    id: 3,
    title: '应用生成加速券',
    description: '生成速度提升50%，有效期7天',
    points: 30,
    category: 'service',
    icon: '⚡',
    isNew: false,
    isHot: false,
    stock: 200
  },
  {
    id: 4,
    title: '精美笔记本',
    description: '高品质笔记本，记录你的创意',
    points: 200,
    category: 'physical',
    icon: '📓',
    isNew: false,
    isHot: false,
    stock: 20
  },
  {
    id: 5,
    title: '咖啡券',
    description: '星巴克咖啡券，价值30元',
    points: 150,
    category: 'coupon',
    icon: '☕',
    isNew: true,
    isHot: false,
    stock: 30
  },
  {
    id: 6,
    title: '专属主题',
    description: '深色主题，护眼舒适',
    points: 25,
    category: 'digital',
    icon: '🌙',
    isNew: false,
    isHot: false,
    stock: -1
  },
  {
    id: 7,
    title: '优先客服',
    description: '专属客服通道，问题快速解决',
    points: 80,
    category: 'service',
    icon: '🎧',
    isNew: false,
    isHot: true,
    stock: 100
  },
  {
    id: 8,
    title: '定制T恤',
    description: '印有平台LOGO的纪念T恤',
    points: 300,
    category: 'physical',
    icon: '👕',
    isNew: false,
    isHot: false,
    stock: 15
  }
])

// 兑换记录
const exchangeHistory = ref([
  {
    id: 1,
    productName: 'VIP会员月卡',
    description: '已激活，有效期至2024-10-05',
    points: 100,
    time: new Date(Date.now() - 2 * 24 * 60 * 60 * 1000),
    status: 'completed',
    icon: '👑'
  },
  {
    id: 2,
    productName: '定制头像框',
    description: '已发放到账户，请查收',
    points: 50,
    time: new Date(Date.now() - 5 * 24 * 60 * 60 * 1000),
    status: 'completed',
    icon: '🖼️'
  },
  {
    id: 3,
    productName: '咖啡券',
    description: '兑换码已发送到邮箱',
    points: 150,
    time: new Date(Date.now() - 7 * 24 * 60 * 60 * 1000),
    status: 'pending',
    icon: '☕'
  }
])

// 兑换弹窗
const exchangeModalVisible = ref(false)
const selectedProduct = ref<any>(null)

// 过滤商品
const filteredProducts = computed(() => {
  if (activeCategory.value === 'all') {
    return products.value
  }
  return products.value.filter(product => product.category === activeCategory.value)
})

// 检查是否可以兑换
const canExchange = (product: any) => {
  return loginUserStore.userPoints >= product.points && (product.stock === -1 || product.stock > 0)
}

// 兑换商品
const exchangeProduct = (product: any) => {
  if (!canExchange(product)) {
    message.warning('积分不足或商品缺货')
    return
  }

  selectedProduct.value = product
  exchangeModalVisible.value = true
}

// 确认兑换
const confirmExchange = async () => {
  if (!selectedProduct.value) return

  try {
    // 模拟API调用
    await new Promise(resolve => setTimeout(resolve, 1000))

    // 扣除积分
    const success = loginUserStore.deductPoints(selectedProduct.value.points)
    if (!success) {
      message.error('积分不足')
      return
    }

    // 减少库存
    if (selectedProduct.value.stock > 0) {
      selectedProduct.value.stock--
    }

    // 添加到兑换记录
    exchangeHistory.value.unshift({
      id: Date.now(),
      productName: selectedProduct.value.title,
      description: '兑换成功，请查收',
      points: selectedProduct.value.points,
      time: new Date(),
      status: 'completed',
      icon: selectedProduct.value.icon
    })

    message.success('兑换成功！')
    exchangeModalVisible.value = false
    selectedProduct.value = null
  } catch (error) {
    message.error('兑换失败，请重试')
  }
}

// 取消兑换
const cancelExchange = () => {
  exchangeModalVisible.value = false
  selectedProduct.value = null
}

// 获取状态文本
const getStatusText = (status: string) => {
  const statusMap = {
    completed: '已完成',
    pending: '处理中',
    failed: '失败'
  }
  return statusMap[status] || '未知'
}

// 格式化时间
const formatTime = (time: Date) => {
  const now = new Date()
  const diff = now.getTime() - time.getTime()
  const days = Math.floor(diff / (1000 * 60 * 60 * 24))

  if (days === 0) {
    return '今天'
  } else if (days === 1) {
    return '昨天'
  } else {
    return `${days}天前`
  }
}

onMounted(() => {
  // 初始化用户数据
  loginUserStore.initUserData()
})
</script>

<style scoped>
.points-mall-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  padding: 40px 0;
}

.container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
}

.page-header {
  text-align: center;
  margin-bottom: 40px;
  color: white;
}

.header-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 32px;
}

.back-button {
  color: white !important;
  font-size: 16px;
  font-weight: 500;
  padding: 8px 16px;
  border-radius: 8px;
  transition: all 0.3s ease;
}

.back-button:hover {
  background: rgba(255, 255, 255, 0.1) !important;
  color: white !important;
}

.page-title {
  font-size: 48px;
  font-weight: 700;
  margin: 0 0 16px;
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.3);
}

.page-subtitle {
  font-size: 20px;
  margin: 0 0 32px;
  opacity: 0.9;
}

.points-display {
  display: flex;
  justify-content: center;
}

.points-card {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 20px;
  padding: 20px 28px;
  display: flex;
  align-items: center;
  gap: 16px;
  box-shadow: 0 12px 40px rgba(102, 126, 234, 0.3);
  backdrop-filter: blur(10px);
  border: 1px solid rgba(255, 255, 255, 0.2);
  transition: all 0.3s ease;
}

.points-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 16px 50px rgba(102, 126, 234, 0.4);
}

.points-icon {
  font-size: 36px;
  filter: drop-shadow(0 2px 4px rgba(0, 0, 0, 0.2));
}

.points-info {
  text-align: left;
}

.points-label {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.8);
  margin-bottom: 4px;
  font-weight: 500;
}

.points-value {
  font-size: 28px;
  font-weight: 700;
  color: white;
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.3);
}

.rules-section {
  margin-bottom: 40px;
}

.rules-card {
  background: rgba(255, 255, 255, 0.95);
  border-radius: 20px;
  padding: 40px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(10px);
}

.rules-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 24px;
}

.rules-icon {
  font-size: 24px;
}

.rules-title {
  font-size: 24px;
  font-weight: 600;
  color: #1a202c;
  margin: 0;
}

.rules-description {
  font-size: 16px;
  color: #6b7280;
  line-height: 1.6;
  margin-bottom: 32px;
}

.earn-section, .consume-section {
  margin-bottom: 32px;
}

.earn-title, .consume-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 20px;
  font-weight: 600;
  color: #1a202c;
  margin: 0 0 20px;
}

.earn-icon, .consume-icon {
  font-size: 20px;
}

.earn-list, .consume-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.earn-item, .consume-item {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 20px;
  background: #f8fafc;
  border-radius: 12px;
  transition: all 0.3s ease;
}

.earn-item:hover, .consume-item:hover {
  background: #e6f3ff;
  transform: translateY(-2px);
}

.earn-item-icon, .consume-item-icon {
  font-size: 24px;
  flex-shrink: 0;
}

.earn-item-content, .consume-item-content {
  flex: 1;
}

.earn-item-title, .consume-item-title {
  font-size: 16px;
  font-weight: 600;
  color: #1a202c;
  margin: 0 0 4px;
}

.earn-item-desc, .consume-item-desc {
  font-size: 14px;
  color: #6b7280;
  margin: 0;
}

.earn-item-points, .consume-item-points {
  font-size: 18px;
  font-weight: 700;
  padding: 8px 16px;
  border-radius: 20px;
  flex-shrink: 0;
}

.earn-item-points {
  background: #f0fdf4;
  color: #16a34a;
}

.consume-item-points {
  background: #fef2f2;
  color: #dc2626;
}

.category-nav {
  display: flex;
  justify-content: center;
  gap: 12px;
  margin-bottom: 40px;
  flex-wrap: wrap;
}

.category-btn {
  height: 40px;
  padding: 0 20px;
  border-radius: 20px;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 8px;
}

.products-section {
  margin-bottom: 40px;
}

.products-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 24px;
}

.product-card {
  background: rgba(255, 255, 255, 0.95);
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(10px);
  transition: all 0.3s ease;
}

.product-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.15);
}

.product-image {
  position: relative;
  height: 120px;
  background: linear-gradient(135deg, #f8fafc, #e2e8f0);
  display: flex;
  align-items: center;
  justify-content: center;
}

.image-placeholder {
  font-size: 48px;
}

.product-badge {
  position: absolute;
  top: 12px;
  right: 12px;
  background: #10b981;
  color: white;
  padding: 4px 8px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 600;
}

.product-badge.hot {
  background: #ef4444;
}

.product-info {
  padding: 20px;
}

.product-title {
  font-size: 18px;
  font-weight: 600;
  color: #1a202c;
  margin: 0 0 8px;
}

.product-desc {
  font-size: 14px;
  color: #6b7280;
  margin: 0 0 16px;
  line-height: 1.5;
}

.product-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.product-points {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 16px;
  font-weight: 600;
  color: #f59e0b;
}

.product-stock {
  font-size: 12px;
  color: #9ca3af;
}

.product-actions {
  width: 100%;
}

.exchange-btn {
  width: 100%;
  height: 40px;
  border-radius: 20px;
  font-weight: 600;
}

.exchange-history-section {
  background: rgba(255, 255, 255, 0.95);
  border-radius: 20px;
  padding: 40px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(10px);
}

.section-title {
  font-size: 24px;
  font-weight: 600;
  color: #1a202c;
  margin: 0 0 24px;
}

.history-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.history-item {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px;
  background: #f8fafc;
  border-radius: 12px;
  transition: all 0.3s ease;
}

.history-item:hover {
  background: #e6f3ff;
}

.history-icon {
  font-size: 24px;
  flex-shrink: 0;
}

.history-content {
  flex: 1;
}

.history-title {
  font-size: 16px;
  font-weight: 600;
  color: #1a202c;
  margin: 0 0 4px;
}

.history-desc {
  font-size: 14px;
  color: #6b7280;
  margin: 0 0 4px;
}

.history-time {
  font-size: 12px;
  color: #9ca3af;
}

.history-status {
  padding: 4px 12px;
  border-radius: 16px;
  font-size: 12px;
  font-weight: 600;
}

.history-status.completed {
  background: #f0fdf4;
  color: #16a34a;
}

.history-status.pending {
  background: #fef3c7;
  color: #d97706;
}

.history-status.failed {
  background: #fef2f2;
  color: #dc2626;
}

.exchange-modal-content {
  padding: 20px 0;
}

.product-preview {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 24px;
  padding: 16px;
  background: #f8fafc;
  border-radius: 12px;
}

.preview-icon {
  font-size: 32px;
}

.preview-info h3 {
  font-size: 18px;
  font-weight: 600;
  color: #1a202c;
  margin: 0 0 4px;
}

.preview-info p {
  font-size: 14px;
  color: #6b7280;
  margin: 0;
}

.exchange-details {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.detail-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 0;
  border-bottom: 1px solid #e5e7eb;
}

.detail-row.total {
  font-weight: 600;
  border-bottom: none;
  border-top: 2px solid #e5e7eb;
  padding-top: 12px;
}

.points-required {
  color: #f59e0b;
  font-weight: 600;
}

.current-points {
  color: #10b981;
  font-weight: 600;
}

.remaining-points {
  color: #667eea;
  font-weight: 600;
}

@media (max-width: 768px) {
  .header-top {
    flex-direction: column;
    gap: 16px;
    align-items: center;
  }

  .back-button {
    order: 2;
  }

  .points-display {
    order: 1;
  }

  .page-title {
    font-size: 32px;
  }

  .page-subtitle {
    font-size: 16px;
  }

  .points-card {
    padding: 16px 24px;
  }

  .points-value {
    font-size: 24px;
  }

  .products-grid {
    grid-template-columns: 1fr;
  }

  .category-nav {
    justify-content: flex-start;
    overflow-x: auto;
    padding-bottom: 8px;
  }

  .category-btn {
    flex-shrink: 0;
  }
}
</style>
