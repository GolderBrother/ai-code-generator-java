#!/bin/bash

# Image to Code API Test Script
# Tests the core endpoints of the image-to-code service

BASE_URL="http://localhost:8083/api/v1/image-to-code"
GREEN='\033[0;32m'
RED='\033[0;31m'
NC='\033[0m' # No Color

echo "=========================================="
echo "Image to Code API Test Suite"
echo "=========================================="
echo ""

# Create a test image file if it doesn't exist
TEST_IMAGE="test-screenshot.png"
if [ ! -f "$TEST_IMAGE" ]; then
    echo "Creating test image..."
    # Create a simple 100x100 PNG (base64 encoded minimal PNG)
    echo "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==" | base64 -d > $TEST_IMAGE
fi

# Test 1: Check Health
echo "Test 1: Health Check"
response=$(curl -s http://localhost:8083/actuator/health)
if echo "$response" | grep -q "UP"; then
    echo -e "${GREEN}✓ Service is UP${NC}"
else
    echo -e "${RED}✗ Service is DOWN${NC}"
    exit 1
fi
echo ""

# Test 2: Check Quota
echo "Test 2: Check Daily Quota"
response=$(curl -s -X GET "$BASE_URL/quota")
echo "$response" | jq '.'
if echo "$response" | grep -q "success"; then
    echo -e "${GREEN}✓ Quota check successful${NC}"
else
    echo -e "${RED}✗ Quota check failed${NC}"
fi
echo ""

# Test 3: Upload Image
echo "Test 3: Upload Image"
upload_response=$(curl -s -X POST "$BASE_URL/upload" \
    -F "file=@$TEST_IMAGE")
echo "$upload_response" | jq '.'

if echo "$upload_response" | grep -q "imageId"; then
    echo -e "${GREEN}✓ Image uploaded successfully${NC}"
    IMAGE_ID=$(echo "$upload_response" | jq -r '.data.imageId')
    echo "Image ID: $IMAGE_ID"
else
    echo -e "${RED}✗ Image upload failed${NC}"
    exit 1
fi
echo ""

# Test 4: Generate Code
echo "Test 4: Generate Code from Image"
gen_response=$(curl -s -X POST "$BASE_URL/generate/$IMAGE_ID" \
    -H "Content-Type: application/json" \
    -d '{"codeLanguage":"html","includeComments":true}')
echo "$gen_response" | jq '.'

if echo "$gen_response" | grep -q "generationId"; then
    echo -e "${GREEN}✓ Code generation started${NC}"
    GENERATION_ID=$(echo "$gen_response" | jq -r '.data.generationId')
    echo "Generation ID: $GENERATION_ID"
else
    echo -e "${RED}✗ Code generation failed${NC}"
    exit 1
fi
echo ""

# Wait for generation to complete
echo "Waiting 3 seconds for generation to complete..."
sleep 3
echo ""

# Test 5: Get Generated Code
echo "Test 5: Get Generated Code"
result_response=$(curl -s -X GET "$BASE_URL/generation/$GENERATION_ID")
echo "$result_response" | jq '.'

if echo "$result_response" | grep -q "generatedCode"; then
    echo -e "${GREEN}✓ Code generated successfully${NC}"
    CODE=$(echo "$result_response" | jq -r '.data.generatedCode' | head -c 100)
    echo "Generated Code (first 100 chars): $CODE..."
else
    echo -e "${RED}✗ Failed to get generated code${NC}"
fi
echo ""

# Test 6: Delete Generation
echo "Test 6: Delete Generation"
delete_response=$(curl -s -X DELETE "$BASE_URL/generation/$GENERATION_ID")
echo "$delete_response" | jq '.'

if echo "$delete_response" | grep -q "success"; then
    echo -e "${GREEN}✓ Generation deleted successfully${NC}"
else
    echo -e "${RED}✗ Generation deletion failed${NC}"
fi
echo ""

# Test 7: Verify deletion
echo "Test 7: Verify Deletion (should fail)"
verify_response=$(curl -s -X GET "$BASE_URL/generation/$GENERATION_ID")
if echo "$verify_response" | grep -q "NOT_FOUND"; then
    echo -e "${GREEN}✓ Generation correctly deleted${NC}"
else
    echo -e "${RED}✗ Generation still accessible after deletion${NC}"
fi
echo ""

echo "=========================================="
echo "All Tests Completed!"
echo "=========================================="
