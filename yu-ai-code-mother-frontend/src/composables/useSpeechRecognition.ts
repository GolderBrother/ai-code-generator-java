import { ref } from 'vue'
import { message } from 'ant-design-vue'

export function useSpeechRecognition() {
  const isListening = ref(false)
  const transcript = ref('')
  let recognition: SpeechRecognition | null = null

  const isSupported = 'SpeechRecognition' in window || 'webkitSpeechRecognition' in window

  if (isSupported) {
    const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition
    recognition = new SpeechRecognition()
    recognition.continuous = false
    recognition.lang = 'zh-CN'
    recognition.interimResults = true

    recognition.onresult = (event) => {
      let finalTranscript = ''
      for (let i = event.resultIndex; i < event.results.length; ++i) {
        if (event.results[i].isFinal) {
          finalTranscript += event.results[i][0].transcript
        }
      }
      transcript.value = finalTranscript
    }

    recognition.onend = () => {
      isListening.value = false
    }

    recognition.onerror = (event) => {
      console.error('语音识别错误:', event.error)
      message.error(`语音识别错误: ${event.error}`)
      isListening.value = false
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
