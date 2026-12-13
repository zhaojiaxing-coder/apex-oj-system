package com.apexcode.system.exam.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import com.apexcode.common.core.enums.PublicationStatus;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.system.exam.cache.ExamCacheManager;
import com.apexcode.system.exam.mapper.ExamMapper;
import com.apexcode.system.exam.mapper.ExamQuestionMapper;
import com.apexcode.system.exam.model.Exam;
import com.apexcode.system.exam.model.ExamDetailVO;
import com.apexcode.system.exam.model.ExamQuestion;
import com.apexcode.system.exam.model.ExamRequests.AddExamQuestionsRequest;
import com.apexcode.system.exam.model.ExamRequests.CreateExamRequest;
import com.apexcode.system.exam.model.ExamRequests.ExamListQuery;
import com.apexcode.system.exam.model.ExamRequests.UpdateExamRequest;
import com.apexcode.system.exam.model.ExamVO;
import com.apexcode.system.question.mapper.QuestionMapper;
import com.apexcode.system.question.model.Question;
import com.apexcode.system.question.model.QuestionVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.pagehelper.PageHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ExamAdminService extends ServiceImpl<ExamQuestionMapper, ExamQuestion> {

    private final ExamMapper examMapper;
    private final QuestionMapper questionMapper;
    private final ExamQuestionMapper examQuestionMapper;
    private final ExamCacheManager examCacheManager;

    public List<ExamVO> list(ExamListQuery query) {
        PageHelper.startPage(query.getPageNum(), query.getPageSize());
        return examMapper.selectExamList(query);
    }

    public int add(CreateExamRequest request) {
        List<Exam> examList = examMapper
                .selectList(new LambdaQueryWrapper<Exam>().eq(Exam::getTitle, request.getTitle()));

        ExamRules.validateExamRequest(request, examList);

        Exam exam = new Exam();
        BeanUtil.copyProperties(request, exam);
        return examMapper.insert(exam);
    }

    public boolean questionAdd(AddExamQuestionsRequest request) {
        Exam exam = examMapper.selectById(request.getExamId());
        ExamRules.validateExamStartTime(exam);
        ExamRules.requireUnpublished(exam);

        Set<Long> questionIdSet = request.getQuestionIdSet();
        if (CollectionUtil.isEmpty(questionIdSet)) {
            return true;
        }

        List<Question> questionList = questionMapper.selectBatchIds(questionIdSet);
        if (CollectionUtil.isEmpty(questionList) || questionList.size() < questionIdSet.size()) {
            throw new ServiceException(ResultCode.EXAM_QUESTION_NOT_EXISTS);
        }
        return saveExamQuestion(exam, questionIdSet);
    }

    public int questionDelete(Long examId, Long questionId) {
        Exam exam = getExam(examId);
        ExamRules.validateExamStartTime(exam);
        ExamRules.requireUnpublished(exam);
        return examQuestionMapper.delete(new LambdaQueryWrapper<ExamQuestion>()
                .eq(ExamQuestion::getExamId, examId)
                .eq(ExamQuestion::getQuestionId, questionId));
    }

    public ExamDetailVO detail(Long examId) {
        Exam exam = getExam(examId);
        ExamDetailVO examDetailVO = new ExamDetailVO();
        BeanUtil.copyProperties(exam, examDetailVO);

        List<QuestionVO> questionVOList = examQuestionMapper.selectExamQuestionList(examId);
        if (CollectionUtil.isEmpty(questionVOList)) {
            return examDetailVO;
        }

        examDetailVO.setExamQuestionList(questionVOList);
        return examDetailVO;
    }

    public int edit(UpdateExamRequest request) {
        Exam exam = getExam(request.getExamId());
        ExamRules.requireUnpublished(exam);

        ExamRules.validateExamStartTime(exam);
        checkExamSaveParams(request, request.getExamId());
        exam.setTitle(request.getTitle());
        exam.setStartTime(request.getStartTime());
        exam.setEndTime(request.getEndTime());
        return examMapper.updateById(exam);
    }

    public int delete(Long examId) {
        Exam exam = getExam(examId);
        ExamRules.requireUnpublished(exam);

        ExamRules.validateExamStartTime(exam);
        examQuestionMapper.delete(new LambdaQueryWrapper<ExamQuestion>().eq(ExamQuestion::getExamId, examId));
        return examMapper.deleteById(exam);
    }

    public int publish(Long examId) {
        Exam exam = getExam(examId);

        ExamRules.requireNotFinished(exam);

        Long count = examQuestionMapper
                .selectCount(new LambdaQueryWrapper<ExamQuestion>().eq(ExamQuestion::getExamId, examId));
        if (count == null || count <= 0) {
            throw new ServiceException(ResultCode.EXAM_NOT_HAS_QUESTION);
        }
        exam.setStatus(PublicationStatus.PUBLISHED.code());

        examCacheManager.addCache(exam);
        return examMapper.updateById(exam);
    }

    public int cancelPublish(Long examId) {
        Exam exam = getExam(examId);
        ExamRules.validateExamStartTime(exam);
        ExamRules.requireNotFinished(exam);
        exam.setStatus(PublicationStatus.DRAFT.code());
        examCacheManager.deleteCache(examId);
        return examMapper.updateById(exam);
    }

    private void checkExamSaveParams(CreateExamRequest request, Long examId) {
        List<Exam> examList = examMapper.selectList(new LambdaQueryWrapper<Exam>()
                .eq(Exam::getTitle, request.getTitle())
                .ne(examId != null, Exam::getExamId, examId));

        ExamRules.validateExamRequest(request, examList);
    }

    private boolean saveExamQuestion(Exam exam, Set<Long> questionIdSet) {
        int num = 1;
        List<ExamQuestion> examQuestionList = new ArrayList<>();
        for (Long questionId : questionIdSet) {
            ExamQuestion examQuestion = new ExamQuestion();
            examQuestion.setExamId(exam.getExamId());
            examQuestion.setQuestionId(questionId);
            examQuestion.setQuestionOrder(num++);
            examQuestionList.add(examQuestion);
        }
        return saveBatch(examQuestionList);
    }

    private Exam getExam(Long examId) {
        Exam exam = examMapper.selectById(examId);
        if (exam == null) {
            throw new ServiceException(ResultCode.FAILED_NOT_EXISTS);
        }
        return exam;
    }
}
