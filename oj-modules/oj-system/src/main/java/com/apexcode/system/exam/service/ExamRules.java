package com.apexcode.system.exam.service;

import cn.hutool.core.collection.CollectionUtil;
import com.apexcode.common.core.enums.PublicationStatus;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.system.exam.model.Exam;
import com.apexcode.system.exam.model.ExamRequests.CreateExamRequest;

import java.time.LocalDateTime;
import java.util.List;

final class ExamRules {
    private ExamRules() {}

    static void requireUnpublished(Exam exam) {
        if (PublicationStatus.PUBLISHED.matches(exam.getStatus())) {
            throw new ServiceException(ResultCode.EXAM_IS_PUBLISH);
        }
    }

    static void requireNotFinished(Exam exam) {
        if (exam.getEndTime().isBefore(LocalDateTime.now())) {
            throw new ServiceException(ResultCode.EXAM_IS_FINISH);
        }
    }

    static void validateExamStartTime(Exam exam) {
        if (exam.getStartTime().isBefore(LocalDateTime.now())) {
            throw new ServiceException(ResultCode.EXAM_STARTED);
        }
    }

    static void validateExamRequest(CreateExamRequest request, List<Exam> examList) {
        if (CollectionUtil.isNotEmpty(examList)) {
            throw new ServiceException(ResultCode.FAILED_ALREADY_EXISTS);
        }

        if (request.getStartTime().isBefore(LocalDateTime.now())) {
            throw new ServiceException(ResultCode.EXAM_START_TIME_BEFORE_CURRENT_TIME);  //竞赛开始时间不能早于当前时间
        }

        if (request.getStartTime().isAfter(request.getEndTime())) {
            throw new ServiceException(ResultCode.EXAM_START_TIME_AFTER_END_TIME);
        }
    }
}
