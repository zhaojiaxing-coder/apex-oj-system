package com.apexcode.system.question.mapper;

import com.apexcode.system.question.model.Question;
import com.apexcode.system.question.model.QuestionRequests.QuestionListQuery;
import com.apexcode.system.question.model.QuestionVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface QuestionMapper extends BaseMapper<Question> {
    @Select("SELECT question_id FROM tb_question WHERE question_id=#{id} FOR UPDATE")
    Long lockForDelete(long id);

    @Select("SELECT EXISTS(SELECT 1 FROM tb_learning_collection_item WHERE question_id=#{id})")
    boolean usedInCollection(long id);

    List<QuestionVO> selectQuestionList(QuestionListQuery questionQueryDTO);
}
