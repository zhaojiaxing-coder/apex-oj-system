package com.apexcode.system.mapper.question;

import com.apexcode.system.domain.question.Question;
import com.apexcode.system.domain.question.dto.QuestionQueryDTO;
import com.apexcode.system.domain.question.vo.QuestionVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import java.util.List;
import org.apache.ibatis.annotations.Select;

/**
 * @ClassName QuestionMapper
 * @Description
 * @Author ZJX
 * @Date 2025/1/28 12:14
 * @Version 1.0
 **/
public interface QuestionMapper extends BaseMapper<Question> {
    @Select("SELECT question_id FROM tb_question WHERE question_id=#{id} FOR UPDATE")
    Long lockForDelete(long id);

    @Select("SELECT EXISTS(SELECT 1 FROM tb_learning_collection_item WHERE question_id=#{id})")
    boolean usedInCollection(long id);

    List<QuestionVO> selectQuestionList(QuestionQueryDTO questionQueryDTO);
}
