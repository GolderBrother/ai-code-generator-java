package com.yupi.yuaicodemother.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * FileController Integration Tests
 * Tests for file upload size limit bug fix
 */
@SpringBootTest
@AutoConfigureMockMvc
class FileControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    /**
     * Test: 1MB file upload should succeed
     */
    @Test
    void uploadImage_1MB_ShouldSucceed() throws Exception {
        // Create 1MB test file
        byte[] fileContent = new byte[1024 * 1024]; // 1MB
        MockMultipartFile file = new MockMultipartFile(
            "file", 
            "test-1mb.jpg", 
            "image/jpeg", 
            fileContent
        );
        
        mockMvc.perform(multipart("/file/upload/image")
                .file(file))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(0))
            .andExpect(jsonPath("$.data").isString());
    }

    /**
     * Test: 5MB file upload should succeed
     */
    @Test
    void uploadImage_5MB_ShouldSucceed() throws Exception {
        // Create 5MB test file
        byte[] fileContent = new byte[5 * 1024 * 1024]; // 5MB
        MockMultipartFile file = new MockMultipartFile(
            "file", 
            "test-5mb.jpg", 
            "image/jpeg", 
            fileContent
        );
        
        mockMvc.perform(multipart("/file/upload/image")
                .file(file))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(0));
    }

    /**
     * Test: 10MB + 1 byte file upload should fail with clear error message
     */
    @Test
    void uploadImage_10MBPlus1Byte_ShouldFailWithClearMessage() throws Exception {
        // Create 10MB + 1 byte test file
        byte[] fileContent = new byte[10 * 1024 * 1024 + 1];
        MockMultipartFile file = new MockMultipartFile(
            "file", 
            "test-toolarge.jpg", 
            "image/jpeg", 
            fileContent
        );
        
        mockMvc.perform(multipart("/file/upload/image")
                .file(file))
            .andExpect(status().isPayloadTooLarge());
    }
}
