package com.apexcode.friend.service.file.impl;

import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.file.domain.OSSResult;
import com.apexcode.common.file.service.OSSService;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.friend.service.file.IFileService;
import lombok.extern.log4j.Log4j;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * @ClassName FileServiceImpl
 * @Description
 * @Author ZJX
 * @Date 2025/3/24 21:11
 * @Version 1.0
 **/
@Service
@Slf4j
public class FileServiceImpl implements IFileService {
    @Autowired
    private OSSService ossService;

    @Override
    public OSSResult upload(MultipartFile file) {
        try {
            return ossService.uploadFile(file);
        } catch (Exception e) {
            log.error(e.getMessage());
            throw new ServiceException(ResultCode.FAILED_FILE_UPLOAD);
        }
    }
}
