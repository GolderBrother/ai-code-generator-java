import { ref, onMounted, onUnmounted } from 'vue'

export interface TouchGestureOptions {
  threshold?: number // 滑动触发阈值，默认50px
  preventScroll?: boolean // 是否阻止默认滚动
}

export function useTouch(element: HTMLElement | null, options: TouchGestureOptions = {}) {
  const { threshold = 50, preventScroll = false } = options
  
  const startX = ref(0)
  const startY = ref(0)
  const endX = ref(0)
  const endY = ref(0)
  const isTouch = ref(false)
  
  // 手势方向
  const direction = ref<'left' | 'right' | 'up' | 'down' | null>(null)
  const distance = ref(0)
  
  const handleTouchStart = (e: TouchEvent) => {
    isTouch.value = true
    startX.value = e.touches[0].clientX
    startY.value = e.touches[0].clientY
    
    if (preventScroll) {
      e.preventDefault()
    }
  }
  
  const handleTouchMove = (e: TouchEvent) => {
    if (!isTouch.value) return
    
    endX.value = e.touches[0].clientX
    endY.value = e.touches[0].clientY
    
    if (preventScroll) {
      e.preventDefault()
    }
  }
  
  const handleTouchEnd = (e: TouchEvent) => {
    if (!isTouch.value) return
    
    const deltaX = endX.value - startX.value
    const deltaY = endY.value - startY.value
    const absDeltaX = Math.abs(deltaX)
    const absDeltaY = Math.abs(deltaY)
    
    // 计算距离
    distance.value = Math.sqrt(deltaX * deltaX + deltaY * deltaY)
    
    // 判断方向
    if (distance.value >= threshold) {
      if (absDeltaX > absDeltaY) {
        // 水平滑动
        direction.value = deltaX > 0 ? 'right' : 'left'
      } else {
        // 垂直滑动
        direction.value = deltaY > 0 ? 'down' : 'up'
      }
    } else {
      direction.value = null
    }
    
    isTouch.value = false
    
    if (preventScroll) {
      e.preventDefault()
    }
  }
  
  const bindEvents = (el: HTMLElement) => {
    el.addEventListener('touchstart', handleTouchStart, { passive: !preventScroll })
    el.addEventListener('touchmove', handleTouchMove, { passive: !preventScroll })
    el.addEventListener('touchend', handleTouchEnd, { passive: !preventScroll })
  }
  
  const unbindEvents = (el: HTMLElement) => {
    el.removeEventListener('touchstart', handleTouchStart)
    el.removeEventListener('touchmove', handleTouchMove)
    el.removeEventListener('touchend', handleTouchEnd)
  }
  
  onMounted(() => {
    if (element) {
      bindEvents(element)
    }
  })
  
  onUnmounted(() => {
    if (element) {
      unbindEvents(element)
    }
  })
  
  return {
    direction,
    distance,
    isTouch,
    startX,
    startY,
    endX,
    endY,
    bindEvents,
    unbindEvents
  }
}

// 检测设备类型
export function useDeviceDetection() {
  const isMobile = ref(false)
  const isTablet = ref(false)
  const isDesktop = ref(false)
  const isTouchDevice = ref(false)
  
  const detectDevice = () => {
    const userAgent = navigator.userAgent.toLowerCase()
    const width = window.innerWidth
    
    // 检测触摸设备
    isTouchDevice.value = 'ontouchstart' in window || navigator.maxTouchPoints > 0
    
    // 根据屏幕宽度判断设备类型
    if (width <= 480) {
      isMobile.value = true
      isTablet.value = false
      isDesktop.value = false
    } else if (width <= 1024) {
      isMobile.value = false
      isTablet.value = true
      isDesktop.value = false
    } else {
      isMobile.value = false
      isTablet.value = false
      isDesktop.value = true
    }
    
    // 特殊设备检测
    if (userAgent.includes('ipad') || 
        (userAgent.includes('safari') && isTouchDevice.value && width >= 768)) {
      isTablet.value = true
      isMobile.value = false
      isDesktop.value = false
    }
  }
  
  onMounted(() => {
    detectDevice()
    window.addEventListener('resize', detectDevice)
  })
  
  onUnmounted(() => {
    window.removeEventListener('resize', detectDevice)
  })
  
  return {
    isMobile,
    isTablet,
    isDesktop,
    isTouchDevice
  }
}