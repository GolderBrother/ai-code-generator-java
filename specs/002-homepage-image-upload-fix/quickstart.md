# Quick Start Guide: Testing File Upload Size Fix

**Feature**: Homepage Image Upload and File Size Fix  
**Branch**: `002-homepage-image-upload-fix`  
**Date**: 2025-11-02

---

## Prerequisites

- Java 21 installed
- Maven 3.8+ (or use `./mvnw`)
- Application running locally on port 8123
- Test image files prepared (various sizes)

---

## Quick Test (30 seconds)

### 1. Start the Application

```bash
# From project root
./mvnw -q spring-boot:run

# Wait for startup message
# INFO: Started YuAiCodeMotherApplication in X.XXX seconds
```

### 2. Verify Configuration Loaded

Check console output for:
```
spring.servlet.multipart.max-file-size: 10MB
spring.servlet.multipart.max-request-size: 50MB
```

Or check via actuator (if enabled):
```bash
curl http://localhost:8123/api/actuator/configprops | grep multipart
```

### 3. Test Upload via cURL

```bash
# Test 1: Upload 5MB image (should succeed)
curl -X POST http://localhost:8123/api/file/upload/image \
  -F "file=@/path/to/5mb-image.jpg" \
  -v

# Expected response:
# HTTP/1.1 200 OK
# {"code":0,"data":"https://...cos...myqcloud.com/images/uuid.jpg","message":"success"}

# Test 2: Upload 11MB image (should fail with clear message)
curl -X POST http://localhost:8123/api/file/upload/image \
  -F "file=@/path/to/11mb-image.jpg" \
  -v

# Expected response:
# HTTP/1.1 413 Payload Too Large
# {"code":"FILE_TOO_LARGE","data":null,"message":"Image size exceeds 10MB limit..."}
```

### 4. Test via Frontend (Optional)

1. Open browser: `http://localhost:8123` (or frontend dev server)
2. Navigate to homepage
3. Click upload button
4. Select a 5MB image → Should show preview
5. Select an 11MB image → Should show error message

---

## Comprehensive Testing Guide

### Test Scenario Matrix

| Test ID | File Size | Expected Result | HTTP Status | Test Method |
|---------|-----------|-----------------|-------------|-------------|
| T1 | 500KB | Success | 200 | cURL / Frontend |
| T2 | 1MB | Success | 200 | cURL / Frontend |
| T3 | 1MB + 1KB | Success | 200 | Integration Test |
| T4 | 5MB | Success | 200 | cURL / Frontend |
| T5 | 9.9MB | Success | 200 | Integration Test |
| T6 | 10MB | Success | 200 | Integration Test |
| T7 | 10MB + 1KB | Fail (too large) | 413 | Integration Test |
| T8 | 15MB | Fail (too large) | 413 | cURL / Frontend |

### Creating Test Files

```bash
# Create test image files of specific sizes
cd /tmp

# 1MB file
dd if=/dev/urandom of=test-1mb.jpg bs=1024 count=1024

# 5MB file
dd if=/dev/urandom of=test-5mb.jpg bs=1024 count=5120

# 9.9MB file
dd if=/dev/urandom of=test-9.9mb.jpg bs=1024 count=10138

# 11MB file
dd if=/dev/urandom of=test-11mb.jpg bs=1024 count=11264

# Note: These are random data, not valid JPEGs
# For valid images, use actual screenshots or convert:
# convert test-1mb.jpg -resize 2000x2000 test-5mb.jpg (requires ImageMagick)
```

### Running Integration Tests

```bash
# Run all tests
./mvnw -q test

# Run specific test class
./mvnw -q -Dtest=FileControllerIntegrationTest test

# Run specific test method
./mvnw -q -Dtest=FileControllerIntegrationTest#uploadImage_TenMB_ShouldSucceed test

# Run with verbose output
./mvnw test -Dtest=FileControllerIntegrationTest -X
```

### Testing Different File Types

```bash
# Valid image types (should succeed if size OK)
curl -X POST http://localhost:8123/api/file/upload/image \
  -F "file=@test.jpg" -H "Content-Type: multipart/form-data"

curl -X POST http://localhost:8123/api/file/upload/image \
  -F "file=@test.png" -H "Content-Type: multipart/form-data"

# Invalid file type (should fail with type error, not size error)
curl -X POST http://localhost:8123/api/file/upload/image \
  -F "file=@test.pdf" -H "Content-Type: multipart/form-data"

# Expected: 400 Bad Request
# {"code":"PARAMS_ERROR","message":"只支持上传图片文件(jpg、png、gif、webp)"}
```

### Testing Multiple File Uploads

```bash
# Upload 5 files (5 × 9MB = 45MB, under 50MB request limit)
curl -X POST http://localhost:8123/api/file/upload/batch \
  -F "files=@test-9mb-1.jpg" \
  -F "files=@test-9mb-2.jpg" \
  -F "files=@test-9mb-3.jpg" \
  -F "files=@test-9mb-4.jpg" \
  -F "files=@test-9mb-5.jpg"

# Note: Check if batch upload endpoint exists, otherwise test sequentially
```

---

## Troubleshooting

### Issue: Application won't start after config change

**Symptoms**:
```
Error starting ApplicationContext. To display the conditions report re-run with debug enabled.
APPLICATION FAILED TO START
```

**Solution**:
1. Check YAML syntax (indentation, colons, spacing)
2. Validate configuration:
   ```bash
   ./mvnw validate
   ./mvnw spring-boot:run -X  # Debug mode
   ```
3. Common mistakes:
   - Missing space after colon: `max-file-size:10MB` → `max-file-size: 10MB`
   - Wrong indentation (use 2 spaces, not tabs)
   - Missing `spring.servlet` parent keys

### Issue: Still getting 1MB limit error

**Symptoms**:
```
MaxUploadSizeExceededException: The field file exceeds its maximum permitted size of 1048576 bytes
```

**Solutions**:
1. Verify config loaded:
   ```bash
   grep -A 5 "servlet:" src/main/resources/application.yml
   ```
2. Check active profile:
   ```bash
   curl http://localhost:8123/api/actuator/env | grep "spring.profiles.active"
   ```
3. Restart application (config changes require restart)
4. Clear compiled classes:
   ```bash
   ./mvnw clean install -DskipTests
   ./mvnw spring-boot:run
   ```

### Issue: Upload succeeds but file not in COS

**Symptoms**:
- API returns 200 OK
- No file URL in response or URL is null

**Solutions**:
1. Check COS credentials in `application.yml`:
   ```yaml
   cos:
     client:
       secretId: YOUR_SECRET_ID
       secretKey: YOUR_SECRET_KEY
       region: ap-guangzhou
       bucket: YOUR_BUCKET
   ```
2. Check logs for COS errors:
   ```bash
   tail -f logs/application.log | grep -i "cos\|upload"
   ```
3. Test COS access separately:
   ```bash
   curl https://YOUR_BUCKET.cos.ap-guangzhou.myqcloud.com/
   ```

### Issue: Frontend shows error even with valid file

**Symptoms**:
- File is under 10MB
- File is valid image type
- Error message: "Upload failed"

**Solutions**:
1. Check browser console for actual error
2. Verify CORS configuration (if frontend on different port)
3. Check network tab for actual HTTP response
4. Test same file via cURL to isolate frontend vs. backend issue

---

## Manual Testing Checklist

### Pre-Deployment

- [ ] Application starts without errors
- [ ] Configuration visible in actuator/configprops
- [ ] Integration tests pass (all green)
- [ ] 1MB file upload succeeds via cURL
- [ ] 5MB file upload succeeds via cURL
- [ ] 11MB file upload fails with clear message via cURL

### Staging Environment

- [ ] Homepage upload: 5MB image → Success
- [ ] Homepage upload: 9MB image → Success
- [ ] Homepage upload: 11MB image → Error message displayed
- [ ] Chat page upload: 5MB image → Success
- [ ] Chat page upload: 9MB image → Success
- [ ] Chat page upload: 11MB image → Error message displayed
- [ ] Upload progress indicator shows during upload
- [ ] Image preview displays after successful upload
- [ ] Multiple images (5 × 2MB) upload successfully
- [ ] Error messages consistent between pages

### Production Validation (Post-Deployment)

- [ ] Monitor error logs for 1 hour (no unexpected errors)
- [ ] Verify user-uploaded files in COS bucket
- [ ] Check application metrics (memory, CPU - no spikes)
- [ ] Sample user feedback (no complaints about upload failures)

---

## Performance Testing (Optional)

### Load Test Script (using Apache Bench)

```bash
# Test concurrent uploads (10 concurrent, 100 total)
ab -n 100 -c 10 -p test-5mb.jpg -T "multipart/form-data" \
  http://localhost:8123/api/file/upload/image

# Analyze results:
# - Time per request (should be < 5s for 5MB)
# - Failed requests (should be 0)
# - Requests per second (baseline for monitoring)
```

### Memory Monitoring

```bash
# Monitor JVM memory during uploads
jcmd $(pgrep -f "yu-ai-code-mother") GC.heap_info

# Or use VisualVM for real-time monitoring
jvisualvm
```

---

## Rollback Procedure (If Needed)

### Quick Rollback (Remove Configuration)

```bash
# 1. Edit application.yml
vim src/main/resources/application.yml

# 2. Remove these lines:
#   servlet:
#     multipart:
#       max-file-size: 10MB
#       max-request-size: 50MB

# 3. Restart application
./mvnw spring-boot:run

# Result: Reverts to 1MB default limit
```

### Partial Rollback (Reduce Limit)

```yaml
# Change from 10MB to 5MB if issues occur
servlet:
  multipart:
    max-file-size: 5MB
    max-request-size: 25MB
```

---

## Verification Commands

### Check Configuration in Running Application

```bash
# Method 1: Actuator endpoint (if enabled)
curl http://localhost:8123/api/actuator/configprops | \
  jq '.contexts.application.beans."spring.servlet.multipart-org.springframework.boot.autoconfigure.web.servlet.MultipartProperties"'

# Method 2: Environment endpoint
curl http://localhost:8123/api/actuator/env | grep -i "multipart"

# Method 3: Application logs (startup)
grep "multipart" logs/application.log
```

### Check File Upload in COS

```bash
# List recently uploaded files
curl "https://YOUR_BUCKET.cos.ap-guangzhou.myqcloud.com/?prefix=images/&max-keys=10"

# Or use Tencent Cloud console:
# https://console.cloud.tencent.com/cos/bucket
```

---

## Monitoring in Production

### Metrics to Track

1. **Upload Success Rate**
   ```
   (successful_uploads / total_uploads) × 100
   Target: > 99%
   ```

2. **Average Upload Time**
   ```
   sum(upload_duration) / count(uploads)
   Target: < 5s for files under 5MB
   ```

3. **File Size Distribution**
   ```
   Histogram of uploaded file sizes
   Alert if many files near 10MB limit (may need increase)
   ```

4. **Error Rate by Error Type**
   ```
   FILE_TOO_LARGE: Should be low after fix
   PARAMS_ERROR: File type errors (expected)
   SYSTEM_ERROR: COS failures (investigate if > 1%)
   ```

### Setting Up Alerts

```yaml
# Prometheus alert rules (example)
- alert: HighUploadFailureRate
  expr: rate(upload_errors_total[5m]) > 0.05
  annotations:
    summary: "Upload failure rate exceeded 5%"

- alert: LargeFileRejectionSpike
  expr: rate(upload_errors{type="FILE_TOO_LARGE"}[5m]) > 10
  annotations:
    summary: "Unusual number of large file rejections"
```

---

## FAQ

**Q: Do I need to rebuild the entire project after config change?**  
A: No, configuration changes don't require recompilation. Just restart the application.

**Q: Will this affect existing uploaded files?**  
A: No, this only affects new uploads. Existing files in COS are unchanged.

**Q: Can users upload multiple 10MB files at once?**  
A: Yes, up to 5 files (50MB total request size limit).

**Q: What happens if I set max-file-size > max-request-size?**  
A: max-request-size will be the effective limit. Always set max-request-size ≥ max-file-size.

**Q: Does this work with image compression libraries?**  
A: Yes, but compression should happen before upload (client-side) to save bandwidth.

---

## Next Steps After Verification

1. ✅ Merge configuration changes to main branch
2. ✅ Deploy to staging environment
3. ✅ Run full test suite on staging
4. ✅ Monitor staging for 24 hours
5. ✅ Deploy to production during low-traffic window
6. ✅ Monitor production metrics for 1 week
7. ✅ Update documentation with actual performance data

---

**Document Version**: 1.0  
**Last Updated**: 2025-11-02  
**Maintained By**: Development Team
