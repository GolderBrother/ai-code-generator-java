import { useImageStore } from '@/stores/imageStore'

export function useScreenCapture() {
  const imageStore = useImageStore()

  const capture = async () => {
    try {
      // Check if browser supports screen capture API
      if (!('mediaDevices' in navigator) || !navigator.mediaDevices.getDisplayMedia) {
        throw new Error('unsupported')
      }
      
      // Check if we're in a secure context (required for screen capture)
      const isSecure = window.isSecureContext || location.hostname === 'localhost' || location.hostname === '127.0.0.1'
      if (!isSecure) {
        throw new Error('insecure-context')
      }
      
      // Request screen capture permission
      const stream = await navigator.mediaDevices.getDisplayMedia({ 
        video: {
          cursor: "always"
        },
        audio: false
      })
      
      try {
        const track = stream.getVideoTracks()[0]
        
        // Use ImageCapture API if available for better quality
        const ImageCaptureCtor = (window as any).ImageCapture
        const imageCapture = ImageCaptureCtor ? new ImageCaptureCtor(track) : null
        let bitmap: ImageBitmap
        
        if (imageCapture && imageCapture.grabFrame) {
          // Modern browsers with ImageCapture support
          bitmap = await imageCapture.grabFrame()
        } else {
          // Fallback for browsers without ImageCapture
          const video = document.createElement('video')
          video.srcObject = stream
          await video.play()
          
          // Wait for video to be ready
          await new Promise(resolve => {
            video.onloadeddata = resolve
            setTimeout(resolve, 1000) // Fallback timeout
          })
          
          const canvas = document.createElement('canvas')
          canvas.width = video.videoWidth
          canvas.height = video.videoHeight
          const ctx = canvas.getContext('2d')!
          ctx.drawImage(video, 0, 0)
          bitmap = await createImageBitmap(canvas)
        }
        
        // Convert bitmap to file
        const canvas = document.createElement('canvas')
        canvas.width = bitmap.width
        canvas.height = bitmap.height
        const ctx = canvas.getContext('2d')!
        ctx.drawImage(bitmap, 0, 0)
        
        const blob = await new Promise<Blob>(resolve => 
          canvas.toBlob(blob => resolve(blob!), 'image/png', 0.95)
        )
        
        const file = new File([blob], `screencap-${Date.now()}.png`, { type: 'image/png' })
        const url = URL.createObjectURL(file)
        
        // Add to image store
        imageStore.addImages([{ 
          id: Date.now().toString(36), 
          name: file.name, 
          url, 
          file, 
          size: file.size 
        } as any])
        
        // Stop all tracks
        stream.getTracks().forEach(t => t.stop())
        
        return { file, url, success: true }
        
      } catch (innerErr) {
        // Clean up on error
        stream.getTracks().forEach(t => t.stop())
        throw innerErr
      }
      
    } catch (err) {
      const error = err as Error
      console.warn('Screen capture failed:', error.message)
      
      // Return detailed error information for better user guidance
      if (error.message === 'unsupported') {
        return { 
          manual: true, 
          reason: '您的浏览器不支持屏幕截图功能',
          instruction: '请使用系统截图工具（如 Command+Shift+4）截图，然后在此处粘贴即可'
        }
      } else if (error.message === 'insecure-context') {
        return { 
          manual: true, 
          reason: '当前环境不支持屏幕截图',
          instruction: '请使用 https 协议访问或使用系统截图工具'
        }
      } else if (error.name === 'NotAllowedError' || error.name === 'PermissionDeniedError') {
        return { 
          manual: true, 
          reason: '截图权限被拒绝',
          instruction: '请允许屏幕分享权限或使用系统截图工具'
        }
      }
      
      return { 
        manual: true, 
        reason: '截图失败',
        instruction: '请使用系统截图工具（如 Command+Shift+4）截图，然后在此处粘贴即可'
      }
    }
  }

  return { capture }
}
