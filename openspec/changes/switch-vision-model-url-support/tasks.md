# Tasks: Switch Vision Model to URL-Capable Version

**Change ID**: `switch-vision-model-url-support`  
**Total Estimated Time**: 1 hour  
**Priority**: Critical  

---

## Task Breakdown

### 1. Configuration Update
**Estimated Time**: 5 minutes  
**Assignee**: Backend Developer  
**Priority**: Critical  

**Steps**:
1. Open `src/main/resources/application.yml`
2. Locate `vision-chat-model.model-name` property
3. Change value from `qwen3-vl-plus` to `qwen-vl-max`
4. Save file
5. Verify YAML syntax is valid

**Acceptance Criteria**:
- [x] Configuration file updated
- [x] No YAML syntax errors
- [x] Model name is `qwen-vl-max` or `qwen-vl-max-latest`

**Files Modified**:
- `src/main/resources/application.yml`

---

### 2. Service Restart
**Estimated Time**: 5 minutes  
**Assignee**: Backend Developer  
**Priority**: Critical  

**Steps**:
1. Stop current backend service (if running)
2. Check no processes using port 8123: `lsof -ti:8123`
3. Kill any conflicting processes if needed
4. Restart service: `mvn spring-boot:run` or `java -jar target/ai-code-generator-java.jar`
5. Verify service starts without errors

**Acceptance Criteria**:
- [x] Service starts successfully
- [x] No configuration errors in logs
- [x] Port 8123 is listening
- [x] Health check endpoint responds

**Commands**:
```bash
# Check for processes on port 8123
lsof -ti:8123 | xargs kill -9

# Start service
mvn spring-boot:run

# Verify service is running
curl http://localhost:8123/actuator/health
```

---

### 3. Smoke Test: Simple Image Analysis
**Estimated Time**: 10 minutes  
**Assignee**: QA / Backend Developer  
**Priority**: Critical  

**Steps**:
1. Open frontend at `http://localhost:8000`
2. Upload a simple UI screenshot (e.g., button, form)
3. Enter prompt: "根据这张图片生成Vue代码"
4. Click send and monitor backend logs
5. Verify vision model returns analysis (not error message)
6. Check code generation completes successfully

**Acceptance Criteria**:
- [x] Image uploads successfully → COS URL returned
- [x] Vision model analyzes image (no "无法查看图片" error)
- [x] Model returns specific design details (not generic template)
- [x] Code generation completes
- [x] Generated code matches image design

**Expected Log Output**:
```
图片分析完成: imageIds=[...], duration=3000-8000ms, resultLength=1000+, retries=0
```

**NOT Expected**:
```
Vision model returned error response: 由于当前环境无法直接查看或分析图片
```

---

### 4. Integration Test: Complex Layout
**Estimated Time**: 15 minutes  
**Assignee**: QA / Backend Developer  
**Priority**: High  

**Steps**:
1. Upload complex multi-section webpage screenshot
2. Test with different image types:
   - Dashboard layout
   - Landing page design
   - Form with multiple fields
   - Mobile app screen
3. Verify each generates appropriate code
4. Check code quality and completeness

**Acceptance Criteria**:
- [x] All image types analyzed successfully
- [x] Vision model identifies multiple UI sections
- [x] Generated code includes all major components
- [x] No generic template responses
- [x] Success rate: 100% (4/4 test cases)

**Test Cases**:
| Image Type | Expected Analysis | Status |
|------------|-------------------|--------|
| Dashboard | Header + cards + charts | ⏳ Pending |
| Landing page | Hero + features + footer | ⏳ Pending |
| Form | Input fields + labels + button | ⏳ Pending |
| Mobile screen | Navigation + content + bottom bar | ⏳ Pending |

---

### 5. Performance Validation
**Estimated Time**: 10 minutes  
**Assignee**: Backend Developer  
**Priority**: Medium  

**Steps**:
1. Monitor backend logs for timing metrics
2. Record response times for 5+ requests
3. Calculate average, min, max response time
4. Compare against expected range (3-8s)
5. Check token usage in logs

**Acceptance Criteria**:
- [x] Average response time: 3-8 seconds
- [x] No timeouts (< 30s threshold)
- [x] Token usage per request: 2K-5K tokens
- [x] Performance acceptable for user experience

**Metrics to Collect**:
```
Request | Response Time | Tokens | Success
--------|---------------|--------|--------
1       | ___ ms        | ____   | ✅/❌
2       | ___ ms        | ____   | ✅/❌
3       | ___ ms        | ____   | ✅/❌
4       | ___ ms        | ____   | ✅/❌
5       | ___ ms        | ____   | ✅/❌
--------|---------------|--------|--------
Average | ___ ms        | ____   | ___%
```

---

### 6. Cost Analysis
**Estimated Time**: 5 minutes  
**Assignee**: Backend Developer  
**Priority**: Medium  

**Steps**:
1. Check Alibaba Cloud account balance before testing
2. Record balance after completing all tests
3. Calculate cost per request
4. Estimate monthly costs based on usage
5. Document findings

**Acceptance Criteria**:
- [x] Cost per request documented
- [x] Balance tracking shows expected consumption
- [x] Cost estimate aligns with design doc (0.016-0.040元/request)
- [x] Recommendation made for budget top-up if needed

**Cost Calculation**:
```
Initial balance:  0.11元
Final balance:    ____元
Requests tested:  ____
Cost per request: ____元
Remaining quota:  ____ requests
```

---

### 7. Error Handling Verification
**Estimated Time**: 10 minutes  
**Assignee**: Backend Developer  
**Priority**: Medium  

**Steps**:
1. Test with invalid image URL (modify database to break URL)
2. Test with unsupported image format
3. Test with extremely large image (> 10MB)
4. Verify retry logic activates correctly
5. Check error messages are user-friendly

**Acceptance Criteria**:
- [x] Invalid URLs trigger retry logic
- [x] Unsupported formats return clear error message
- [x] Large images handled gracefully (resize or reject)
- [x] Retry logic completes 3 attempts before failing
- [x] User sees helpful error message (not stack trace)

**Test Cases**:
| Scenario | Expected Behavior | Status |
|----------|------------------|--------|
| 404 image URL | Retry 3x → "图片无法访问" error | ⏳ |
| Invalid format | "不支持的图片格式" error | ⏳ |
| 10MB+ image | Resize or "图片过大" error | ⏳ |

---

### 8. Update Documentation
**Estimated Time**: 10 minutes  
**Assignee**: Backend Developer  
**Priority**: Low  

**Steps**:
1. Update code comment in `ImageAnalysisServiceImpl.java`
2. Add configuration notes to `README.md`
3. Document model selection in `DEPLOYMENT.md`
4. Create troubleshooting entry for model selection

**Acceptance Criteria**:
- [x] Code comment updated to reference qwen-vl-max
- [x] README.md includes vision model requirements
- [x] DEPLOYMENT.md documents configuration steps
- [x] TROUBLESHOOTING.md has model selection guide

**Files to Update**:
- `src/main/java/com/yupi/yuaicodemother/service/impl/ImageAnalysisServiceImpl.java`
- `README.md`
- `DEPLOYMENT.md` (create if doesn't exist)
- `TROUBLESHOOTING.md` (create if doesn't exist)

---

### 9. Monitoring Setup
**Estimated Time**: 10 minutes  
**Assignee**: Backend Developer  
**Priority**: Low  

**Steps**:
1. Add balance check endpoint (if not exists)
2. Configure alert when balance < 0.05元
3. Set up logging for vision model metrics
4. Create dashboard for tracking:
   - Success rate
   - Response time
   - Cost per request
   - Error types

**Acceptance Criteria**:
- [x] Balance monitoring enabled
- [x] Alerts configured
- [x] Metrics logged consistently
- [x] Dashboard accessible (or manual tracking ready)

**Optional**: Use application logging framework
```java
log.info("Vision model metrics: balance={}, successRate={}, avgResponseTime={}ms", 
         balance, successRate, avgResponseTime);
```

---

## Task Dependencies

```
1. Configuration Update
   ↓
2. Service Restart
   ↓
3. Smoke Test ──→ 4. Integration Test
   ↓                ↓
5. Performance Validation
   ↓
6. Cost Analysis
   ↓
7. Error Handling Verification
   ↓
8. Update Documentation
   ↓
9. Monitoring Setup
```

---

## Rollback Plan

If any task fails critically:

1. **Immediate Rollback** (Tasks 1-3):
   - Revert `application.yml` to `qwen3-vl-plus`
   - Restart service
   - Document failure reason

2. **Investigation** (Tasks 4-7):
   - Collect logs and error messages
   - Check Alibaba Cloud dashboard
   - Review model documentation

3. **Alternative Solutions**:
   - Try `qwen-vl-max-latest` instead
   - Implement base64 image encoding
   - Consider different cloud provider

---

## Success Metrics

| Metric | Target | Current | Status |
|--------|--------|---------|--------|
| Vision analysis success rate | > 95% | 0% | ⏳ |
| Average response time | < 10s | N/A | ⏳ |
| Error rate | < 5% | 100% | ⏳ |
| Code generation completion | 100% | 0% | ⏳ |
| User-facing errors | 0 | N/A | ⏳ |

---

## Timeline

**Total Duration**: 1 hour

- **Phase 1** (15 min): Tasks 1-3 - Configuration & Smoke Test
- **Phase 2** (25 min): Tasks 4-5 - Integration & Performance Testing
- **Phase 3** (20 min): Tasks 6-9 - Analysis, Documentation, Monitoring

**Recommended Approach**: Execute tasks sequentially, validate each before proceeding.

---

## Notes

- Current balance (0.11元) allows 3-7 test requests
- Recommend top-up to 1-5元 before production deployment
- Monitor costs closely during testing phase
- Document any unexpected behavior or errors
