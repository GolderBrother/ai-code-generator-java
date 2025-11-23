# Design: Vision Model Switch for URL Image Support

**Change ID**: `switch-vision-model-url-support`  
**Version**: 1.0  
**Last Updated**: 2025-11-23  

---

## Design Overview

### Goal
Switch from `qwen3-vl-plus` to `qwen-vl-max` to enable URL-based image access for vision analysis.

### Scope
- **In Scope**: Configuration change, testing, validation
- **Out of Scope**: Code refactoring, UI changes, new features

---

## Model Capability Comparison

### Current Model: qwen3-vl-plus
| Feature | Support |
|---------|---------|
| URL image access | ❌ No |
| Base64 image input | ✅ Yes |
| Max resolution | 1024x1024 |
| Cost per 1K tokens | ~0.001元 |
| Typical response time | 2-5s |

**Why it fails**:
- Cannot fetch images from HTTP/HTTPS URLs
- Returns generic template when given image URLs
- Requires base64-encoded image in message content

### Target Model: qwen-vl-max
| Feature | Support |
|---------|---------|
| URL image access | ✅ Yes |
| Base64 image input | ✅ Yes |
| Max resolution | 4096x4096 |
| Cost per 1K tokens | ~0.008元 |
| Typical response time | 3-8s |

**Advantages**:
- Native support for image URLs (our use case)
- Better vision understanding
- Higher resolution support
- More detailed analysis

**Trade-offs**:
- 8x cost increase per request
- Slightly slower response time
- May consume quota faster

---

## Architecture Impact

### Current Flow (Broken)
```
User uploads image
  ↓
Frontend → Backend /upload/image
  ↓
Store in COS → Return COS URL
  ↓
Frontend sends message with COS URL
  ↓
Backend → Vision Model (qwen3-vl-plus)
  ↓
Model receives URL but cannot access
  ↓
Returns error: "无法查看图片"
  ↓
❌ Code generation fails
```

### Fixed Flow (After Model Switch)
```
User uploads image
  ↓
Frontend → Backend /upload/image
  ↓
Store in COS → Return COS URL
  ↓
Frontend sends message with COS URL
  ↓
Backend → Vision Model (qwen-vl-max)
  ↓
Model fetches image from URL ✅
  ↓
Analyzes image and returns design details
  ↓
Code generator uses analysis
  ↓
✅ Vue code generated successfully
```

### Components Affected

**Changed**:
- `application.yml`: Vision model configuration

**Unchanged**:
- `ImageAnalysisServiceImpl.java`: Already has retry logic
- `VisionAnalysisService.java`: Uses LangChain4j generic interface
- Frontend image handling: Already updated to use COS URLs
- COS upload service: No changes needed

---

## Configuration Design

### File: `src/main/resources/application.yml`

**Current Configuration**:
```yaml
vision-chat-model:
  base-url: https://dashscope.aliyuncs.com/compatible-mode/v1
  api-key: sk-7a4041098c9b4ad3926e56807dfdb985
  model-name: qwen3-vl-plus  # ← Change this
  max-tokens: 4096
  temperature: 0.1
```

**New Configuration**:
```yaml
vision-chat-model:
  base-url: https://dashscope.aliyuncs.com/compatible-mode/v1
  api-key: sk-7a4041098c9b4ad3926e56807dfdb985
  model-name: qwen-vl-max  # ← URL-capable model
  max-tokens: 4096
  temperature: 0.1
```

**Alternative Option** (Latest version):
```yaml
vision-chat-model:
  model-name: qwen-vl-max-latest  # Rolling latest version
```

---

## Testing Strategy

### Unit Testing
No code changes → No unit test updates needed

### Integration Testing

**Test Case 1: Simple Image Analysis**
- Upload a simple UI screenshot
- Verify model returns specific design analysis
- Check for absence of "无法查看图片" error

**Test Case 2: Complex Layout**
- Upload multi-section webpage design
- Verify model identifies all sections
- Validate generated code structure

**Test Case 3: High Resolution Image**
- Upload 2048x2048 image
- Verify model handles high resolution
- Check response completeness

**Test Case 4: Error Handling**
- Test with invalid image URL (404)
- Verify retry logic works correctly
- Check error messages are user-friendly

### Performance Testing

**Metrics to Monitor**:
- Response time (expect 3-8s vs 2-5s previously)
- Token usage (may increase due to better analysis)
- Cost per request (expect 8x increase)
- Success rate (expect 100% vs current 0%)

---

## Migration Plan

### Phase 1: Configuration Update (5 min)
1. Update `application.yml` model name
2. Restart backend service
3. Verify service starts without errors

### Phase 2: Smoke Testing (15 min)
1. Upload test image via frontend
2. Send message to trigger code generation
3. Check logs for successful vision analysis
4. Verify code generation completes

### Phase 3: Production Validation (30 min)
1. Test with 5+ different image types:
   - Simple button designs
   - Form layouts
   - Dashboard UIs
   - Landing pages
   - Mobile app screens
2. Verify all generate correct code
3. Monitor API costs and quota usage

### Phase 4: Monitoring (Ongoing)
1. Set up alert when balance < 0.05元
2. Track daily API costs
3. Monitor error rates
4. Collect user feedback

---

## Cost Analysis

### Current Costs (Broken)
- Model: qwen3-vl-plus @ 0.001元/1K tokens
- **Effective cost: ∞** (feature doesn't work)

### New Costs (Working)
- Model: qwen-vl-max @ 0.008元/1K tokens
- Estimated tokens per request: 2K-5K
- Cost per image analysis: 0.016元 - 0.040元

### Budget Impact
- Current balance: 0.11元
- Estimated requests possible: 3-7 images
- **Recommendation**: Top up to 1-5元 for testing

---

## Rollback Strategy

### Trigger Conditions
- New model returns worse results than expected
- API costs exceed budget significantly
- Response time impacts user experience
- Unexpected errors or quota issues

### Rollback Steps
1. Edit `application.yml`: Change model name back to `qwen3-vl-plus`
2. Restart service
3. Investigate root cause
4. Consider alternative solutions:
   - Use base64 encoding instead of URLs
   - Implement local vision model
   - Try different cloud providers

### Rollback Time: < 5 minutes

---

## Security Considerations

### Image URL Access
- Vision model will fetch images from COS URLs
- Ensure COS bucket has proper access controls
- Consider temporary signed URLs if needed

### API Key Protection
- API key remains in configuration (no change)
- Verify `application.yml` not committed to public repos
- Consider environment variables for production

---

## Monitoring and Alerts

### Success Metrics
- Vision analysis success rate: > 95%
- Average response time: < 10s
- Error rate: < 5%
- User satisfaction: Positive feedback

### Alert Conditions
- Balance < 0.05元 → Notify admin
- Error rate > 20% → Investigate immediately
- Response time > 15s → Performance review

---

## Documentation Updates

### Files to Update
1. `README.md`: Add vision model requirements
2. `DEPLOYMENT.md`: Document configuration steps
3. `TROUBLESHOOTING.md`: Add model selection guidance

### Code Comments
Update comment in `ImageAnalysisServiceImpl.java`:
```java
// 使用 qwen-vl-max 模型支持 URL 图片访问
// URL-capable model: qwen-vl-max or qwen-vl-max-latest
```

---

## Future Considerations

### Optimization Opportunities
1. **Caching**: Cache vision analysis results for identical images
2. **Batch Processing**: Analyze multiple images in single request
3. **Fallback Strategy**: Try base64 if URL access fails
4. **Cost Optimization**: Use qwen3-vl-plus for simple images, qwen-vl-max for complex ones

### Alternative Models
- **qwen-vl-plus-latest**: If Alibaba adds URL support
- **GPT-4 Vision**: Cross-cloud redundancy
- **Local Models**: Self-hosted for cost savings
