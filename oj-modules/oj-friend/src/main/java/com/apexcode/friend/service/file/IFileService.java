package com.apexcode.friend.service.file;

import com.apexcode.common.file.domain.OSSResult;
import org.springframework.web.multipart.MultipartFile;

/**
 * @ClassName IFileService
 * @Description
 * @Author ZJX
 * @Date 2025/3/24 21:10
 * @Version 1.0
 **/
public interface IFileService {
    OSSResult upload(MultipartFile file);

}
