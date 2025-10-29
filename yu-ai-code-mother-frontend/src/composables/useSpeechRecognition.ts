import { ref } from 'vue'
import { message } from 'ant-design-vue'

// 声明 SpeechRecognition 接口
declare global {
  interface Window {
    SpeechRecognition: any
    webkitSpeechRecognition: any
  }
}

export function useSpeechRecognition() {
  const isListening = ref(false)
  const transcript = ref('')
  let recognition: any = null

  const isSupported = 'SpeechRecognition' in window || 'webkitSpeechRecognition' in window

  if (isSupported) {
    const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition
    recognition = new SpeechRecognition()
    recognition.continuous = false
    recognition.lang = 'zh-CN'
    recognition.interimResults = true
    recognition.maxAlternatives = 1

    recognition.onstart = () => {
      isListening.value = true
      message.info('开始语音识别，请说话...')
    }

    recognition.onresult = (event: any) => {
      let finalTranscript = ''
      let interimTranscript = ''
      
      for (let i = event.resultIndex; i < event.results.length; ++i) {
        const transcriptPart = event.results[i][0].transcript
        if (event.results[i].isFinal) {
          finalTranscript += transcriptPart
        } else {
          interimTranscript += transcriptPart
        }
      }
      
      if (finalTranscript) {
        transcript.value = finalTranscript
        message.success('语音识别完成')
      }
    }

    recognition.onend = () => {
      isListening.value = false
    }

    recognition.onerror = (event: any) => {
      console.error('语音识别错误:', event.error)
      isListening.value = false
      
      switch (event.error) {
        case 'no-speech':
          message.warning('未检测到语音，请重试')
          break
        case 'audio-capture':
          message.error('无法访问麦克风，请检查权限设置')
          break
        case 'not-allowed':
          message.error('麦克风权限被拒绝，请在浏览器设置中允许访问麦克风')
          break
        case 'network':
          message.error('网络错误，请检查网络连接')
          break
        default:
          message.error(`语音识别错误: ${event.error}`)
      }
    }
  }

  const start = () => {
    if (!isSupported) {
      message.error('您的浏览器不支持语音识别')
      return
    }
    if (isListening.value) return
    transcript.value = ''
    recognition?.start()
    isListening.value = true
  }

  const stop = () => {
    if (!isListening.value) return
    recognition?.stop()
    isListening.value = false
  }

  const toggle = () => {
    if (isListening.value) {
      stop()
    } else {
      start()
    }
  }

  return { isListening, transcript, start, stop, toggle, isSupported }
}
