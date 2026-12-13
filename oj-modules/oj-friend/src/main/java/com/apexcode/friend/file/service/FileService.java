package com.apexcode.friend.file.service;

import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.file.domain.OSSResult;
import com.apexcode.common.file.service.OSSService;
import com.apexcode.common.security.exception.ServiceException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@Slf4j
@RequiredArgsConstructor
public class FileService {
    private final OSSService ossService;

    public OSSResult upload(MultipartFile file) {
        try {
            return ossService.uploadFile(file);
        } catch (Exception e) {
            log.error(e.getMessage());
            throw new ServiceException(ResultCode.FAILED_FILE_UPLOAD);
        }
    }
}
